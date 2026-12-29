package com.waghitech.bloodfile.vault

data class VaultStats(
    val fileCount: Long,
    val dirCount: Long,
    val totalOriginalBytes: Long,
    val totalStoredBytes: Long,
    val uniqueChunks: Long,
    val totalChunkRefs: Long,
    val dedupSavedBytes: Long,
) {
    val bytesSaved: Long get() = (totalOriginalBytes - totalStoredBytes).coerceAtLeast(0)
    val percentSaved: Int
        get() = if (totalOriginalBytes == 0L) 0
        else ((bytesSaved * 100.0) / totalOriginalBytes).toInt().coerceIn(0, 100)

    companion object {
        fun fromNative(fields: LongArray): VaultStats = VaultStats(
            fileCount = fields[0],
            dirCount = fields[1],
            totalOriginalBytes = fields[2],
            totalStoredBytes = fields[3],
            uniqueChunks = fields[4],
            totalChunkRefs = fields[5],
            dedupSavedBytes = fields[6],
        )
    }
}