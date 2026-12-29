package com.waghitech.bloodfile.recycle

import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

data class RecycleBinItem(
    val id: String,
    val originalPath: String,
    val displayName: String,
    val sizeBytes: Long,
    val deletedAtMillis: Long,
    val trashFileName: String,
)

class RecycleBinManager(private val binRoot: File) {
    private val manifestFile = File(binRoot, MANIFEST_NAME)

    init {
        if (!binRoot.exists()) binRoot.mkdirs()
    }

    fun list(): List<RecycleBinItem> {
        if (!manifestFile.isFile) return emptyList()
        return runCatching {
            val arr = JSONArray(manifestFile.readText())
            (0 until arr.length()).mapNotNull { i ->
                parseItem(arr.getJSONObject(i))
            }.sortedByDescending { it.deletedAtMillis }
        }.getOrDefault(emptyList())
    }

    fun totalSizeBytes(): Long = list().sumOf { it.sizeBytes }

    fun moveToRecycleBin(source: File, originalPath: String = source.absolutePath): RecycleBinItem? =
        moveToBin(source, originalPath)

    fun moveToBin(source: File, originalPath: String = source.absolutePath): RecycleBinItem? {
        if (!source.isFile || !source.canRead()) return null
        val id = UUID.randomUUID().toString()
        val trashName = "$id.dat"
        val dest = File(binRoot, trashName)
        if (!source.renameTo(dest)) {
            if (!runCatching {
                source.inputStream().use { input ->
                    dest.outputStream().use { output -> input.copyTo(output) }
                }
                source.delete()
            }.isSuccess) return null
        }
        val item = RecycleBinItem(
            id = id,
            originalPath = originalPath,
            displayName = source.name,
            sizeBytes = dest.length(),
            deletedAtMillis = System.currentTimeMillis(),
            trashFileName = trashName,
        )
        appendItem(item)
        return item
    }

    fun restore(item: RecycleBinItem): File? {
        val trash = File(binRoot, item.trashFileName)
        if (!trash.isFile) {
            removeItem(item.id)
            return null
        }
        var target = File(item.originalPath)
        target.parentFile?.mkdirs()
        if (target.exists()) {
            target = collisionSafeRename(target)
        }
        if (!trash.renameTo(target)) return null
        removeItem(item.id)
        return target
    }

    fun deletePermanently(item: RecycleBinItem): Boolean {
        val trash = File(binRoot, item.trashFileName)
        trash.delete()
        removeItem(item.id)
        return true
    }

    fun emptyAll(): Int {
        val items = list()
        items.forEach { deletePermanently(it) }
        return items.size
    }

    private fun collisionSafeRename(target: File): File {
        val parent = target.parentFile ?: return target
        val base = target.nameWithoutExtension
        val ext = target.extension.let { if (it.isEmpty()) "" else ".$it" }
        var n = 1
        var candidate = target
        while (candidate.exists()) {
            candidate = File(parent, "${base}_restored_$n$ext")
            n++
        }
        return candidate
    }

    private fun appendItem(item: RecycleBinItem) {
        val arr = if (manifestFile.isFile) JSONArray(manifestFile.readText()) else JSONArray()
        arr.put(toJson(item))
        manifestFile.writeText(arr.toString())
    }

    private fun removeItem(id: String) {
        if (!manifestFile.isFile) return
        val arr = JSONArray(manifestFile.readText())
        val out = JSONArray()
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            if (obj.optString("id") != id) out.put(obj)
        }
        manifestFile.writeText(out.toString())
    }

    private fun parseItem(obj: JSONObject): RecycleBinItem? {
        val id = obj.optString("id", "") ?: return null
        if (id.isEmpty()) return null
        return RecycleBinItem(
            id = id,
            originalPath = obj.optString("originalPath", ""),
            displayName = obj.optString("displayName", ""),
            sizeBytes = obj.optLong("sizeBytes", 0L),
            deletedAtMillis = obj.optLong("deletedAtMillis", 0L),
            trashFileName = obj.optString("trashFileName", "$id.dat"),
        )
    }

    private fun toJson(item: RecycleBinItem): JSONObject = JSONObject()
        .put("id", item.id)
        .put("originalPath", item.originalPath)
        .put("displayName", item.displayName)
        .put("sizeBytes", item.sizeBytes)
        .put("deletedAtMillis", item.deletedAtMillis)
        .put("trashFileName", item.trashFileName)

    companion object {
        const val MANIFEST_NAME = "recycle_manifest.json"
    }
}