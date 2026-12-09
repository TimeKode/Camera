package com.time.kamera

import org.junit.Assert.assertEquals
import org.junit.Test

class SanityUnitTest {
    @Test
    fun appNamespaceMatchesExpectedPackage() {
        assertEquals("com.time.kamera", BuildConfig.APPLICATION_ID)
    }
}
