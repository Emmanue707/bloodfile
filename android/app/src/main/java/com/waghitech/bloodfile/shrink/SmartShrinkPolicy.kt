package com.waghitech.bloodfile.shrink

import java.util.Locale

enum class ShrinkFileKind {
    PHOTO,
    VIDEO,
    OTHER,
}

data class KeepSmallerDecision(
    val useShrunk: Boolean,
    val originalBytes: Long,
    val shrunkBytes: Long,
) {
    val savingsPercent: Int
        get() = if (originalBytes <= 0 || !useShrunk) {
            0
        } else {
            ((originalBytes - shrunkBytes) * 100.0 / originalBytes).toInt().coerceIn(0, 100)
        }
}

object SmartShrinkPolicy {
    private val photoExtensions = setOf("jpg", "jpeg", "png", "bmp", "webp")
    private val videoExtensions = setOf("mp4", "mov", "m4v", "mkv", "webm")

    fun extensionOf(fileName: String): String? {
        val base = fileName.substringAfterLast('/', fileName)
        val dot = base.lastIndexOf('.')
        if (dot <= 0 || dot == base.lastIndex) return null
        return base.substring(dot + 1).lowercase(Locale.US)
    }

    fun fileKind(fileName: String): ShrinkFileKind {
        val ext = extensionOf(fileName) ?: return ShrinkFileKind.OTHER
        return when {
            ext in photoExtensions -> ShrinkFileKind.PHOTO
            ext in videoExtensions -> ShrinkFileKind.VIDEO
            else -> ShrinkFileKind.OTHER
        }
    }

    fun outputFileName(originalName: String, kind: ShrinkFileKind): String {
        val base = originalName.substringAfterLast('/')
        val dot = base.lastIndexOf('.')
        val stem = if (dot > 0) base.substring(0, dot) else base
        val ext = when (kind) {
            ShrinkFileKind.PHOTO -> "webp"
            ShrinkFileKind.VIDEO -> "mp4"
            ShrinkFileKind.OTHER -> extensionOf(base) ?: "bin"
        }
        return "$stem.$ext"
    }

    fun mimeForShrunk(kind: ShrinkFileKind): String? = when (kind) {
        ShrinkFileKind.PHOTO -> "image/webp"
        ShrinkFileKind.VIDEO -> "video/mp4"
        ShrinkFileKind.OTHER -> null
    }

    fun keepSmaller(originalBytes: Long, shrunkBytes: Long): KeepSmallerDecision {
        val useShrunk = shrunkBytes > 0 && shrunkBytes < originalBytes
        return KeepSmallerDecision(useShrunk, originalBytes, shrunkBytes)
    }

    fun formatImportFeedback(decision: KeepSmallerDecision, shrinkAttempted: Boolean): String? {
        if (!shrinkAttempted) return null
        return if (decision.useShrunk) {
            "Smart Shrink saved ${decision.savingsPercent}%"
        } else {
            "Kept original"
        }
    }
}