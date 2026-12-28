package com.rollinkxx.chatgptglass

import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.rollinkxx.chatgptglass.ui.NativeDestination
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BackNavigationTest {
    @Test
    fun backFromNativeSecondaryScreenReturnsToChat() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                activity.showDestinationForTesting(NativeDestination.SETTINGS)
                activity.onBackPressedDispatcher.onBackPressed()
                assertEquals(NativeDestination.CHAT, activity.currentDestinationForTesting)
            }
        }
    }

    @Test
    fun backFromAboutReturnsToChat() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                activity.showDestinationForTesting(NativeDestination.ABOUT)
                activity.onBackPressedDispatcher.onBackPressed()
                assertEquals(NativeDestination.CHAT, activity.currentDestinationForTesting)
            }
        }
    }
}
