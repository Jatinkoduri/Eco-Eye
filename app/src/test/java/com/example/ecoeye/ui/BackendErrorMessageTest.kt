package com.example.ecoeye.ui

import com.example.ecoeye.R
import org.junit.Assert.assertEquals
import org.junit.Test

class BackendErrorMessageTest {
    @Test fun knownProxyMessagesMapToLocalizedResources() {
        assertEquals(R.string.error_quota, backendErrorMessage(429, "Identification quota exhausted. Try again later."))
        assertEquals(R.string.error_service_auth, backendErrorMessage(502, "Identification service authentication failed."))
        assertEquals(R.string.error_service_unavailable, backendErrorMessage(502, " Identification service is unavailable. Try again. "))
        assertEquals(R.string.error_photo_too_large, backendErrorMessage(413, "Image exceeds the 10 MB limit."))
        assertEquals(R.string.error_service_local_only, backendErrorMessage(403, "This development service only accepts local connections."))
    }

    @Test fun unknownOrMissingMessagesFallBackOnStatusWithoutRawText() {
        assertEquals(R.string.error_timeout, backendErrorMessage(504, null))
        assertEquals(R.string.error_choose_jpeg_png, backendErrorMessage(415, "Something new"))
        assertEquals(R.string.error_identification_failed, backendErrorMessage(500, "Internal error"))
    }
}
