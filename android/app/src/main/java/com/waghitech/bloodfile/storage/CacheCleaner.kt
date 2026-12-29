package com.waghitech.bloodfile.storage

import android.content.Context
import java.io.File

object CacheCleaner {
    fun clearAppCaches(context: Context, extraTempDirs: List<File> = emptyList()): Long {
        var freed = 0L
        freed += deleteTreeContents(context.cacheDir)
        context.externalCacheDir?.let { freed += deleteTreeContents(it) }
        extraTempDirs.forEach { freed += deleteTreeContents(it) }
        return freed
    }

    private fun deleteTreeContents(dir: File?): Long {
        if (dir == null || !dir.exists()) return 0L
        var bytes = 0L
        dir.listFiles()?.forEach { child ->
            bytes += deleteRec(child)
        }
        return bytes
    }

    private fun deleteRec(file: File): Long {
        if (file.isDirectory) {
            var sum = 0L
            file.listFiles()?.forEach { sum += deleteRec(it) }
            file.delete()
            return sum
        }
        val len = file.length()
        return if (file.delete()) len else 0L
    }
}