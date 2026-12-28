package com.rollinkxx.chatgptglass.web

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DownloadRequestPolicyTest {
    @Test
    fun acceptsOnlyHttpsUrlsWithoutCredentialsOrNonStandardPorts() {
        val accepted = listOf(
            "https://chatgpt.com/files/report.pdf",
            "https://files.oaiusercontent.com/download?id=123",
            "https://example.org/archive.zip"
        )

        accepted.forEach { assertTrue("Expected allowed URL: $it", DownloadRequestPolicy.isAllowedUrl(it)) }
    }

    @Test
    fun rejectsUnsafeOrAmbiguousDownloadUrls() {
        val rejected = listOf(
            null,
            "",
            "not a url",
            "http://example.org/file.pdf",
            "javascript:alert(1)",
            "file:///sdcard/private.txt",
            "https://user:pass@example.org/file.pdf",
            "https://example.org:8443/file.pdf",
            "https:///missing-host",
            "https://example.org/" + "a".repeat(9_000)
        )

        rejected.forEach { assertFalse("Expected rejected URL: $it", DownloadRequestPolicy.isAllowedUrl(it)) }
    }

    @Test
    fun sanitizesFilenameAndPreventsPathTraversal() {
        assertEquals("invoice.pdf", DownloadRequestPolicy.sanitizeFileName("../../invoice.pdf"))
        assertEquals("quarterly_report.csv", DownloadRequestPolicy.sanitizeFileName("quarterly report.csv"))
        assertEquals("download", DownloadRequestPolicy.sanitizeFileName("../.."))
        assertFalse(DownloadRequestPolicy.sanitizeFileName("folder\\..\\file.txt").contains('/'))
        assertFalse(DownloadRequestPolicy.sanitizeFileName("folder\\..\\file.txt").contains('\\'))
    }

    @Test
    fun boundsFilenameLength() {
        val longName = "a".repeat(300) + ".pdf"
        assertTrue(DownloadRequestPolicy.sanitizeFileName(longName).length <= 128)
    }

    @Test
    fun rejectsUserAgentHeaderInjectionAndOversizedValues() {
        assertEquals("ChatGPTGlass/1.0", DownloadRequestPolicy.sanitizeUserAgent("ChatGPTGlass/1.0"))
        assertNull(DownloadRequestPolicy.sanitizeUserAgent("Agent/1.0\r\nAuthorization: secret"))
        assertNull(DownloadRequestPolicy.sanitizeUserAgent("a".repeat(513)))
        assertNull(DownloadRequestPolicy.sanitizeUserAgent(null))
    }
}
