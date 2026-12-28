package com.rollinkxx.chatgptglass.web

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WebErrorStateTest {
    @Test
    fun onlyRecoverableNetworkAndSslErrorsExposeRetry() {
        assertFalse(WebErrorState.LOADING.canRetry)
        assertFalse(WebErrorState.READY.canRetry)
        assertTrue(WebErrorState.NETWORK_ERROR.canRetry)
        assertTrue(WebErrorState.SSL_ERROR.canRetry)
    }
}
