package com.waghitech.bloodfile.storage

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LargeFileFinderTest {
    @Test
    fun filtersAbove10MbAndSortsDescending() {
        val small = 5L * 1024 * 1024
        val large = 12L * 1024 * 1024
        val huge = 40L * 1024 * 1024
        val files = listOf(
            ScannedFile("/s", "s", "/", small, 0, StorageCategory.Others),
            ScannedFile("/l", "l", "/", large, 0, StorageCategory.Others),
            ScannedFile("/h", "h", "/", huge, 0, StorageCategory.Others),
        )
        val result = LargeFileFinder.filterAndSort(files)
        assertEquals(2, result.size)
        assertEquals(huge, result[0].sizeBytes)
        assertEquals(large, result[1].sizeBytes)
        assertTrue(result.all { it.sizeBytes >= LargeFileFinder.MIN_BYTES })
    }
}