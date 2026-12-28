package com.rollinkxx.chatgptglass.settings

import android.content.Context
import android.content.SharedPreferences

/**
 * Stores only ChatGPT Glass UI preferences.
 *
 * Website cookies, credentials, and conversation data remain owned by WebView
 * and are deliberately outside this preference store.
 */
internal class AppPreferences(context: Context) {
    private val preferences: SharedPreferences = context.getSharedPreferences(
        PREFERENCES_NAME,
        Context.MODE_PRIVATE
    )

    var hapticFeedbackEnabled: Boolean
        get() = preferences.getBoolean(KEY_HAPTIC_FEEDBACK, DEFAULT_HAPTIC_FEEDBACK)
        set(value) {
            preferences.edit().putBoolean(KEY_HAPTIC_FEEDBACK, value).apply()
        }

    var keepScreenOnEnabled: Boolean
        get() = preferences.getBoolean(KEY_KEEP_SCREEN_ON, DEFAULT_KEEP_SCREEN_ON)
        set(value) {
            preferences.edit().putBoolean(KEY_KEEP_SCREEN_ON, value).apply()
        }

    var screenCaptureProtectionEnabled: Boolean
        get() = preferences.getBoolean(KEY_SCREEN_CAPTURE_PROTECTION, DEFAULT_SCREEN_CAPTURE_PROTECTION)
        set(value) {
            preferences.edit().putBoolean(KEY_SCREEN_CAPTURE_PROTECTION, value).apply()
        }

    private companion object {
        const val PREFERENCES_NAME = "chatgpt_glass_preferences"
        const val KEY_HAPTIC_FEEDBACK = "haptic_feedback_enabled"
        const val KEY_KEEP_SCREEN_ON = "keep_screen_on_enabled"
        const val KEY_SCREEN_CAPTURE_PROTECTION = "screen_capture_protection_enabled"
        const val DEFAULT_HAPTIC_FEEDBACK = true
        const val DEFAULT_KEEP_SCREEN_ON = false
        const val DEFAULT_SCREEN_CAPTURE_PROTECTION = false
    }
}
