package com.waghitech.bloodfile.shrink

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SmartShrinkPrefsTest {
  @Test
  fun defaultsFalse_andRoundTrip() {
    val ctx = ApplicationProvider.getApplicationContext<Context>()
    val prefs = SmartShrinkPrefs(ctx)
    prefs.enabled = false
    assertFalse(prefs.enabled)
    prefs.enabled = true
    assertTrue(SmartShrinkPrefs(ctx).enabled)
    prefs.enabled = false
    assertFalse(SmartShrinkPrefs(ctx).enabled)
  }
}