package com.waghitech.bloodfile.ui.home

import com.waghitech.bloodfile.vault.Formatters
import kotlin.math.roundToInt

object HomeTileStats {
    fun vaultSubtitle(storedBytes: Long, percentSaved: Int): String =
        "${Formatters.humanBytes(storedBytes)} · ${percentSaved.coerceIn(0, 100)}% saved"

    fun storageSubtitle(usedBytes: Long, totalBytes: Long): String =
        "${Formatters.humanBytes(usedBytes)} / ${Formatters.humanBytes(totalBytes)}"

    fun countAndSize(count: Int, bytes: Long): String =
        if (count <= 0) Formatters.humanBytes(bytes)
        else "$count · ${Formatters.humanBytes(bytes)}"

    fun percentUsed(usedBytes: Long, totalBytes: Long): String {
        if (totalBytes <= 0) return "0%"
        val pct = ((usedBytes * 100.0) / totalBytes).roundToInt().coerceIn(0, 100)
        return "$pct%"
    }

    fun vaultPercentSaved(originalBytes: Long, storedBytes: Long): Int {
        if (originalBytes <= 0 || storedBytes >= originalBytes) return 0
        return (((originalBytes - storedBytes) * 100.0) / originalBytes).roundToInt().coerceIn(0, 100)
    }
}