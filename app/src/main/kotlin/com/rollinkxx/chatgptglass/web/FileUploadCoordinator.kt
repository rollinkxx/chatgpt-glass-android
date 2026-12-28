package com.rollinkxx.chatgptglass.web

/**
 * Owns one pending WebView file chooser callback and completes it at most once.
 *
 * A newly opened chooser cancels the previous request so ActivityResult callbacks
 * can never deliver a selection to the wrong WebView request.
 */
internal class FileUploadCoordinator<T> {
    private var pendingCallback: ((T?) -> Unit)? = null

    val isPending: Boolean
        get() = pendingCallback != null

    fun begin(callback: (T?) -> Unit) {
        cancel()
        pendingCallback = callback
    }

    fun complete(value: T?): Boolean {
        val callback = pendingCallback ?: return false
        pendingCallback = null
        callback(value)
        return true
    }

    fun cancel(): Boolean = complete(null)
}
