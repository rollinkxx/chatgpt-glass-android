package com.rollinkxx.chatgptglass.web

import org.junit.Assert.assertEquals
import org.junit.Test

class ChatEntryPointTest {
    @Test
    fun freshLaunchUsesTheChatGptHomeUrl() {
        assertEquals("https://chatgpt.com/", ChatEntryPoint.NEW_CHAT_URL)
    }
}
