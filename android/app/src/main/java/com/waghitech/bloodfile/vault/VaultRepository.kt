package com.waghitech.bloodfile.vault

import android.content.Context
import android.net.Uri
import com.waghitech.bloodfile.nativebridge.BloodVaultNative
import java.io.File
import java.io.FileOutputStream

object VaultRepository {
  @Volatile private var handle: Long = 0
  @Volatile private var vaultDir: File? = null

  @Synchronized
  fun ensureOpen(context: Context): Long {
    if (handle != 0L) return handle
    val dir = File(context.filesDir, "vault").apply { mkdirs() }
    vaultDir = dir
    val h = BloodVaultNative.open(dir.absolutePath)
    if (h == 0L) throw IllegalStateException("Failed to open vault")
    handle = h
    return h
  }

  fun vaultPath(context: Context): File {
    ensureOpen(context)
    return vaultDir ?: File(context.filesDir, "vault")
  }

  @Synchronized
  fun close() {
    if (handle != 0L) {
      BloodVaultNative.close(handle)
      handle = 0
    }
  }

  private fun h(context: Context): Long = ensureOpen(context)

  fun stats(context: Context): VaultStats? =
    BloodVaultNative.vaultStats(h(context))?.let(VaultStats::fromNative)

  fun listChildren(context: Context, parentId: Long): List<VaultEntry> {
    val json = BloodVaultNative.listChildrenJson(h(context), parentId) ?: return emptyList()
    return VaultEntry.parseArray(json)
  }

  fun search(context: Context, parentId: Long, query: String): List<VaultEntry> {
    val json = BloodVaultNative.searchJson(h(context), parentId, query) ?: return emptyList()
    return VaultEntry.parseArray(json)
  }

  fun stat(context: Context, entryId: Long): VaultEntryStat? =
    BloodVaultNative.stat(h(context), entryId)?.let(VaultEntryStat::fromNative)

  fun mkdir(context: Context, parentId: Long, name: String): Long {
    val id = BloodVaultNative.mkdir(h(context), parentId, name)
    if (id < 0) throw VaultException("mkdir failed: $id")
    BloodVaultNative.flush(h(context))
    return id
  }

  fun createFile(context: Context, parentId: Long, name: String): Long {
    val id = BloodVaultNative.createFile(h(context), parentId, name)
    if (id < 0) throw VaultException("createFile failed: $id")
    BloodVaultNative.flush(h(context))
    return id
  }

  fun importFile(context: Context, parentId: Long, name: String, src: File): Long =
    importFromPath(context, parentId, name, src)

  fun importFromPath(context: Context, parentId: Long, name: String, src: File): Long {
    val id = BloodVaultNative.importFile(h(context), parentId, name, src.absolutePath)
    if (id < 0) throw VaultException("import failed: $id")
    BloodVaultNative.flush(h(context))
    return id
  }

  fun importFromUri(context: Context, parentId: Long, name: String, uri: Uri): Long {
    val temp = File.createTempFile("bf-import-", ".tmp", context.cacheDir)
    try {
      context.contentResolver.openInputStream(uri).use { input ->
        requireNotNull(input) { "Cannot open URI" }
        FileOutputStream(temp).use { output -> input.copyTo(output) }
      }
      return importFromPath(context, parentId, name, temp)
    } finally {
      temp.delete()
    }
  }

  fun exportToPath(context: Context, entryId: Long, dst: File): Int {
    val rc = BloodVaultNative.exportFile(h(context), entryId, dst.absolutePath)
    if (rc != 0) throw VaultException("export failed: $rc")
    return rc
  }

  fun exportToUri(context: Context, entryId: Long, uri: Uri): Int {
    val temp = File.createTempFile("bf-export-", ".tmp", context.cacheDir)
    try {
      exportToPath(context, entryId, temp)
      context.contentResolver.openOutputStream(uri).use { output ->
        requireNotNull(output) { "Cannot open URI for write" }
        temp.inputStream().use { input -> input.copyTo(output) }
      }
      return 0
    } finally {
      temp.delete()
    }
  }

  fun read(context: Context, entryId: Long, offset: Long, buf: ByteArray): Int =
    BloodVaultNative.read(h(context), entryId, offset, buf, buf.size)

  fun write(context: Context, entryId: Long, offset: Long, data: ByteArray, len: Int): Int =
    BloodVaultNative.write(h(context), entryId, offset, data, len)

  fun flush(context: Context): Int = BloodVaultNative.flush(h(context))

  fun truncate(context: Context, entryId: Long, newSize: Long): Int =
    BloodVaultNative.truncate(h(context), entryId, newSize)

  fun rename(context: Context, entryId: Long, newName: String): Int {
    val rc = BloodVaultNative.rename(h(context), entryId, newName)
    if (rc == 0) BloodVaultNative.flush(h(context))
    return rc
  }

  fun delete(context: Context, entryId: Long): Int {
    val rc = BloodVaultNative.delete(h(context), entryId)
    if (rc == 0) BloodVaultNative.flush(h(context))
    return rc
  }
}

class VaultException(message: String) : RuntimeException(message)