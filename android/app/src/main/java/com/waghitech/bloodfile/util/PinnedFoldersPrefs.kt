package com.waghitech.bloodfile.util

import android.content.Context
import org.json.JSONArray

/** Pinned drawer favorites: built-in screens and folder paths. */
class PinnedFoldersPrefs(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun allPins(): List<PinnedItem> {
        val raw = prefs.getString(KEY_PINS, null)
        if (raw.isNullOrBlank()) return defaultPins()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val s = arr.optString(i, "").trim()
                if (s.isEmpty()) null else PinnedItem.decode(s)
            }
        }.getOrDefault(defaultPins()).ifEmpty { defaultPins() }
    }

    fun isPinned(key: String): Boolean = allPins().any { it.storageKey == key }

    fun pin(item: PinnedItem) {
        val merged = (allPins().filter { it.storageKey != item.storageKey } + item)
            .distinctBy { it.storageKey }
        save(merged)
    }

    fun unpin(storageKey: String) {
        val next = allPins().filter { it.storageKey != storageKey }
        save(if (next.isEmpty()) defaultPins() else next)
    }

    fun toggleFolderPin(path: String, label: String) {
        val key = PinnedItem.folderKey(path)
        if (isPinned(key)) unpin(key) else pin(PinnedItem.Folder(path, label))
    }

    private fun save(items: List<PinnedItem>) {
        val arr = JSONArray()
        items.forEach { arr.put(it.storageKey) }
        prefs.edit().putString(KEY_PINS, arr.toString()).apply()
    }

    sealed class PinnedItem(val storageKey: String, val label: String) {
        data object Vault : PinnedItem(KEY_VAULT, "Compressed Vault")
        data object Downloads : PinnedItem(KEY_DOWNLOADS, "Downloads")

        data class Folder(val path: String, val displayLabel: String) :
            PinnedItem(folderKey(path), displayLabel)

        companion object {
            const val KEY_VAULT = "screen:vault"
            const val KEY_DOWNLOADS = "screen:downloads"

            fun folderKey(path: String): String = "path:$path"

            fun decode(key: String): PinnedItem? = when {
                key == KEY_VAULT -> Vault
                key == KEY_DOWNLOADS -> Downloads
                key.startsWith("path:") -> {
                    val path = key.removePrefix("path:")
                    Folder(path, path.substringAfterLast('/').ifEmpty { path })
                }
                else -> null
            }
        }
    }

    companion object {
        private const val PREFS_NAME = "bloodfile_drawer_pins"
        private const val KEY_PINS = "pins"

        fun defaultPins(): List<PinnedItem> =
            listOf(PinnedItem.Vault, PinnedItem.Downloads)
    }
}