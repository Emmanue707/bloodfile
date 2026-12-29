package com.waghitech.bloodfile.storage

object StorageStatsAggregator {
    fun aggregateByCategory(files: List<ScannedFile>): Map<StorageCategory, CategoryStats> {
        val map = StorageCategory.entries.associateWith { CategoryStats() }.toMutableMap()
        files.forEach { file ->
            val cur = map.getValue(file.category)
            map[file.category] = cur.copy(
                bytes = cur.bytes + file.sizeBytes,
                fileCount = cur.fileCount + 1,
            )
        }
        return map
    }

    fun totalBytes(files: List<ScannedFile>): Long = files.sumOf { it.sizeBytes }
}