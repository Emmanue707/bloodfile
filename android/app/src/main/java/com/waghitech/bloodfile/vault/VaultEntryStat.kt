package com.waghitech.bloodfile.vault

data class VaultEntryStat(
    val entryId: Long,
    val parentId: Long,
    val isDir: Boolean,
    val originalSize: Long,
    val storedSize: Long,
    val compressedChunks: Long,
    val rawChunks: Long,
    val mtimeSecs: Long,
) {
    companion object {
        fun fromNative(fields: LongArray): VaultEntryStat = VaultEntryStat(
            entryId = fields[0],
            parentId = fields[1],
            isDir = fields[2] != 0L,
            originalSize = fields[3],
            storedSize = fields[4],
            compressedChunks = fields[5],
            rawChunks = fields[6],
            mtimeSecs = fields[7],
        )
    }
}