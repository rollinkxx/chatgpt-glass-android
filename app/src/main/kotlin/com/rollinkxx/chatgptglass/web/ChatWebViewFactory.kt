package com.rollinkxx.chatgptglass.web

import android.content.Context
import android.os.Build
import android.webkit.WebView
import androidx.webkit.WebSettingsCompat
import androidx.webkit.WebViewFeature

internal interface ChatWebViewCallbacks {
    fun onPageStarted(url: String?)
    fun onPageFinished(url: String?)
    fun onProgressChanged(progress: Int)
    fun onMainFrameNetworkError()
    fun onSslError()
    fun openExternalUrl(url: String)
    fun onRendererGone(view: WebView): Boolean
}

internal object ChatWebViewFactory {
    fun create(context: Context, callbacks: ChatWebViewCallbacks): WebView {
        return WebView(context).apply {
            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                allowFileAccess = false
                allowContentAccess = false
                allowFileAccessFromFileURLs = false
                allowUniversalAccessFromFileURLs = false
                javaScriptCanOpenWindowsAutomatically = false
                setSupportMultipleWindows(false)
                mixedContentMode = android.webkit.WebSettings.MIXED_CONTENT_NEVER_ALLOW
                mediaPlaybackRequiresUserGesture = true

                if (
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
                    WebViewFeature.isFeatureSupported(WebViewFeature.SAFE_BROWSING_ENABLE)
                ) {
                    WebSettingsCompat.setSafeBrowsingEnabled(this, true)
                }
            }
            webViewClient = ChatWebViewClient(callbacks)
            webChromeClient = ChatWebChromeClient(callbacks)
        }
    }
}
