package com.bookclub.app.core.legal

import com.bookclub.app.core.copy.ProductLanguage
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
    fun canonicalApiDocumentsFollowTheSelectedLanguageAndKeepTermsVersion() {
        val historicalVersion = "705e194f066bb38f2dfadf89d33183d4d1b1fde81dbc2492a32de9c1b5efdc90"
        val config = LegalAccessConfiguration(
            privacyPolicyUrl = "https://api.bookclub.example/privacy",
            termsUrl = "https://api.bookclub.example/terms?version=$historicalVersion",
            supportEmail = null,
            apiBaseUrl = "https://api.bookclub.example/v1",
        )

        assertEquals("https://api.bookclub.example/privacy", config.privacyPolicyUri(ProductLanguage.PortugueseBR).toString())
        assertEquals("https://api.bookclub.example/privacy/en", config.privacyPolicyUri(ProductLanguage.EnglishUS).toString())
        assertEquals("https://api.bookclub.example/terms?version=$historicalVersion", config.termsUri(ProductLanguage.PortugueseBR).toString())
        assertEquals("https://api.bookclub.example/terms/en?version=$historicalVersion", config.termsUri(ProductLanguage.EnglishUS).toString())

        val englishDefaults = LegalAccessConfiguration(
            privacyPolicyUrl = "https://api.bookclub.example/privacy/en",
            termsUrl = "https://api.bookclub.example/terms/en?version=$historicalVersion",
            supportEmail = null,
            apiBaseUrl = "https://api.bookclub.example",
        )
        assertEquals("https://api.bookclub.example/privacy", englishDefaults.privacyPolicyUri(ProductLanguage.PortugueseBR).toString())
        assertEquals("https://api.bookclub.example/terms?version=$historicalVersion", englishDefaults.termsUri(ProductLanguage.PortugueseBR).toString())
    }

    @Test
    fun customDestinationsRemainUnchangedAndMissingDestinationsStayUnavailable() {
        val custom = LegalAccessConfiguration(
            privacyPolicyUrl = "https://legal.bookclub.example/privacy",
            termsUrl = "https://api.bookclub.example/legal/terms",
            supportEmail = null,
            apiBaseUrl = "https://api.bookclub.example",
        )
        assertEquals("https://legal.bookclub.example/privacy", custom.privacyPolicyUri(ProductLanguage.EnglishUS).toString())
        assertEquals("https://api.bookclub.example/legal/terms", custom.termsUri(ProductLanguage.EnglishUS).toString())

        val differentPort = LegalAccessConfiguration(
            privacyPolicyUrl = "https://api.bookclub.example/privacy",
            termsUrl = null,
            supportEmail = null,
            apiBaseUrl = "https://api.bookclub.example:8443",
        )
        assertEquals("https://api.bookclub.example/privacy", differentPort.privacyPolicyUri(ProductLanguage.EnglishUS).toString())

        val missing = LegalAccessConfiguration(
            privacyPolicyUrl = null,
            termsUrl = null,
            supportEmail = null,
            apiBaseUrl = "https://api.bookclub.example",
        )
        assertNull(missing.privacyPolicyUri(ProductLanguage.EnglishUS))
        assertNull(missing.termsUri(ProductLanguage.PortugueseBR))
    }

    @Test
    fun queryAndDraftValuesFailClosed() {
        val config = LegalAccessConfiguration(
            "https://example.com/privacy",
            "https://example.com/terms?draft=true",
            "bad email@example.com",
        )

        assertEquals("https://example.com/privacy", config.privacyPolicyUri.toString())
        assertEquals("https://example.com/privacy", config.privacyPolicyUri(ProductLanguage.EnglishUS).toString())
        assertNull(config.termsUri)
        assertNull(config.supportUri)

        val invalidVersion = LegalAccessConfiguration(
            "https://example.com/privacy",
            "https://example.com/terms?version=not-a-sha256",
            null,
        )
        assertNull(invalidVersion.termsUri)

        val encodedVersionDelimiter = LegalAccessConfiguration(
            "https://example.com/privacy",
            "https://example.com/terms?version%3D${"a".repeat(64)}",
            null,
        )
        assertNull(encodedVersionDelimiter.termsUri)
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
