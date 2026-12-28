package com.rollinkxx.chatgptglass.web

internal enum class WebErrorState(val canRetry: Boolean) {
    LOADING(false),
    READY(false),
    NETWORK_ERROR(true),
    SSL_ERROR(true)
}
