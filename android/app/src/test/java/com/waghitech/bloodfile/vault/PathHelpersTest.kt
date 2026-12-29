package com.waghitech.bloodfile.vault

import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File

class PathHelpersTest {
    @Test
    fun vaultRelativePaths() {
        val root = File("/data/user/0/app/files/vault")
        val child = File(root, "nested/file.txt")
        assertEquals("nested/file.txt", root.toURI().relativize(child.toURI()).path)
    }
}