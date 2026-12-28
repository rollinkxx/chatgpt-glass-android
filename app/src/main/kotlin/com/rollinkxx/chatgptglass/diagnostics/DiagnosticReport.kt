package com.rollinkxx.chatgptglass.diagnostics

internal enum class InternetStatus(val label: String) {
    VALIDATED("Tervalidasi oleh Android"),
    INTERNET_UNVALIDATED("Jaringan internet belum tervalidasi"),
    NO_ACTIVE_NETWORK("Tidak ada jaringan aktif"),
    NO_INTERNET("Jaringan aktif tanpa kapabilitas internet"),
    UNKNOWN("Status jaringan tidak tersedia")
}

internal enum class WebViewStatus(val label: String) {
    LOADING("Halaman sedang dimuat"),
    READY("Halaman selesai dimuat"),
    NETWORK_ERROR("Kesalahan jaringan pada halaman"),
    SSL_ERROR("Kesalahan sertifikat TLS"),
    UNKNOWN("Status halaman tidak tersedia")
}

internal data class DiagnosticSnapshot(
    val appVersion: String,
    val androidRelease: String,
    val apiLevel: Int,
    val internetStatus: InternetStatus,
    val webViewProvider: String?,
    val webViewStatus: WebViewStatus,
    val microphonePermissionGranted: Boolean,
    val capturedAt: String
)

internal object DiagnosticReportFormatter {
    fun format(snapshot: DiagnosticSnapshot): String = listOf(
        "Laporan diagnostik ChatGPT Glass",
        "Waktu pengambilan: ${snapshot.capturedAt}",
        "Aplikasi: ${snapshot.appVersion}",
        "Android: ${snapshot.androidRelease} (API ${snapshot.apiLevel})",
        "Internet Android: ${snapshot.internetStatus.label}",
        "Penyedia WebView: ${snapshot.webViewProvider?.take(160) ?: "Tidak tersedia"}",
        "Status halaman WebView: ${snapshot.webViewStatus.label}",
        "Mikrofon: ${if (snapshot.microphonePermissionGranted) "Diizinkan" else "Tidak diizinkan"}",
        "Catatan: status internet tervalidasi tidak menjamin chatgpt.com dapat dijangkau.",
        "Privasi: laporan ini tidak memuat isi percakapan, URL halaman, cookie, token, atau header permintaan."
    ).joinToString("\n")
}
