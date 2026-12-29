package com.waghitech.bloodfile.shrink

import android.content.Context

class SmartShrinkPrefs(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    var enabled: Boolean
        get() = prefs.getBoolean(KEY_ENABLED, false)
        set(value) {
            prefs.edit().putBoolean(KEY_ENABLED, value).apply()
        }

    companion object {
        private const val PREFS_NAME = "bloodfile_smart_shrink"
        private const val KEY_ENABLED = "enabled"
    }
}