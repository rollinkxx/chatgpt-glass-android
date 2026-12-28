package com.rollinkxx.chatgptglass.web

import org.junit.Assert.assertEquals
import org.junit.Test

class ChatEntryPointTest {
    @Test
    fun freshLaunchUsesTheChatGptHomeUrl() {
        assertEquals("https://chatgpt.com/", ChatEntryPoint.NEW_CHAT_URL)
    }

    @Test
    fun rendererRecoveryKeepsTheCurrentTrustedChatGptUrl() {
        val currentUrl = "https://chatgpt.com/c/active-conversation"

        assertEquals(currentUrl, ChatEntryPoint.rendererRecoveryUrl(currentUrl))
    }

    @Test
    fun rendererRecoveryFallsBackToNewChatForUntrustedOrInvalidUrls() {
        assertEquals(
            ChatEntryPoint.NEW_CHAT_URL,
            ChatEntryPoint.rendererRecoveryUrl("https://example.com/outside")
        )
        assertEquals(
            ChatEntryPoint.NEW_CHAT_URL,
            ChatEntryPoint.rendererRecoveryUrl("https://chatgpt.com.evil.example/")
        )
        assertEquals(
            ChatEntryPoint.NEW_CHAT_URL,
            ChatEntryPoint.rendererRecoveryUrl(null)
        )
    }
}
