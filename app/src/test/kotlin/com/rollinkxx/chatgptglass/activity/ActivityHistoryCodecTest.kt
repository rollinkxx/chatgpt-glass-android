package com.rollinkxx.chatgptglass.activity

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ActivityHistoryCodecTest {
    @Test
    fun roundTripsUnicodeDelimitersPercentSignsAndNewlines() {
        val original = ActivityLogEntry(
            id = 42L,
            timestampMillis = 1_798_440_000_123L,
            category = ActivityCategory.WEB_PAGE_LOADED,
            title = "Halaman selesai | 100%",
            detail = "Pemuatan selesai.\nPerangkat: café 東京"
        )

        assertEquals(original, ActivityHistoryCodec.decode(ActivityHistoryCodec.encode(original)))
    }

    @Test
    fun rejectsMalformedRecordsAndUnknownCategories() {
        assertNull(ActivityHistoryCodec.decode("not-an-event"))
        assertNull(ActivityHistoryCodec.decode("not-a-number|1|WEB_PAGE_LOADED|title|detail"))
        assertNull(ActivityHistoryCodec.decode("1|1|UNKNOWN_EVENT|title|detail"))
    }

    @Test
    fun rejectsRecordsWithMissingFields() {
        assertNull(ActivityHistoryCodec.decode("1|1|WEB_PAGE_LOADED|title"))
    }
}
