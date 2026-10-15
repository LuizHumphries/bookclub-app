package com.bookclub.app.app

import com.bookclub.app.core.product.clubs.ClubInvitation
import java.net.URI
import java.net.URLDecoder

sealed interface DeepLinkDestination {
    data class VerifyEmail(val token: String) : DeepLinkDestination
    data class PasswordReset(val token: String) : DeepLinkDestination
    data class ClubInvitation(val token: String) : DeepLinkDestination
}

object InvitationTokenPolicy {
    const val MinimumLength = 32
    const val MaximumLength = 256

    fun isValid(token: String): Boolean =
        token.length in MinimumLength..MaximumLength &&
            token.all { character ->
                character in '0'..'9' || character in 'A'..'Z' ||
                    character in 'a'..'z' || character == '-' || character == '_'
            }

    fun normalizeManualValue(rawValue: String): String? =
        rawValue.trim().takeIf(::isValid)
}

class AppLinkParser(
    allowedHttpsBaseUrl: String,
) {
    private val allowedBase = URI(allowedHttpsBaseUrl).also { base ->
        require(base.scheme.equals("https", ignoreCase = true))
        require(!base.host.isNullOrBlank())
        require(base.userInfo == null && base.rawQuery == null && base.rawFragment == null)
    }

    fun parse(rawUrl: String): DeepLinkDestination? {
        val uri = runCatching { URI(rawUrl) }.getOrNull() ?: return null
        if (uri.userInfo != null || uri.rawFragment != null) return null
        val token = token(uri) ?: return null

        if (uri.scheme.equals("bookclub", ignoreCase = true)) {
            if (uri.port != -1) return null
            return when (uri.host?.lowercase() to uri.rawPath.orEmpty()) {
                "auth" to "/verify-email" -> DeepLinkDestination.VerifyEmail(token)
                "auth" to "/password-reset" -> DeepLinkDestination.PasswordReset(token)
                "invite" to "" -> token.takeIf(InvitationTokenPolicy::isValid)
                    ?.let { DeepLinkDestination.ClubInvitation(it) }
                else -> null
            }
        }

        if (!uri.scheme.equals("https", ignoreCase = true)) return null
        if (!uri.host.equals(allowedBase.host, ignoreCase = true)) return null
        if (uri.port != allowedBase.port) return null

        return when (uri.rawPath) {
            "/verify-email", "/auth/verify-email" -> DeepLinkDestination.VerifyEmail(token)
            "/password-reset", "/auth/password-reset" -> DeepLinkDestination.PasswordReset(token)
            "/invite" -> token.takeIf(InvitationTokenPolicy::isValid)
                ?.let { DeepLinkDestination.ClubInvitation(it) }
            else -> null
        }
    }

    private fun token(uri: URI): String? {
        val parts = uri.rawQuery?.split('&') ?: return null
        if (parts.size != 1) return null
        val pair = parts.single().split('=', limit = 2)
        if (pair.size != 2 || decode(pair[0]) != "token") return null
        val value = decode(pair[1]) ?: return null
        return value.takeIf { it.isNotEmpty() && it.trim().isNotEmpty() }
    }

    private fun decode(value: String): String? = runCatching {
        // URLDecoder treats '+' as form-space, while URL query items preserve literal plus.
        URLDecoder.decode(value.replace("+", "%2B"), Charsets.UTF_8.name())
    }.getOrNull()
}
