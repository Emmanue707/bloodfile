package com.waghitech.bloodfile.vault

import java.util.Locale
import kotlin.math.ln
import kotlin.math.pow

object Formatters {
    fun humanBytes(bytes: Long): String {
        if (bytes < 0) return "0 B"
        if (bytes < 1024) return "$bytes B"
        val units = arrayOf("B", "KB", "MB", "GB", "TB")
        val digitGroups = (ln(bytes.toDouble()) / ln(1024.0)).toInt().coerceIn(0, units.lastIndex)
        val value = bytes / 1024.0.pow(digitGroups.toDouble())
        return String.format(Locale.US, "%.1f %s", value, units[digitGroups])
    }

    fun compressionBadge(original: Long, stored: Long): String {
        if (original <= 0) return "Stored raw"
        if (stored >= original) return "Stored raw"
        val pct = ((original - stored) * 100.0 / original).toInt().coerceIn(0, 100)
        return "${humanBytes(original)} → ${humanBytes(stored)} · $pct% saved"
    }
}