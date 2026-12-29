package com.waghitech.bloodfile.shrink

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.os.Build
import java.io.File
import java.io.FileOutputStream

object PhotoShrinker {
    private const val MAX_EDGE_PX = 2048
    private const val WEBP_QUALITY = 80

    fun shrink(context: Context, source: File): File? {
        var bitmap: Bitmap? = null
        var out: File? = null
        try {
            val decoderSource = ImageDecoder.createSource(source)
            bitmap = ImageDecoder.decodeBitmap(decoderSource) { decoder, info, _ ->
                val w = info.size.width
                val h = info.size.height
                val maxEdge = maxOf(w, h)
                if (maxEdge > MAX_EDGE_PX) {
                    val scale = MAX_EDGE_PX.toFloat() / maxEdge
                    decoder.setTargetSize(
                        (w * scale).toInt().coerceAtLeast(1),
                        (h * scale).toInt().coerceAtLeast(1),
                    )
                }
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                decoder.isMutableRequired = false
            }
            out = File.createTempFile("bf-shrink-photo-", ".webp", context.cacheDir)
            FileOutputStream(out).use { stream ->
                val format = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    Bitmap.CompressFormat.WEBP_LOSSY
                } else {
                    @Suppress("DEPRECATION")
                    Bitmap.CompressFormat.WEBP
                }
                if (!bitmap.compress(format, WEBP_QUALITY, stream)) {
                    out.delete()
                    return null
                }
            }
            return out
        } catch (_: Exception) {
            out?.delete()
            return null
        } finally {
            bitmap?.recycle()
        }
    }
}