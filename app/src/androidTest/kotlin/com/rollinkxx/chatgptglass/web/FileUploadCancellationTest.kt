package com.rollinkxx.chatgptglass.web

import android.net.Uri
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class FileUploadCancellationTest {
    @Test
    fun canceledPickerCompletesWebCallbackWithNullExactlyOnce() {
        val coordinator = FileUploadCoordinator<Array<Uri>>()
        val received = mutableListOf<Array<Uri>?>()
        coordinator.begin { received.add(it) }

        assertTrue(coordinator.cancel())
        assertFalse(coordinator.complete(arrayOf(Uri.parse("content://provider/item"))))
        assertEquals(1, received.size)
        assertEquals(null, received.single())
    }
}
