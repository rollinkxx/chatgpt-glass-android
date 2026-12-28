package com.rollinkxx.chatgptglass.settings

import android.content.Context
import android.view.WindowManager
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.action.ViewActions.scrollTo
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.withContentDescription
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.rollinkxx.chatgptglass.MainActivity
import com.rollinkxx.chatgptglass.ui.NativeDestination
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SettingsControlsTest {
    @Test
    fun settingsPersistTogglesAndKeepScreenOnOnlyForChatDestination() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.getSharedPreferences("chatgpt_glass_preferences", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()

        val preferences = AppPreferences(context)
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            lateinit var originalWebView: android.webkit.WebView
            scenario.onActivity { activity ->
                originalWebView = activity.webViewForTesting
                activity.showDestinationForTesting(NativeDestination.SETTINGS)
            }

            onView(withContentDescription("Getaran navigasi"))
                .check(matches(isDisplayed()))
                .perform(click())
            assertFalse(preferences.hapticFeedbackEnabled)

            onView(withContentDescription("Jaga layar tetap aktif"))
                .check(matches(isDisplayed()))
                .perform(click())
            assertTrue(preferences.keepScreenOnEnabled)

            onView(withText("Buka unduhan")).perform(scrollTo()).check(matches(isDisplayed()))
            onView(withText("Bersihkan cache")).perform(scrollTo()).check(matches(isDisplayed()))
            onView(withText("Hapus sesi dan keluar")).perform(scrollTo()).check(matches(isDisplayed()))

            scenario.onActivity { activity ->
                val keepScreenOnFlag = WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
                assertSame(originalWebView, activity.webViewForTesting)
                assertFalse((activity.window.attributes.flags and keepScreenOnFlag) != 0)

                activity.showDestinationForTesting(NativeDestination.CHAT)
                assertTrue((activity.window.attributes.flags and keepScreenOnFlag) != 0)

                activity.showDestinationForTesting(NativeDestination.SETTINGS)
                assertFalse((activity.window.attributes.flags and keepScreenOnFlag) != 0)
            }
        }

        val restoredPreferences = AppPreferences(context)
        assertFalse(restoredPreferences.hapticFeedbackEnabled)
        assertTrue(restoredPreferences.keepScreenOnEnabled)
    }
}
