package com.waghitech.bloodfile.shrink

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SmartShrinkPolicyTest {
    @Test
    fun fileKind_photos_caseInsensitive() {
        assertEquals(ShrinkFileKind.PHOTO, SmartShrinkPolicy.fileKind("vacation.JPG"))
        assertEquals(ShrinkFileKind.PHOTO, SmartShrinkPolicy.fileKind("x.PNG"))
        assertEquals(ShrinkFileKind.PHOTO, SmartShrinkPolicy.fileKind("a.WebP"))
    }

    @Test
    fun fileKind_videos_and_paths() {
        assertEquals(ShrinkFileKind.VIDEO, SmartShrinkPolicy.fileKind("dcim/clip.MP4"))
        assertEquals(ShrinkFileKind.VIDEO, SmartShrinkPolicy.fileKind("movie.mkv"))
    }

    @Test
    fun fileKind_other_extensions() {
        assertEquals(ShrinkFileKind.OTHER, SmartShrinkPolicy.fileKind("notes.txt"))
        assertEquals(ShrinkFileKind.OTHER, SmartShrinkPolicy.fileKind("noext"))
        assertEquals(ShrinkFileKind.OTHER, SmartShrinkPolicy.fileKind("archive.tar.gz"))
    }

    @Test
    fun keepSmaller_decisionRule() {
        assertTrue(SmartShrinkPolicy.keepSmaller(100, 40).useShrunk)
        assertFalse(SmartShrinkPolicy.keepSmaller(100, 100).useShrunk)
        assertFalse(SmartShrinkPolicy.keepSmaller(100, 200).useShrunk)
        assertFalse(SmartShrinkPolicy.keepSmaller(100, 0).useShrunk)
        assertFalse(SmartShrinkPolicy.keepSmaller(100, -1).useShrunk)
    }

    @Test
    fun outputName_and_mime() {
        assertEquals("photo.webp", SmartShrinkPolicy.outputFileName("dir/photo.jpeg", ShrinkFileKind.PHOTO))
        assertEquals("clip.mp4", SmartShrinkPolicy.outputFileName("clip.mov", ShrinkFileKind.VIDEO))
        assertEquals("image/webp", SmartShrinkPolicy.mimeForShrunk(ShrinkFileKind.PHOTO))
        assertEquals("video/mp4", SmartShrinkPolicy.mimeForShrunk(ShrinkFileKind.VIDEO))
        assertNull(SmartShrinkPolicy.mimeForShrunk(ShrinkFileKind.OTHER))
    }

    @Test
    fun formatImportFeedback() {
        val saved = SmartShrinkPolicy.keepSmaller(100, 38)
        assertEquals("Smart Shrink saved 62%", SmartShrinkPolicy.formatImportFeedback(saved, true))
        val kept = SmartShrinkPolicy.keepSmaller(100, 100)
        assertEquals("Kept original", SmartShrinkPolicy.formatImportFeedback(kept, true))
        assertNull(SmartShrinkPolicy.formatImportFeedback(kept, false))
    }

    @Test
    fun savingsPercent() {
        val d = SmartShrinkPolicy.keepSmaller(1_000, 250)
        assertTrue(d.useShrunk)
        assertEquals(75, d.savingsPercent)
    }
}