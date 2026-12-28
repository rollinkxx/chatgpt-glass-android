package com.rollinkxx.chatgptglass.web

import android.net.http.SslError
import android.webkit.SslErrorHandler
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient

internal class ChatWebViewClient(
    private val callbacks: ChatWebViewCallbacks
) : WebViewClient() {

    override fun shouldOverrideUrlLoading(
        view: WebView,
        request: WebResourceRequest
    ): Boolean {
        val url = request.url.toString()
        return when (WebNavigationPolicy.classify(url)) {
            NavigationDecision.INTERNAL -> false
            NavigationDecision.EXTERNAL -> {
                callbacks.openExternalUrl(url)
                true
            }
            NavigationDecision.BLOCK -> true
        }
    }

    override fun onPageStarted(view: WebView, url: String?, favicon: android.graphics.Bitmap?) {
        callbacks.onPageStarted(url)
    }

    override fun onPageFinished(view: WebView, url: String?) {
        callbacks.onPageFinished(url)
    }

    override fun onReceivedError(
        view: WebView,
        request: WebResourceRequest,
        error: WebResourceError
    ) {
        if (request.isForMainFrame) callbacks.onMainFrameNetworkError()
    }

    override fun onReceivedSslError(
        view: WebView,
        handler: SslErrorHandler,
        error: SslError
    ) {
        // A certificate error is always rejected. Never expose a proceed/override path.
        handler.cancel()
        callbacks.onSslError()
    }

    override fun onRenderProcessGone(
        view: WebView,
        detail: android.webkit.RenderProcessGoneDetail
    ): Boolean {
        return callbacks.onRendererGone(view)
    }
}
