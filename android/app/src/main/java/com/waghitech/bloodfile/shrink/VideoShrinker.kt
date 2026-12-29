package com.waghitech.bloodfile.shrink

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import java.io.File
import kotlin.math.min

object VideoShrinker {
    private const val TIMEOUT_US = 10_000L
    private const val MAX_HEIGHT = 1080
    private const val MAX_WIDTH = 1920

    fun shrink(context: Context, source: File, isCancelled: () -> Boolean = { false }): File? {
        val out = File.createTempFile("bf-shrink-video-", ".mp4", context.cacheDir)
        return try {
            if (isCancelled()) null else transcode(source, out, isCancelled)
        } catch (_: Exception) {
            out.delete()
            null
        }
    }

    private fun transcode(source: File, out: File, isCancelled: () -> Boolean): File? {
        val extractor = MediaExtractor()
        var decoder: MediaCodec? = null
        var encoder: MediaCodec? = null
        var inputSurface: android.view.Surface? = null
        var muxer: MediaMuxer? = null
        val audioTrackIndex = audioTrackIndex(source)
        try {
            extractor.setDataSource(source.absolutePath)
            val videoIx = findTrack(extractor, "video/") ?: return null
            val inVideo = extractor.getTrackFormat(videoIx)
            val inMime = inVideo.getString(MediaFormat.KEY_MIME) ?: return null
            if (inMime != "video/avc" && inMime != "video/hevc") return null

            val srcW = inVideo.getInteger(MediaFormat.KEY_WIDTH)
            val srcH = inVideo.getInteger(MediaFormat.KEY_HEIGHT)
            val (outW, outH) = scaleToMax(srcW, srcH, MAX_WIDTH, MAX_HEIGHT)
            val outMime = pickVideoEncoderMime()

            val encFormat = MediaFormat.createVideoFormat(outMime, outW, outH).apply {
                setInteger(MediaFormat.KEY_BIT_RATE, targetBitrate(outW, outH))
                setInteger(
                    MediaFormat.KEY_FRAME_RATE,
                    if (inVideo.containsKey(MediaFormat.KEY_FRAME_RATE)) {
                        inVideo.getInteger(MediaFormat.KEY_FRAME_RATE).coerceIn(15, 60)
                    } else {
                        30
                    },
                )
                setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 2)
            }

            encoder = MediaCodec.createEncoderByType(outMime)
            encoder.configure(encFormat, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            inputSurface = encoder.createInputSurface()
            encoder.start()

            extractor.selectTrack(videoIx)
            decoder = MediaCodec.createDecoderByType(inMime)
            decoder.configure(inVideo, inputSurface, null, 0)
            decoder.start()

            muxer = MediaMuxer(out.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            var videoTrackMuxer = -1
            var audioTrackMuxer = -1
            var muxerStarted = false

            val bufferInfo = MediaCodec.BufferInfo()
            var inputDone = false
            var decoderDone = false
            var encoderDone = false

            while (!encoderDone) {
                if (isCancelled()) return null

                if (!inputDone) {
                    val ix = decoder.dequeueInputBuffer(TIMEOUT_US)
                    if (ix >= 0) {
                        val buf = decoder.getInputBuffer(ix)!!
                        val size = extractor.readSampleData(buf, 0)
                        if (size < 0) {
                            decoder.queueInputBuffer(ix, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            inputDone = true
                        } else {
                            decoder.queueInputBuffer(ix, 0, size, extractor.sampleTime, 0)
                            extractor.advance()
                        }
                    }
                }

                val decIx = decoder.dequeueOutputBuffer(bufferInfo, TIMEOUT_US)
                if (decIx >= 0) {
                    val render = bufferInfo.size > 0
                    decoder.releaseOutputBuffer(decIx, render)
                    if (bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) {
                        encoder.signalEndOfInputStream()
                        decoderDone = true
                    }
                }

                val encIx = encoder.dequeueOutputBuffer(bufferInfo, TIMEOUT_US)
                when {
                    encIx == MediaCodec.INFO_TRY_AGAIN_LATER -> Unit
                    encIx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        videoTrackMuxer = muxer.addTrack(encoder.outputFormat)
                        if (audioTrackIndex != null) {
                            audioTrackMuxer = muxer.addTrack(audioTrackIndex.second)
                        }
                        if (!muxerStarted) {
                            muxer.start()
                            muxerStarted = true
                        }
                    }
                    encIx >= 0 -> {
                        if (bufferInfo.size > 0 && muxerStarted && videoTrackMuxer >= 0) {
                            encoder.getOutputBuffer(encIx)?.let { encoded ->
                                encoded.position(bufferInfo.offset)
                                encoded.limit(bufferInfo.offset + bufferInfo.size)
                                muxer.writeSampleData(videoTrackMuxer, encoded, bufferInfo)
                            }
                        }
                        encoder.releaseOutputBuffer(encIx, false)
                        if (bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) {
                            encoderDone = true
                        }
                    }
                }

                if (decoderDone && encIx == MediaCodec.INFO_TRY_AGAIN_LATER) {
                    // allow encoder to finish
                }
            }

            if (muxerStarted && audioTrackIndex != null && audioTrackMuxer >= 0) {
                passthroughAudio(source, audioTrackIndex.first, muxer, audioTrackMuxer)
            }

            muxer.stop()
            return if (out.length() > 0L) out else {
                out.delete()
                null
            }
        } catch (_: Exception) {
            out.delete()
            return null
        } finally {
            runCatching { inputSurface?.release() }
            runCatching { decoder?.stop(); decoder?.release() }
            runCatching { encoder?.stop(); encoder?.release() }
            runCatching { muxer?.release() }
            runCatching { extractor.release() }
        }
    }

    private fun audioTrackIndex(source: File): Pair<Int, MediaFormat>? {
        val ext = MediaExtractor()
        return try {
            ext.setDataSource(source.absolutePath)
            val ix = findTrack(ext, "audio/") ?: return null
            ix to ext.getTrackFormat(ix)
        } catch (_: Exception) {
            null
        } finally {
            ext.release()
        }
    }

    private fun passthroughAudio(source: File, audioIx: Int, muxer: MediaMuxer, muxerTrack: Int) {
        val ext = MediaExtractor()
        try {
            ext.setDataSource(source.absolutePath)
            ext.selectTrack(audioIx)
            val info = MediaCodec.BufferInfo()
            val buf = java.nio.ByteBuffer.allocate(512 * 1024)
            while (true) {
                info.size = ext.readSampleData(buf, 0)
                if (info.size < 0) break
                info.presentationTimeUs = ext.sampleTime
                info.flags = ext.sampleFlags
                info.offset = 0
                muxer.writeSampleData(muxerTrack, buf, info)
                if (!ext.advance()) break
            }
        } catch (_: Exception) {
            // Best-effort audio passthrough.
        } finally {
            ext.release()
        }
    }

    private fun pickVideoEncoderMime(): String =
        try {
            MediaCodec.createEncoderByType("video/hevc").release()
            "video/hevc"
        } catch (_: Exception) {
            "video/avc"
        }

    private fun findTrack(extractor: MediaExtractor, prefix: String): Int? {
        for (i in 0 until extractor.trackCount) {
            val mime = extractor.getTrackFormat(i).getString(MediaFormat.KEY_MIME) ?: continue
            if (mime.startsWith(prefix)) return i
        }
        return null
    }

    private fun scaleToMax(w: Int, h: Int, maxW: Int, maxH: Int): Pair<Int, Int> {
        if (w <= maxW && h <= maxH) return even(w) to even(h)
        val scale = min(maxW.toFloat() / w, maxH.toFloat() / h)
        return even((w * scale).toInt()) to even((h * scale).toInt())
    }

    private fun even(v: Int): Int = v and 1.inv()

    private fun targetBitrate(width: Int, height: Int): Int {
        val pixels = width.toLong() * height
        return when {
            pixels >= 1920L * 1080 -> 2_500_000
            pixels >= 1280L * 720 -> 1_500_000
            else -> 800_000
        }
    }
}