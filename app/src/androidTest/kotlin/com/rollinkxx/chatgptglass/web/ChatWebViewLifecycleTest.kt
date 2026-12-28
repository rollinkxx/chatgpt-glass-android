package com.rollinkxx.chatgptglass.web

import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.rollinkxx.chatgptglass.MainActivity
import com.rollinkxx.chatgptglass.ui.NativeDestination
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ChatWebViewLifecycleTest {
    @Test
    fun activityRecreationRestoresCurrentWebViewUrlAndNativeDestination() {
        val restoredUrl = "about:blank#chatgpt-glass-lifecycle-check"

        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                activity.webViewForTesting.loadUrl(restoredUrl)
                activity.showDestinationForTesting(NativeDestination.SETTINGS)
            }

            scenario.recreate()

            scenario.onActivity { activity ->
                assertEquals(NativeDestination.SETTINGS, activity.currentDestinationForTesting)
                assertEquals(restoredUrl, activity.webViewForTesting.url)
            }
        }
    }
}
