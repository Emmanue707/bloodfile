package com.waghitech.bloodfile.ui.home

import org.junit.Assert.assertEquals
import org.junit.Test

class HomeTileStatsTest {
    @Test
    fun formatsVaultAndStorageSubtitles() {
        assertEquals("10.0 MB · 25% saved", HomeTileStats.vaultSubtitle(10L * 1024 * 1024, 25))
        assertEquals("50%", HomeTileStats.percentUsed(50, 100))
        assertEquals(50, HomeTileStats.vaultPercentSaved(200, 100))
        assertEquals("3 · 1.0 KB", HomeTileStats.countAndSize(3, 1024))
    }
}