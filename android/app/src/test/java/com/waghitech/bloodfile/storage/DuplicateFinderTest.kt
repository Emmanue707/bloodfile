package com.waghitech.bloodfile.storage

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DuplicateFinderTest {
    private val hashA = byteArrayOf(1, 2, 3)
    private val hashB = byteArrayOf(9, 9, 9)

  private val hasher = DeterministicTestHasher(
        mapOf(
            "/storage/Download/a.bin" to hashA,
            "/storage/Download/b.bin" to hashA,
            "/storage/Download/unique.bin" to hashB,
            "/storage/DCIM/c.bin" to hashA,
            "/storage/Movies/d.bin" to hashA,
        ),
    )

    @Test
    fun twoStageDuplicateFinderKeepsOneCopy() {
        val files = listOf(
            file("/storage/Download/a.bin", 1000),
            file("/storage/Download/b.bin", 1000),
            file("/storage/Download/unique.bin", 1000),
            file("/storage/DCIM/c.bin", 2000),
            file("/storage/Movies/d.bin", 2000),
        )
        val result = DuplicateFinder.findDuplicates(files, hasher)
        assertEquals(1000L, result.downloadsReclaimable)
        assertEquals(3000L, result.filesReclaimable)
        val dlGroup = result.duplicateDownloads.first()
        val extras = DuplicateFinder.pathsToClearKeepingOneCopy(dlGroup)
        assertEquals(1, extras.size)
        assertEquals("/storage/Download/b.bin", extras.single())
        assertEquals(1000L, DuplicateFinder.totalReclaimable(result.duplicateDownloads))
    }

    @Test
    fun sameSizeDifferentHashNotDuplicate() {
        val files = listOf(
            file("/storage/Download/a.bin", 500),
            file("/storage/Download/unique.bin", 500),
        )
        val result = DuplicateFinder.findDuplicates(files, hasher)
        assertTrue(result.duplicateDownloads.isEmpty())
    }

    private fun file(path: String, size: Long) = ScannedFile(
        path = path,
        name = path.substringAfterLast('/'),
        parentPath = path.substringBeforeLast('/'),
        sizeBytes = size,
        lastModified = 0,
        category = StorageCategory.Others,
    )
}