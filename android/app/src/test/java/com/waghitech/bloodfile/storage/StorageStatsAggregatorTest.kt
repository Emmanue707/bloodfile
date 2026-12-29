package com.waghitech.bloodfile.storage

import org.junit.Assert.assertEquals
import org.junit.Test

class StorageStatsAggregatorTest {
    @Test
    fun aggregatesByCategory() {
        val files = listOf(
            ScannedFile("/a.jpg", "a.jpg", "/a", 100, 0, StorageCategory.Images),
            ScannedFile("/b.jpg", "b.jpg", "/b", 200, 0, StorageCategory.Images),
            ScannedFile("/c.mp3", "c.mp3", "/c", 50, 0, StorageCategory.Audio),
        )
        val map = StorageStatsAggregator.aggregateByCategory(files)
        assertEquals(300L, map.getValue(StorageCategory.Images).bytes)
        assertEquals(2, map.getValue(StorageCategory.Images).fileCount)
        assertEquals(50L, map.getValue(StorageCategory.Audio).bytes)
        assertEquals(350L, StorageStatsAggregator.totalBytes(files))
    }

    @Test
    fun classifierPicksCategories() {
        assertEquals(StorageCategory.Images, FileCategoryClassifier.fromFileName("photo.webp"))
        assertEquals(StorageCategory.Archives, FileCategoryClassifier.fromFileName("app.apk"))
        assertEquals(StorageCategory.Documents, FileCategoryClassifier.fromFileName("report.pdf"))
        assertEquals(StorageCategory.Others, FileCategoryClassifier.fromFileName("data.bin"))
    }
}