package com.waghitech.bloodfile.shrink

import android.content.Context
import android.net.Uri
import com.waghitech.bloodfile.vault.VaultRepository
import java.io.File
import java.io.FileOutputStream

data class ImportOutcome(
    val entryId: Long,
    val fileName: String,
    val feedback: String?,
)

fun interface PhotoShrinkFn {
    fun shrink(context: Context, source: File): File?
}

fun interface VideoShrinkFn {
    fun shrink(context: Context, source: File, isCancelled: () -> Boolean): File?
}

fun interface VaultImportFn {
    fun import(context: Context, parentId: Long, name: String, file: File): Long
}

class SmartShrinkImporter(
    private val photoShrink: PhotoShrinkFn = PhotoShrinkFn(PhotoShrinker::shrink),
    private val videoShrink: VideoShrinkFn = VideoShrinkFn(VideoShrinker::shrink),
    private val importPath: VaultImportFn = VaultImportFn { c, p, n, f ->
        VaultRepository.importFromPath(c, p, n, f)
    },
) {
    fun importFromPath(
        context: Context,
        parentId: Long,
        name: String,
        src: File,
        smartShrinkEnabled: Boolean,
        isCancelled: () -> Boolean = { false },
    ): ImportOutcome {
        val temps = mutableListOf<File>()
        try {
            val originalBytes = src.length()
            val kind = SmartShrinkPolicy.fileKind(name)
            var shrinkAttempted = false

            if (smartShrinkEnabled && kind != ShrinkFileKind.OTHER) {
                shrinkAttempted = true
                val shrunk = runCatching {
                    when (kind) {
                        ShrinkFileKind.PHOTO -> photoShrink.shrink(context, src)
                        ShrinkFileKind.VIDEO -> videoShrink.shrink(context, src, isCancelled)
                        ShrinkFileKind.OTHER -> null
                    }
                }.getOrNull()
                if (shrunk != null) {
                    temps.add(shrunk)
                    val decision = SmartShrinkPolicy.keepSmaller(originalBytes, shrunk.length())
                    if (decision.useShrunk) {
                        val outName = SmartShrinkPolicy.outputFileName(name, kind)
                        val id = importPath.import(context, parentId, outName, shrunk)
                        val feedback = SmartShrinkPolicy.formatImportFeedback(decision, shrinkAttempted)
                        return ImportOutcome(id, outName, feedback)
                    }
                }
            }

            val id = importPath.import(context, parentId, name, src)
            val feedback = SmartShrinkPolicy.formatImportFeedback(
                SmartShrinkPolicy.keepSmaller(originalBytes, originalBytes),
                shrinkAttempted,
            )
            return ImportOutcome(id, name, feedback)
        } finally {
            temps.forEach { it.delete() }
        }
    }

    fun importFromUri(
        context: Context,
        parentId: Long,
        name: String,
        uri: Uri,
        smartShrinkEnabled: Boolean,
        isCancelled: () -> Boolean = { false },
    ): ImportOutcome {
        val temp = File.createTempFile("bf-import-", ".tmp", context.cacheDir)
        try {
            context.contentResolver.openInputStream(uri).use { input ->
                requireNotNull(input) { "Cannot open URI" }
                FileOutputStream(temp).use { output -> input.copyTo(output) }
            }
            return importFromPath(context, parentId, name, temp, smartShrinkEnabled, isCancelled)
        } finally {
            temp.delete()
        }
    }

    companion object {
        private val instance = SmartShrinkImporter()

        fun get(): SmartShrinkImporter = instance
    }
}