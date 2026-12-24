package io.github.saidur1004.kothakey

import org.junit.Assert.assertEquals
import org.junit.Test

class AppMetadataTest {

    @Test
    fun appPackageAndName_matchLockedSpec() {
        assertEquals("io.github.saidur1004.kothakey", BuildConfig.APPLICATION_ID)
    }
}
