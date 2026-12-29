package com.waghitech.bloodfile.storage

import android.os.Environment
import java.io.File

object StorageScanner {
    fun volumeInfo(root: File = Environment.getExternalStorageDirectory()): StorageVolumeInfo {
        val stat = android.os.StatFs(root.absolutePath)
        val block = stat.blockSizeLong
        val total = stat.blockCountLong * block
        val free = stat.availableBlocksLong * block
        return StorageVolumeInfo(total, free)
    }

    fun scanTree(
        roots: List<File>,
        onProgress: (String) -> Unit = {},
        shouldSkipDir: (File) -> Boolean = { dir ->
            val name = dir.name
            name.startsWith(".") || name == "Android" && dir.parentFile?.name == "data"
        },
    ): List<ScannedFile> {
        val out = mutableListOf<ScannedFile>()
        roots.forEach { root ->
            if (!root.exists()) return@forEach
            walk(root, shouldSkipDir, onProgress, out)
        }
        return out
    }

    private fun walk(
        dir: File,
        shouldSkipDir: (File) -> Boolean,
        onProgress: (String) -> Unit,
        out: MutableList<ScannedFile>,
    ) {
        if (!dir.isDirectory || !dir.canRead()) return
        onProgress(dir.absolutePath)
        dir.listFiles()?.forEach { child ->
            if (child.isDirectory) {
                if (!shouldSkipDir(child)) {
                    walk(child, shouldSkipDir, onProgress, out)
                }
            } else if (child.isFile && child.length() > 0L) {
                val path = child.absolutePath
                out.add(
                    ScannedFile(
                        path = path,
                        name = child.name,
                        parentPath = child.parent ?: "",
                        sizeBytes = child.length(),
                        lastModified = child.lastModified(),
                        category = FileCategoryClassifier.fromPath(path),
                    ),
                )
            }
        }
    }

    fun downloadFolder(): File =
        Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)

    fun recentFiles(files: List<ScannedFile>, limit: Int = 500): List<ScannedFile> =
        files.sortedByDescending { it.lastModified }.take(limit)
}