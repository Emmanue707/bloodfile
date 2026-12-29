package com.waghitech.bloodfile.storage

enum class StorageCategory {
    Images,
    Audio,
    Videos,
    Documents,
    Archives,
    Others,
}

object FileCategoryClassifier {
    private val imageExt = setOf("jpg", "jpeg", "png", "gif", "webp", "bmp", "heic", "heif", "raw", "dng")
    private val audioExt = setOf("mp3", "wav", "flac", "ogg", "m4a", "aac", "wma", "opus")
    private val videoExt = setOf("mp4", "mkv", "avi", "mov", "webm", "m4v", "3gp", "flv")
    private val docExt = setOf("pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "txt", "rtf", "odt", "csv")
    private val archiveExt = setOf("zip", "rar", "7z", "tar", "gz", "bz2", "xz", "apk")

    fun fromFileName(name: String): StorageCategory {
        val ext = name.substringAfterLast('.', "").lowercase()
        return when {
            ext in imageExt -> StorageCategory.Images
            ext in audioExt -> StorageCategory.Audio
            ext in videoExt -> StorageCategory.Videos
            ext in docExt -> StorageCategory.Documents
            ext in archiveExt -> StorageCategory.Archives
            else -> StorageCategory.Others
        }
    }

    fun fromPath(path: String): StorageCategory = fromFileName(path.substringAfterLast('/'))
}

data class CategoryStats(
    val bytes: Long = 0L,
    val fileCount: Int = 0,
) {
    fun plus(other: CategoryStats): CategoryStats =
        CategoryStats(bytes + other.bytes, fileCount + other.fileCount)
}

data class StorageVolumeInfo(
    val totalBytes: Long,
    val freeBytes: Long,
) {
    val usedBytes: Long get() = (totalBytes - freeBytes).coerceAtLeast(0L)
    val usedPercent: Int
        get() = if (totalBytes <= 0) 0 else ((usedBytes * 100) / totalBytes).toInt().coerceIn(0, 100)
}

data class ScannedFile(
    val path: String,
    val name: String,
    val parentPath: String,
    val sizeBytes: Long,
    val lastModified: Long,
    val category: StorageCategory,
)