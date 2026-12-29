package com.waghitech.bloodfile.storage

fun interface FileHasher {
    fun hashFile(path: String): ByteArray?
}

object BloodFileHasher : FileHasher {
    override fun hashFile(path: String): ByteArray? =
        com.waghitech.bloodfile.nativebridge.BloodVaultNative.blake3File(path)
}