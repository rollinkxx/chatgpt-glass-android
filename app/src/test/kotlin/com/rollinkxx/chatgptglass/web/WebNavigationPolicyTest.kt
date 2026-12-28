package com.rollinkxx.chatgptglass.web

import org.junit.Assert.assertEquals
import org.junit.Test

class WebNavigationPolicyTest {
    @Test
    fun acceptsOnlyHttpsChatGptAndOpenAiFirstPartyHostsAsInternal() {
        val accepted = listOf(
            "https://chatgpt.com/",
            "https://www.chatgpt.com/",
            "https://chat.openai.com/",
            "https://auth.openai.com/"
        )

        accepted.forEach { url ->
            assertEquals(url, NavigationDecision.INTERNAL, WebNavigationPolicy.classify(url))
        }
    }

    @Test
    fun sendsOrdinaryHttpsSitesOutsideTheWebView() {
        assertEquals(
            NavigationDecision.EXTERNAL,
            WebNavigationPolicy.classify("https://example.org/path")
        )
    }

    @Test
    fun blocksInvalidSchemesMalformedUrlsAndMissingUrls() {
        val blocked = listOf(
            null,
            "",
            "not a url",
            "http://chatgpt.com/",
            "javascript:alert(1)",
            "file:///etc/passwd",
            "intent://chatgpt.com/#Intent;scheme=https;end",
            "https://chatgpt.com:8443/"
        )

        blocked.forEach { url ->
            assertEquals("Expected BLOCK for $url", NavigationDecision.BLOCK, WebNavigationPolicy.classify(url))
        }
    }

    @Test
    fun blocksSuffixSpoofingAndUserInfoHostConfusion() {
        val blocked = listOf(
            "https://chatgpt.com.evil.example/",
            "https://evilchatgpt.com/",
            "https://openai.com.attacker.test/",
            "https://chatgpt.com@evil.example/"
        )

        blocked.forEach { url ->
            assertEquals("Expected BLOCK for $url", NavigationDecision.BLOCK, WebNavigationPolicy.classify(url))
        }
    }
}
