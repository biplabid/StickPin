package com.biplab.stickpin.overlay

import android.content.Context

/** Remembers whether the user turned the floating bubble on, so it resumes across app restarts. */
object BubblePreferences {
    private const val PREFS_NAME = "stickpin_bubble_prefs"
    private const val KEY_ENABLED = "bubble_enabled"

    fun isEnabled(context: Context): Boolean =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getBoolean(KEY_ENABLED, false)

    fun setEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_ENABLED, enabled)
            .apply()
    }
}
