package com.waghitech.bloodfile.provider

import com.waghitech.bloodfile.vault.ROOT_ENTRY_ID
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DocumentIdsTest {
    @Test
    fun rootId() {
        assertEquals("1", DocumentIds.ROOT_DOCUMENT_ID)
        assertEquals(ROOT_ENTRY_ID, DocumentIds.decode(DocumentIds.ROOT_DOCUMENT_ID))
    }

    @Test
    fun roundTrip() {
        assertEquals(42L, DocumentIds.decode(DocumentIds.encode(42)))
        assertNull(DocumentIds.decode("not-a-number"))
    }
}