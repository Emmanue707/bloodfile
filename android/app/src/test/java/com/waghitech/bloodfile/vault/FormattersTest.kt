package com.waghitech.bloodfile.vault

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FormattersTest {
    @Test
    fun humanBytes_formatsSteps() {
        assertEquals("512 B", Formatters.humanBytes(512))
        assertEquals("1.0 KB", Formatters.humanBytes(1024))
        assertTrue(Formatters.humanBytes(12_400_000).contains("MB"))
    }

    @Test
    fun compressionBadge_saved() {
        val badge = Formatters.compressionBadge(100, 20)
        assertTrue(badge.contains("80% saved"))
    }

    @Test
    fun compressionBadge_rawWhenNotSmaller() {
        assertEquals("Stored raw", Formatters.compressionBadge(100, 100))
    }
}