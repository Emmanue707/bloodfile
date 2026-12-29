package com.waghitech.bloodfile.vault

import org.junit.Assert.assertEquals
import org.junit.Test

class MimeTypesTest {
    @Test
    fun mapsCommonExtensions() {
        assertEquals("image/*", MimeTypes.forFileName("photo.JPG"))
        assertEquals("video/*", MimeTypes.forFileName("clip.mp4"))
        assertEquals("audio/*", MimeTypes.forFileName("song.flac"))
        assertEquals("application/pdf", MimeTypes.forFileName("doc.pdf"))
        assertEquals("text/*", MimeTypes.forFileName("readme.md"))
        assertEquals("application/octet-stream", MimeTypes.forFileName("data.bin"))
    }
}