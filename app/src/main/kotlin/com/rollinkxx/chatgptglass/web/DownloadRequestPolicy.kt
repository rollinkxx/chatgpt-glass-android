package com.rollinkxx.chatgptglass.web

import java.net.URI
import java.util.Locale

/**
 * Validates untrusted WebView download metadata before it reaches DownloadManager.
 *
 * Authentication cookies and Authorization headers are intentionally never
 * accepted by this policy or forwarded by the download implementation.
 */
internal object DownloadRequestPolicy {
    private const val MAX_URL_LENGTH = 8_192
    private const val MAX_FILE_NAME_LENGTH = 128
    private const val MAX_USER_AGENT_LENGTH = 512
    private val safeFileNameCharacter = Regex("[^A-Za-z0-9._()\\-]")

    fun isAllowedUrl(url: String?): Boolean {
        if (url.isNullOrBlank() || url.length > MAX_URL_LENGTH) return false

        val uri = try {
            URI(url.trim())
        } catch (_: Exception) {
            return false
        }

        if (!uri.isAbsolute || uri.isOpaque) return false
        if (!"https".equals(uri.scheme, ignoreCase = true)) return false
        if (uri.rawUserInfo != null) return false

        val host = uri.host?.lowercase(Locale.ROOT) ?: return false
        if (host.isBlank() || host.endsWith(".")) return false

        return uri.port == -1 || uri.port == 443
    }

    fun sanitizeFileName(candidate: String?, fallback: String = "download"): String {
        val basename = candidate
            ?.replace('\\', '/')
            ?.substringAfterLast('/')
            ?.trim()
            .orEmpty()

        val cleaned = basename
            .replace(safeFileNameCharacter, "_")
            .trim('.', '_', ' ')
            .take(MAX_FILE_NAME_LENGTH)

        if (cleaned.isNotBlank() && cleaned != "." && cleaned != "..") return cleaned

        val safeFallback = fallback
            .replace('\\', '/')
            .substringAfterLast('/')
            .replace(safeFileNameCharacter, "_")
            .trim('.', '_', ' ')
            .take(MAX_FILE_NAME_LENGTH)

        return safeFallback.ifBlank { "download" }
    }

    fun sanitizeUserAgent(value: String?): String? {
        if (value.isNullOrBlank() || value.length > MAX_USER_AGENT_LENGTH) return null
        if (value.any { it.code < 0x20 || it.code == 0x7f }) return null
        return value
    }
}
