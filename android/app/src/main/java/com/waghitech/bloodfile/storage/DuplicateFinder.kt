package com.waghitech.bloodfile.storage

import java.util.Arrays

data class DuplicateGroup(
    val hashKey: String,
    val sizeBytes: Long,
    val paths: List<String>,
) {
    val reclaimableBytes: Long
        get() = if (paths.size <= 1) 0L else sizeBytes * (paths.size - 1)
}

data class DuplicateScanResult(
    val duplicateDownloads: List<DuplicateGroup>,
    val duplicateFiles: List<DuplicateGroup>,
) {
    val downloadsReclaimable: Long = duplicateDownloads.sumOf { it.reclaimableBytes }
    val filesReclaimable: Long = duplicateFiles.sumOf { it.reclaimableBytes }
}

object DuplicateFinder {
    fun findDuplicates(
        files: List<ScannedFile>,
        hasher: FileHasher,
        downloadPathMarker: String = "/Download/",
    ): DuplicateScanResult {
        val bySize = files
            .asSequence()
            .filter { it.sizeBytes > 0L }
            .groupBy { it.sizeBytes }
            .filter { (_, group) -> group.size > 1 }

        val hashGroups = mutableMapOf<String, MutableList<String>>()
        bySize.values.forEach { sameSizeFiles ->
            val byHash = mutableMapOf<String, MutableList<String>>()
            sameSizeFiles.forEach { file ->
                val digest = hasher.hashFile(file.path) ?: return@forEach
                val key = bytesToHex(digest) + ":" + file.sizeBytes
                byHash.getOrPut(key) { mutableListOf() }.add(file.path)
            }
            byHash.filter { (_, paths) -> paths.size > 1 }.forEach { (key, paths) ->
                hashGroups.getOrPut(key) { mutableListOf() }.addAll(paths)
            }
        }

        val groups = hashGroups.map { (key, paths) ->
            val size = key.substringAfterLast(':').toLongOrNull() ?: 0L
            DuplicateGroup(key, size, paths.distinct().sorted())
        }

        val downloads = groups.filter { g -> g.paths.any { it.contains(downloadPathMarker, ignoreCase = true) } }
        val all = groups.filter { g -> g.paths.size > 1 }
        return DuplicateScanResult(
            duplicateDownloads = downloads.sortedByDescending { it.reclaimableBytes },
            duplicateFiles = all.sortedByDescending { it.reclaimableBytes },
        )
    }

    fun pathsToClearKeepingOneCopy(group: DuplicateGroup): List<String> {
        if (group.paths.size <= 1) return emptyList()
        val kept = group.paths.min()
        return group.paths.filter { it != kept }
    }

    fun totalReclaimable(groups: List<DuplicateGroup>): Long = groups.sumOf { it.reclaimableBytes }

    private fun bytesToHex(bytes: ByteArray): String =
        bytes.joinToString("") { "%02x".format(it) }
}

class DeterministicTestHasher(private val pathToHash: Map<String, ByteArray>) : FileHasher {
    override fun hashFile(path: String): ByteArray? = pathToHash[path]?.let { Arrays.copyOf(it, it.size) }
}