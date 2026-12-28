package com.rollinkxx.chatgptglass.web

/**
 * Official ChatGPT landing URL used for a fresh application launch.
 *
 * Activity recreation restores saved WebView state instead of loading this URL again.
 */
internal object ChatEntryPoint {
    const val NEW_CHAT_URL: String = "https://chatgpt.com/"
}
