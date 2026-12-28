package com.rollinkxx.chatgptglass.web

import android.annotation.SuppressLint
import android.content.Context
import android.net.Uri
import android.os.Build
import android.webkit.PermissionRequest
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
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
    fun onDownloadStart(
        url: String?,
        userAgent: String?,
        contentDisposition: String?,
        mimeType: String?,
        contentLength: Long
    )
    fun onShowFileChooser(
        callback: ValueCallback<Array<Uri>>,
        params: WebChromeClient.FileChooserParams
    ): Boolean
    fun onPermissionRequest(request: PermissionRequest)
    fun onRendererGone(view: WebView): Boolean
}

internal object ChatWebViewFactory {
    // JavaScript is required by ChatGPT's SPA. WebNavigationPolicy restricts all main-frame navigation
    // to HTTPS first-party hosts, and no JavaScript-to-native bridge is exposed.
    @SuppressLint("SetJavaScriptEnabled")
    @Suppress("DEPRECATION")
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
            setDownloadListener { url, userAgent, contentDisposition, mimeType, contentLength ->
                callbacks.onDownloadStart(url, userAgent, contentDisposition, mimeType, contentLength)
            }
        }
    }
}
