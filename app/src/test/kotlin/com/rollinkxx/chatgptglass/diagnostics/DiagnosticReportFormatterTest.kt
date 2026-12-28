package com.rollinkxx.chatgptglass.diagnostics

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DiagnosticReportFormatterTest {
    @Test
    fun reportContainsOnlyTheSuppliedVerifiableSnapshot() {
        val report = DiagnosticReportFormatter.format(
            DiagnosticSnapshot(
                appVersion = "1.1.0 (2001000)",
                androidRelease = "14",
                apiLevel = 34,
                internetStatus = InternetStatus.VALIDATED,
                webViewProvider = "com.google.android.webview 131.0",
                webViewStatus = WebViewStatus.READY,
                microphonePermissionGranted = true,
                capturedAt = "2026-12-28 15:00:00 WIB"
            )
        )

        assertTrue(report.contains("1.1.0 (2001000)"))
        assertTrue(report.contains("Android: 14 (API 34)"))
        assertTrue(report.contains(InternetStatus.VALIDATED.label))
        assertTrue(report.contains("com.google.android.webview 131.0"))
        assertTrue(report.contains(WebViewStatus.READY.label))
        assertTrue(report.contains("Mikrofon: Diizinkan"))
        assertFalse(report.contains("chatgpt.com/c/"))
        assertFalse(report.contains("Cookie:"))
        assertFalse(report.contains("Authorization:"))
    }

    @Test
    fun unvalidatedInternetIsNotReportedAsVerified() {
        val report = DiagnosticReportFormatter.format(
            DiagnosticSnapshot(
                appVersion = "1.1.0 (2001000)",
                androidRelease = "14",
                apiLevel = 34,
                internetStatus = InternetStatus.INTERNET_UNVALIDATED,
                webViewProvider = null,
                webViewStatus = WebViewStatus.UNKNOWN,
                microphonePermissionGranted = false,
                capturedAt = "2026-12-28 15:00:00 WIB"
            )
        )

        assertTrue(report.contains(InternetStatus.INTERNET_UNVALIDATED.label))
        assertTrue(report.contains("Penyedia WebView: Tidak tersedia"))
        assertTrue(report.contains("Mikrofon: Tidak diizinkan"))
        assertFalse(report.contains(InternetStatus.VALIDATED.label))
    }
}
