package com.rollinkxx.chatgptglass.web

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FileUploadCoordinatorTest {
    @Test
    fun completesPendingSelectionExactlyOnce() {
        val coordinator = FileUploadCoordinator<String>()
        val results = mutableListOf<String?>()
        coordinator.begin(results::add)

        assertTrue(coordinator.complete("content://selected/file"))
        assertFalse(coordinator.complete("content://duplicate/file"))
        assertEquals(listOf("content://selected/file"), results)
    }

    @Test
    fun cancellationCompletesWithNull() {
        val coordinator = FileUploadCoordinator<String>()
        val results = mutableListOf<String?>()
        coordinator.begin(results::add)

        assertTrue(coordinator.cancel())
        assertFalse(coordinator.cancel())
        assertEquals(listOf(null), results)
    }

    @Test
    fun replacingPendingSelectionCancelsPreviousCallback() {
        val coordinator = FileUploadCoordinator<String>()
        val first = mutableListOf<String?>()
        val second = mutableListOf<String?>()
        coordinator.begin(first::add)
        coordinator.begin(second::add)

        assertEquals(listOf<String?>(null), first)
        coordinator.complete("content://second/file")
        assertEquals(listOf("content://second/file"), second)
    }
}
