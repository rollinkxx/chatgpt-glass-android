package com.rollinkxx.chatgptglass.web

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WebPermissionPolicyTest {
    @Test
    fun allowsOnlyAudioCaptureFromTrustedHttpsOrigins() {
        assertTrue(
            WebPermissionPolicy.allowsAudioCapture(
                "https://chatgpt.com/",
                listOf(WebPermissionPolicy.AUDIO_CAPTURE_RESOURCE)
            )
        )
        assertTrue(
            WebPermissionPolicy.allowsAudioCapture(
                "https://auth.openai.com/",
                listOf(WebPermissionPolicy.AUDIO_CAPTURE_RESOURCE)
            )
        )
    }

    @Test
    fun rejectsUntrustedOriginsAndAnyAdditionalWebResource() {
        assertFalse(
            WebPermissionPolicy.allowsAudioCapture(
                "https://example.org/",
                listOf(WebPermissionPolicy.AUDIO_CAPTURE_RESOURCE)
            )
        )
        assertFalse(
            WebPermissionPolicy.allowsAudioCapture(
                "http://chatgpt.com/",
                listOf(WebPermissionPolicy.AUDIO_CAPTURE_RESOURCE)
            )
        )
        assertFalse(
            WebPermissionPolicy.allowsAudioCapture(
                "https://chatgpt.com/",
                listOf(WebPermissionPolicy.AUDIO_CAPTURE_RESOURCE, "android.webkit.resource.VIDEO_CAPTURE")
            )
        )
        assertFalse(WebPermissionPolicy.allowsAudioCapture(null, emptyList()))
    }
}
