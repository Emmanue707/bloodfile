package com.waghitech.bloodfile.nativebridge

object BloodVaultNative {
    init {
        System.loadLibrary("bloodfile_jni")
    }

    external fun open(path: String): Long
    external fun close(handle: Long): Int
    external fun mkdir(handle: Long, parentId: Long, name: String): Long
    external fun createFile(handle: Long, parentId: Long, name: String): Long
    external fun importFile(handle: Long, parentId: Long, name: String, src: String): Long
    external fun exportFile(handle: Long, entryId: Long, dst: String): Int
    external fun read(handle: Long, entryId: Long, offset: Long, buf: ByteArray, bufLen: Int): Int
    external fun write(handle: Long, entryId: Long, offset: Long, data: ByteArray, dataLen: Int): Int
    external fun truncate(handle: Long, entryId: Long, newSize: Long): Int
    external fun flush(handle: Long): Int
    external fun rename(handle: Long, entryId: Long, newName: String): Int
    external fun delete(handle: Long, entryId: Long): Int
    external fun stat(handle: Long, entryId: Long): LongArray?
    external fun vaultStats(handle: Long): LongArray?
    external fun listChildrenJson(handle: Long, parentId: Long): ByteArray?
    external fun searchJson(handle: Long, parentId: Long, query: String): ByteArray?

    external fun blake3File(path: String): ByteArray?
}