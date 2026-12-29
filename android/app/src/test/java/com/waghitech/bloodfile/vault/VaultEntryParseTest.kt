package com.waghitech.bloodfile.vault

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class VaultEntryParseTest {
    @Test
    fun parsesJsonArray() {
        val json = """
            [{"id":2,"name":"a.txt","path":"/a.txt","is_dir":false,
              "original_size":10,"stored_size":5,"compressed_chunks":1,
              "raw_chunks":0,"mtime_secs":100}]
        """.trimIndent().toByteArray(Charsets.UTF_8)
        val entries = VaultEntry.parseArray(json)
        assertEquals(1, entries.size)
        assertEquals("a.txt", entries[0].name)
        assertFalse(entries[0].isDir)
        assertEquals(10, entries[0].originalSize)
    }
}