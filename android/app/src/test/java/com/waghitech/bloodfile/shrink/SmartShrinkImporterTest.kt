package com.waghitech.bloodfile.shrink

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File
import java.util.concurrent.atomic.AtomicInteger

@RunWith(RobolectricTestRunner::class)
class SmartShrinkImporterTest {
    private val ctx: Context = ApplicationProvider.getApplicationContext()
    private val fakeImport = VaultImportFn { _, _, _, _ -> 42L }

    @Test
    fun shrinkDisabled_skipsShrinkers() {
        val src = File.createTempFile("bf-test-", ".jpg", ctx.cacheDir)
        src.writeBytes(ByteArray(64) { 1 })
        val importer = SmartShrinkImporter(
            photoShrink = PhotoShrinkFn { _, _ -> throw AssertionError("should not shrink") },
            videoShrink = VideoShrinkFn { _, _, _ -> throw AssertionError("should not shrink") },
            importPath = fakeImport,
        )
        try {
            val outcome = importer.importFromPath(ctx, 1, "photo.jpg", src, smartShrinkEnabled = false)
            assertEquals(42L, outcome.entryId)
            assertEquals("photo.jpg", outcome.fileName)
            assertEquals(null, outcome.feedback)
        } finally {
            src.delete()
        }
    }

    @Test
    fun photoShrinkNull_keepsOriginalFeedback() {
        val src = File.createTempFile("bf-test-", ".png", ctx.cacheDir)
        src.writeBytes(ByteArray(32))
        val importer = SmartShrinkImporter(
            photoShrink = PhotoShrinkFn { _, _ -> null },
            videoShrink = VideoShrinkFn { _, _, _ -> null },
            importPath = fakeImport,
        )
        try {
            val outcome = importer.importFromPath(ctx, 1, "x.png", src, smartShrinkEnabled = true)
            assertEquals("Kept original", outcome.feedback)
            assertEquals("x.png", outcome.fileName)
        } finally {
            src.delete()
        }
    }

    @Test
    fun photoShrinkThrows_keepsOriginal() {
        val src = File.createTempFile("bf-test-", ".jpeg", ctx.cacheDir)
        src.writeBytes(ByteArray(48))
        val importer = SmartShrinkImporter(
            photoShrink = PhotoShrinkFn { _, _ -> throw IllegalStateException("codec") },
            videoShrink = VideoShrinkFn { _, _, _ -> null },
            importPath = fakeImport,
        )
        try {
            val outcome = importer.importFromPath(ctx, 1, "x.jpeg", src, smartShrinkEnabled = true)
            assertEquals("Kept original", outcome.feedback)
        } finally {
            src.delete()
        }
    }

    @Test
    fun smallerShrunk_importsWebpWithSavings() {
        val src = File.createTempFile("bf-test-", ".bmp", ctx.cacheDir)
        src.writeBytes(ByteArray(200))
        val shrunk = File.createTempFile("bf-shrunk-", ".webp", ctx.cacheDir)
        shrunk.writeBytes(ByteArray(50))
        var importedName: String? = null
        val importer = SmartShrinkImporter(
            photoShrink = PhotoShrinkFn { _, _ -> shrunk },
            videoShrink = VideoShrinkFn { _, _, _ -> null },
            importPath = VaultImportFn { _, _, name, _ ->
                importedName = name
                7L
            },
        )
        try {
            val outcome = importer.importFromPath(ctx, 1, "pic.bmp", src, smartShrinkEnabled = true)
            assertEquals(7L, outcome.entryId)
            assertEquals("pic.webp", outcome.fileName)
            assertEquals("pic.webp", importedName)
            assertEquals("Smart Shrink saved 75%", outcome.feedback)
            assertEquals(false, shrunk.exists())
        } finally {
            src.delete()
        }
    }

    @Test
    fun largerShrunk_keepsOriginalFile() {
        val src = File.createTempFile("bf-test-", ".jpg", ctx.cacheDir)
        src.writeBytes(ByteArray(10))
        val shrunk = File.createTempFile("bf-shrunk-", ".webp", ctx.cacheDir)
        shrunk.writeBytes(ByteArray(100))
        val importCount = AtomicInteger()
        val importer = SmartShrinkImporter(
            photoShrink = PhotoShrinkFn { _, _ -> shrunk },
            videoShrink = VideoShrinkFn { _, _, _ -> null },
            importPath = VaultImportFn { _, _, name, file ->
                importCount.incrementAndGet()
                assertEquals("photo.jpg", name)
                assertEquals(src, file)
                1L
            },
        )
        try {
            val outcome = importer.importFromPath(ctx, 1, "photo.jpg", src, smartShrinkEnabled = true)
            assertEquals("Kept original", outcome.feedback)
            assertEquals(1, importCount.get())
        } finally {
            src.delete()
            shrunk.delete()
        }
    }
}