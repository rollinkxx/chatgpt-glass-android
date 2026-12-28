package com.rollinkxx.chatgptglass.settings

import android.webkit.CookieManager
import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.action.ViewActions.scrollTo
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.rollinkxx.chatgptglass.MainActivity
import com.rollinkxx.chatgptglass.ui.NativeDestination
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SessionCleanupConfirmationTest {
    @Test
    fun cancelPreservesCookiesAndConfirmRemovesWebsiteSession() {
        val cookieManager = CookieManager.getInstance()
        val cookieUrl = "https://chatgpt.com/"
        val cookieName = "chatgpt_glass_session_cleanup_test"
        val cookieSet = CountDownLatch(1)

        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            cookieManager.setCookie(cookieUrl, "$cookieName=keep; Path=/; Secure") {
                cookieSet.countDown()
            }
        }
        assertTrue("Test cookie was not stored", cookieSet.await(5, TimeUnit.SECONDS))
        cookieManager.flush()
        assertTrue(cookieManager.getCookie(cookieUrl).orEmpty().contains("$cookieName=keep"))

        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                activity.showDestinationForTesting(NativeDestination.SETTINGS)
            }

            onView(withText("Hapus sesi dan keluar"))
                .perform(scrollTo(), click())
            onView(withText("Hapus sesi ChatGPT?"))
                .check(matches(isDisplayed()))
            onView(withText("Batal")).perform(click())

            assertTrue(
                "Cancel must preserve website cookies",
                cookieManager.getCookie(cookieUrl).orEmpty().contains("$cookieName=keep")
            )

            onView(withText("Hapus sesi dan keluar"))
                .perform(scrollTo(), click())
            onView(withText("Hapus sesi")).perform(click())

            val deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(8)
            var cookieStillPresent: Boolean
            do {
                cookieStillPresent = cookieManager.getCookie(cookieUrl).orEmpty().contains(cookieName)
                if (cookieStillPresent) Thread.sleep(100)
            } while (cookieStillPresent && System.nanoTime() < deadline)

            assertFalse("Confirmed session cleanup must remove website cookies", cookieStillPresent)
        }
    }
}
