package com.rollinkxx.chatgptglass.web

internal object WebPermissionPolicy {
    const val AUDIO_CAPTURE_RESOURCE = "android.webkit.resource.AUDIO_CAPTURE"

    fun allowsAudioCapture(origin: String?, resources: Collection<String>): Boolean {
        return WebNavigationPolicy.classify(origin) == NavigationDecision.INTERNAL &&
            resources.isNotEmpty() &&
            resources.all { it == AUDIO_CAPTURE_RESOURCE }
    }
}
