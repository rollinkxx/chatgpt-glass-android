package com.rollinkxx.chatgptglass.web

import android.webkit.WebChromeClient
import android.webkit.WebView

internal class ChatWebChromeClient(
    private val callbacks: ChatWebViewCallbacks
) : WebChromeClient() {
    override fun onProgressChanged(view: WebView, newProgress: Int) {
        callbacks.onProgressChanged(newProgress.coerceIn(0, 100))
    }
}
