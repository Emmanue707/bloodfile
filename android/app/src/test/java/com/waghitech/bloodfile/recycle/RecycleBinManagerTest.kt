package com.waghitech.bloodfile.recycle

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class RecycleBinManagerTest {
    @Test
    fun moveListRestoreAndEmpty() {
        val root = File.createTempFile("bf_recycle", null).apply { delete(); mkdirs() }
        val manager = RecycleBinManager(File(root, "bin"))
        val original = File(root, "doc.txt")
        original.writeText("hello")
        val item = manager.moveToBin(original, original.absolutePath)
        assertTrue(item != null)
        assertTrue(!original.exists())
        assertEquals(1, manager.list().size)
        val restored = manager.restore(item!!)
        assertTrue(restored != null && restored.isFile)
        assertEquals("hello", restored!!.readText())
        assertEquals(0, manager.list().size)

        val again = File(root, "x.bin").apply { writeBytes(byteArrayOf(1, 2)) }
        manager.moveToBin(again)
        assertEquals(1, manager.emptyAll())
        assertEquals(0, manager.list().size)
        root.deleteRecursively()
    }
}