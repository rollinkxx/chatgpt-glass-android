package com.rollinkxx.chatgptglass.web

import java.net.URI
import java.util.Locale

internal enum class NavigationDecision {
    INTERNAL,
    EXTERNAL,
    BLOCK
}

/**
 * Restricts embedded navigation to HTTPS ChatGPT/OpenAI first-party domains.
 *
 * The parser deliberately rejects credentials and non-standard ports to prevent
 * ambiguous URLs from being treated as trusted first-party content.
 */
internal object WebNavigationPolicy {
    private val approvedDomains = setOf("chatgpt.com", "openai.com")

    fun classify(url: String?): NavigationDecision {
        if (url.isNullOrBlank()) return NavigationDecision.BLOCK

        val uri = try {
            URI(url.trim())
        } catch (_: Exception) {
            return NavigationDecision.BLOCK
        }

        if (!uri.isAbsolute || uri.isOpaque) return NavigationDecision.BLOCK
        if (!"https".equals(uri.scheme, ignoreCase = true)) return NavigationDecision.BLOCK
        if (uri.rawUserInfo != null) return NavigationDecision.BLOCK

        val host = uri.host?.lowercase(Locale.ROOT) ?: return NavigationDecision.BLOCK
        val isApprovedHost = approvedDomains.any { domain ->
            host == domain || host.endsWith(".$domain")
        }

        if (isApprovedHost) {
            return if (uri.port == -1 || uri.port == 443) {
                NavigationDecision.INTERNAL
            } else {
                NavigationDecision.BLOCK
            }
        }

        // A lookalike host containing a first-party domain is rejected rather than trusted.
        if (approvedDomains.any(host::contains)) return NavigationDecision.BLOCK

        return NavigationDecision.EXTERNAL
    }
}
