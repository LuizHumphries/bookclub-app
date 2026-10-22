package com.bookclub.app.core.legal

import android.net.Uri
import com.bookclub.app.BuildConfig
import com.bookclub.app.core.copy.ProductLanguage
import java.net.URI

internal fun URI.toAndroidUri(): Uri = Uri.parse(toString())

/** Public operator destinations; only canonical Terms may carry a version hash. */
data class LegalAccessConfiguration(
    val privacyPolicyUri: URI?,
    val termsUri: URI?,
    val supportUri: Uri?,
    private val apiBaseUri: URI? = null,
) {
    constructor(
        privacyPolicyUrl: String?,
        termsUrl: String?,
        supportEmail: String?,
        apiBaseUrl: String? = null,
    ) : this(
        privacyPolicyUri = httpsUri(privacyPolicyUrl),
        termsUri = httpsUri(termsUrl),
        supportUri = supportEmail?.trim()?.takeIf(::isValidEmail)?.let { Uri.parse("mailto:$it") },
        apiBaseUri = httpsApiBaseUri(apiBaseUrl),
    )

    fun privacyPolicyUri(language: ProductLanguage): URI? =
        localize(privacyPolicyUri, Document.PRIVACY, language, apiBaseUri)

    fun termsUri(language: ProductLanguage): URI? =
        localize(termsUri, Document.TERMS, language, apiBaseUri)

    companion object {
        val fromBuildConfig: LegalAccessConfiguration
            get() = LegalAccessConfiguration(
                privacyPolicyUrl = BuildConfig.PRIVACY_POLICY_URL,
                termsUrl = BuildConfig.TERMS_URL,
                supportEmail = BuildConfig.SUPPORT_EMAIL,
                apiBaseUrl = BuildConfig.API_BASE_URL,
            )

        private fun httpsUri(raw: String?): URI? {
            val value = raw?.trim()?.takeIf(String::isNotEmpty) ?: return null
            val parsed = runCatching { URI(value) }.getOrNull() ?: return null
            if (
                !parsed.scheme.equals("https", ignoreCase = true) ||
                parsed.host.isNullOrEmpty()
            ) return null
            if (parsed.userInfo != null || parsed.fragment != null) return null
            if (parsed.rawQuery != null && !permitsVersionQuery(parsed.path, parsed.rawQuery)) return null
            return parsed
        }

        private fun httpsApiBaseUri(raw: String?): URI? {
            val value = raw?.trim()?.takeIf(String::isNotEmpty) ?: return null
            val parsed = runCatching { URI(value) }.getOrNull() ?: return null
            if (
                !parsed.scheme.equals("https", ignoreCase = true) ||
                parsed.host.isNullOrEmpty()
            ) return null
            if (parsed.userInfo != null || parsed.rawQuery != null || parsed.fragment != null) return null
            return parsed
        }

        private fun permitsVersionQuery(path: String?, query: String): Boolean =
            (path == "/terms" || path == "/terms/en") && versionQuery.matches(query)

        private fun localize(
            uri: URI?,
            document: Document,
            language: ProductLanguage,
            apiBaseUri: URI?,
        ): URI? {
            uri ?: return null
            val configured = uri
            val apiBase = apiBaseUri ?: return uri
            if (!sameOrigin(configured, apiBase)) return uri

            val canonicalPath = when (document) {
                Document.PRIVACY -> configured.path == "/privacy" || configured.path == "/privacy/en"
                Document.TERMS -> configured.path == "/terms" || configured.path == "/terms/en"
            }
            if (!canonicalPath) return uri

            val suffix = if (language == ProductLanguage.EnglishUS) "/en" else ""
            val path = when (document) {
                Document.PRIVACY -> "/privacy$suffix"
                Document.TERMS -> "/terms$suffix"
            }
            return runCatching {
                URI(
                    configured.scheme,
                    configured.userInfo,
                    configured.host,
                    configured.port,
                    path,
                    configured.rawQuery,
                    null,
                )
            }.getOrNull() ?: uri
        }

        private fun sameOrigin(left: URI, right: URI): Boolean =
            left.scheme.equals(right.scheme, ignoreCase = true) &&
                left.host.equals(right.host, ignoreCase = true) &&
                effectivePort(left) == effectivePort(right)

        private fun effectivePort(uri: URI): Int? = when (uri.scheme.lowercase()) {
            "https" -> if (uri.port == -1) 443 else uri.port
            "http" -> if (uri.port == -1) 80 else uri.port
            else -> uri.port.takeIf { it != -1 }
        }

        private val versionQuery = Regex("version=[0-9a-f]{64}")

        private enum class Document {
            PRIVACY,
            TERMS,
        }

        private fun isValidEmail(email: String): Boolean {
            if (email.any {
                it.isWhitespace() || it == '%' || it == '/' || it == '\\' ||
                    it == '?' || it == '#' || it == ',' || it == ';' || it == ':'
            }) return false
            val parts = email.split('@')
            return parts.size == 2 && parts[0].isNotEmpty() &&
                parts[1].contains('.') && !parts[1].startsWith('.') && !parts[1].endsWith('.')
        }
    }
}
