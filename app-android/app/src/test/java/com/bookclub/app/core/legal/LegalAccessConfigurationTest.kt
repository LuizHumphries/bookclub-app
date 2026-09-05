package com.bookclub.app.core.legal

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LegalAccessConfigurationTest {
    @Test
    fun missingDestinationsFailClosed() {
        val config = LegalAccessConfiguration(null, "not-a-url", "bad email@example.com")

        assertNull(config.privacyPolicyUri)
        assertNull(config.termsUri)
        assertNull(config.supportUri)
    }

    @Test
    fun queryAndDraftValuesFailClosed() {
        val config = LegalAccessConfiguration(
            "https://example.com/privacy",
            "https://example.com/terms?draft=true",
            "bad email@example.com",
        )

        assertNull(config.privacyPolicyUri)
        assertNull(config.termsUri)
        assertNull(config.supportUri)
    }

    @Test
    fun supportEmailRejectsInjectedRecipientsAndHeaders() {
        listOf(
            "support@example.com,other@example.com",
            "support@example.com;other@example.com",
            "support:reply@example.com",
            "support@example.com?subject=hello",
        ).forEach { email ->
            assertNull(LegalAccessConfiguration(null, null, email).supportUri)
        }
    }
}
