package com.bookclub.app.core.legal

import android.net.Uri
import com.bookclub.app.BuildConfig
import java.net.URI

/** Public operator destinations. Empty or malformed values intentionally fail closed. */
data class LegalAccessConfiguration(
    val privacyPolicyUri: Uri?,
    val termsUri: Uri?,
    val supportUri: Uri?,
) {
    constructor(
        privacyPolicyUrl: String?,
        termsUrl: String?,
        supportEmail: String?,
    ) : this(
        privacyPolicyUri = httpsUri(privacyPolicyUrl),
        termsUri = httpsUri(termsUrl),
        supportUri = supportEmail?.trim()?.takeIf(::isValidEmail)?.let { Uri.parse("mailto:$it") },
    )

    companion object {
        val fromBuildConfig: LegalAccessConfiguration
            get() = LegalAccessConfiguration(
                privacyPolicyUrl = BuildConfig.PRIVACY_POLICY_URL,
                termsUrl = BuildConfig.TERMS_URL,
                supportEmail = BuildConfig.SUPPORT_EMAIL,
            )

        private fun httpsUri(raw: String?): Uri? {
            val value = raw?.trim()?.takeIf(String::isNotEmpty) ?: return null
            val parsed = runCatching { URI(value) }.getOrNull() ?: return null
            if (!parsed.scheme.equals("https", ignoreCase = true) || parsed.host.isNullOrEmpty()) return null
            if (parsed.userInfo != null || parsed.query != null || parsed.fragment != null) return null
            return Uri.parse(value)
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
