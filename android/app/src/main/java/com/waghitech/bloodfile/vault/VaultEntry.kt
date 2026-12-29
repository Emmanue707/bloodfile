package com.waghitech.bloodfile.vault

import org.json.JSONObject

data class VaultEntry(
    val id: Long,
    val name: String,
    val path: String,
    val isDir: Boolean,
    val originalSize: Long,
    val storedSize: Long,
    val compressedChunks: Long,
    val rawChunks: Long,
    val mtimeSecs: Long,
) {
    companion object {
        fun parse(obj: JSONObject): VaultEntry = VaultEntry(
            id = obj.getLong("id"),
            name = obj.getString("name"),
            path = obj.getString("path"),
            isDir = obj.getBoolean("is_dir"),
            originalSize = obj.getLong("original_size"),
            storedSize = obj.getLong("stored_size"),
            compressedChunks = obj.getLong("compressed_chunks"),
            rawChunks = obj.getLong("raw_chunks"),
            mtimeSecs = obj.getLong("mtime_secs"),
        )

        fun parseArray(json: ByteArray): List<VaultEntry> {
            if (json.isEmpty()) return emptyList()
            val text = json.toString(Charsets.UTF_8)
            val arr = org.json.JSONArray(text)
            return buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    add(parse(arr.getJSONObject(i)))
                }
            }
        }
    }
}