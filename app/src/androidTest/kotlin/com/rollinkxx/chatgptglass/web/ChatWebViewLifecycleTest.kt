package com.rollinkxx.chatgptglass.web

import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.rollinkxx.chatgptglass.MainActivity
import com.rollinkxx.chatgptglass.ui.NativeDestination
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ChatWebViewLifecycleTest {
    @Test
    fun activityRecreationRestoresCommittedWebViewUrlAndNativeDestination() {
        val restoredUrl = "https://chatgpt.com/__chatgptglass_lifecycle_test__"
        val pageLoaded = CountDownLatch(1)

        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                activity.webViewForTesting.webViewClient = object : WebViewClient() {
                    override fun onPageFinished(view: WebView, url: String?) {
                        if (url == restoredUrl) pageLoaded.countDown()
                    }
                }
                activity.webViewForTesting.loadDataWithBaseURL(
                    restoredUrl,
                    "<!doctype html><html><head><title>Lifecycle fixture</title></head><body>Ready</body></html>",
                    "text/html",
                    "UTF-8",
                    null
                )
                activity.showDestinationForTesting(NativeDestination.SETTINGS)
            }

            assertTrue("The test page must finish before Activity state is saved", pageLoaded.await(5, TimeUnit.SECONDS))

            scenario.recreate()

            scenario.onActivity { activity ->
                assertEquals(NativeDestination.SETTINGS, activity.currentDestinationForTesting)
                assertEquals(restoredUrl, activity.webViewForTesting.url)
            }
        }
    }
}
