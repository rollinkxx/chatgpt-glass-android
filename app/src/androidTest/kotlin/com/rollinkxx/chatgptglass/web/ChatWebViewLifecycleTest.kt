package com.rollinkxx.chatgptglass.web

import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.rollinkxx.chatgptglass.MainActivity
import com.rollinkxx.chatgptglass.ui.NativeDestination
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ChatWebViewLifecycleTest {
    @Test
    fun activityRecreationRestoresCommittedWebViewUrlAndNativeDestination() {
        val testPageUrl = "https://example.com/"
        val pageLoaded = CountDownLatch(1)
        val committedUrl = AtomicReference<String?>()

        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                // Use a real HTTPS document: WebView.saveState stores navigation history,
                // not the rendered display data from loadDataWithBaseURL().
                activity.webViewForTesting.webViewClient = object : WebViewClient() {
                    override fun onPageFinished(view: WebView, url: String?) {
                        if (url?.startsWith(testPageUrl) == true) {
                            committedUrl.set(view.url)
                            pageLoaded.countDown()
                        }
                    }
                }
                activity.webViewForTesting.loadUrl(testPageUrl)
            }

            assertTrue(
                "The HTTPS test page must finish before Activity state is saved",
                pageLoaded.await(20, TimeUnit.SECONDS)
            )
            val expectedUrl = committedUrl.get()
            assertNotNull("The test page must expose a committed WebView URL", expectedUrl)

            scenario.onActivity { activity ->
                activity.showDestinationForTesting(NativeDestination.SETTINGS)
            }
            scenario.recreate()

            scenario.onActivity { activity ->
                assertEquals(NativeDestination.SETTINGS, activity.currentDestinationForTesting)
                assertEquals(expectedUrl, activity.webViewForTesting.url)
            }
        }
    }
}
