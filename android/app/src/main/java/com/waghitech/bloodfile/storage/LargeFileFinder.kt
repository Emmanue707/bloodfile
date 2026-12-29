package com.waghitech.bloodfile.storage

object LargeFileFinder {
    const val MIN_BYTES: Long = 10L * 1024L * 1024L

    fun filterAndSort(files: List<ScannedFile>, minBytes: Long = MIN_BYTES): List<ScannedFile> =
        files
            .asSequence()
            .filter { it.sizeBytes >= minBytes }
            .sortedByDescending { it.sizeBytes }
            .toList()
}