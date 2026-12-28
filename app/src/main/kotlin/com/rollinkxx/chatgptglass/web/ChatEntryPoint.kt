package com.rollinkxx.chatgptglass.web

/**
 * Official ChatGPT landing URL used for a fresh application launch.
 *
 * Activity recreation restores saved WebView state instead of loading this URL again.
 */
internal object ChatEntryPoint {
    const val NEW_CHAT_URL: String = "https://chatgpt.com/"

    /**
     * Restore a previous route after a WebView renderer crash only when it is
     * still a trusted first-party HTTPS URL. Never replay an external or
     * malformed URL into the replacement WebView.
     */
    fun rendererRecoveryUrl(currentUrl: String?): String {
        return if (WebNavigationPolicy.classify(currentUrl) == NavigationDecision.INTERNAL) {
            currentUrl!!
        } else {
            NEW_CHAT_URL
        }
    }
}
