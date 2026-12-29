package com.waghitech.bloodfile.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class PinnedFoldersPrefsTest {
    @Test
    fun defaultPinsIncludeVaultAndDownloads() {
        val prefs = PinnedFoldersPrefs(RuntimeEnvironment.getApplication())
        val pins = prefs.allPins()
        assertTrue(pins.any { it is PinnedFoldersPrefs.PinnedItem.Vault })
        assertTrue(pins.any { it is PinnedFoldersPrefs.PinnedItem.Downloads })
    }

    @Test
    fun folderPinRoundTrip() {
        val prefs = PinnedFoldersPrefs(RuntimeEnvironment.getApplication())
        val folder = PinnedFoldersPrefs.PinnedItem.Folder("/storage/emu/0/DCIM", "DCIM")
        prefs.pin(folder)
        assertTrue(prefs.isPinned(folder.storageKey))
        prefs.unpin(folder.storageKey)
        assertEquals(2, prefs.allPins().size)
    }
}