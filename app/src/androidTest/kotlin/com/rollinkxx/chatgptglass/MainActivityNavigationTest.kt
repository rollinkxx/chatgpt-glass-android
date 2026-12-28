package com.rollinkxx.chatgptglass

import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.rollinkxx.chatgptglass.ui.NativeDestination
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertSame
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MainActivityNavigationTest {
    @Test
    fun startsOnChatAndRetainsTheSameWebViewAcrossNativeDestinations() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                assertEquals(NativeDestination.CHAT, activity.currentDestinationForTesting)
                val originalWebView = activity.webViewForTesting
                assertNotNull(originalWebView)

                activity.showDestinationForTesting(NativeDestination.SETTINGS)
                assertEquals(NativeDestination.SETTINGS, activity.currentDestinationForTesting)
                assertSame(originalWebView, activity.webViewForTesting)

                activity.showDestinationForTesting(NativeDestination.ABOUT)
                assertEquals(NativeDestination.ABOUT, activity.currentDestinationForTesting)
                assertSame(originalWebView, activity.webViewForTesting)

                activity.showDestinationForTesting(NativeDestination.CHAT)
                assertEquals(NativeDestination.CHAT, activity.currentDestinationForTesting)
                assertSame(originalWebView, activity.webViewForTesting)
            }
        }
    }

    @Test
    fun screenCaptureProtectionIsOptInAndCanBeDisabled() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                val secureFlag = android.view.WindowManager.LayoutParams.FLAG_SECURE
                // Reset persisted state so this assertion is independent of other tests.
                activity.setScreenCaptureProtectionForTesting(false)
                assertEquals(0, activity.window.attributes.flags and secureFlag)

                activity.setScreenCaptureProtectionForTesting(true)
                assertEquals(secureFlag, activity.window.attributes.flags and secureFlag)

                activity.setScreenCaptureProtectionForTesting(false)
                assertEquals(0, activity.window.attributes.flags and secureFlag)
            }
        }
    }
}
