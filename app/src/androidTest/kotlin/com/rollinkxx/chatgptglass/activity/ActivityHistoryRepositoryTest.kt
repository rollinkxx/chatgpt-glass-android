package com.rollinkxx.chatgptglass.activity

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ActivityHistoryRepositoryTest {
    private lateinit var context: Context

    @Before
    fun clearHistory() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("chatgpt_glass_activity_history", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
    }

    @Test
    fun persistsEventsAndReturnsNewestFirst() {
        val store = ActivityHistoryRepository(context)
        store.record(ActivityCategory.WEB_PAGE_LOADING, "Memuat halaman", "WebView mulai memuat.")
        store.record(ActivityCategory.WEB_PAGE_LOADED, "Halaman siap", "WebView selesai memuat.")

        val restored = ActivityHistoryRepository(context).recent(10)

        assertEquals(2, restored.size)
        assertEquals("Halaman siap", restored[0].title)
        assertEquals("Memuat halaman", restored[1].title)
    }

    @Test
    fun retainsAtMostOneHundredEvents() {
        val store = ActivityHistoryRepository(context)
        repeat(125) { index ->
            store.record(ActivityCategory.WEB_PAGE_LOADED, "Peristiwa $index", "Pemuatan selesai.")
        }

        val recent = store.recent(200)

        assertEquals(100, recent.size)
        assertEquals("Peristiwa 124", recent.first().title)
        assertEquals("Peristiwa 25", recent.last().title)
    }

    @Test
    fun clearingHistoryRemovesAllEvents() {
        val store = ActivityHistoryRepository(context)
        store.record(ActivityCategory.CACHE_CLEARED, "Cache dibersihkan", "Cache WebView dibersihkan.")
        store.clear()

        assertTrue(store.recent(100).isEmpty())
    }
}
