package com.rollinkxx.chatgptglass.settings

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AppPreferencesTest {
    private lateinit var context: Context

    @Before
    fun clearPreferences() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("chatgpt_glass_preferences", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
    }

    @Test
    fun defaultsToHapticsEnabledAndKeepScreenOnDisabled() {
        val preferences = AppPreferences(context)

        assertTrue(preferences.hapticFeedbackEnabled)
        assertFalse(preferences.keepScreenOnEnabled)
        assertFalse(preferences.screenCaptureProtectionEnabled)
    }

    @Test
    fun persistsUserSelectionsAcrossInstances() {
        val preferences = AppPreferences(context)
        preferences.hapticFeedbackEnabled = false
        preferences.keepScreenOnEnabled = true
        preferences.screenCaptureProtectionEnabled = true

        val restored = AppPreferences(context)
        assertFalse(restored.hapticFeedbackEnabled)
        assertTrue(restored.keepScreenOnEnabled)
        assertTrue(restored.screenCaptureProtectionEnabled)
    }
}
