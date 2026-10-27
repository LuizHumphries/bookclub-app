package com.bookclub.app.core.auth

import com.bookclub.app.core.auth.models.AccountAge
import com.bookclub.app.core.auth.models.AccountAgeEnvelope
import com.bookclub.app.core.auth.models.AgeSignalRequest
import com.bookclub.app.core.auth.models.BirthMonthRequest
import com.bookclub.app.core.network.ApiClient
import com.bookclub.app.core.network.ApiFailure
import com.bookclub.app.core.network.ApiResult
import com.bookclub.app.core.network.OperationId
import com.bookclub.app.core.security.CredentialKey
import com.bookclub.app.core.security.CredentialStore
import com.bookclub.app.core.security.ResilientCredentialStore
import com.bookclub.app.BuildConfig
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.net.URI

@Serializable
data class AuthUser(
    val id: String? = null,
    val name: String? = null,
    val email: String? = null,
    val emailVerified: Boolean? = null,
    val avatarPreset: String? = null,
) {
    val displayName: String get() = name?.takeIf(String::isNotBlank) ?: email ?: "Bookclub reader"
}

@Serializable
private data class AuthUserEnvelope(val user: AuthUser, val age: AccountAge? = null)

@Serializable
private data class SignInRequest(val email: String, val password: String)

@Serializable
private data class SignUpRequest(
    val name: String,
    val email: String,
    val password: String,
    val confirmPassword: String,
    val acceptedTerms: Boolean,
    val acceptedTermsVersion: String,
    val termsSource: String,
    val termsAppVersion: String?,
    val termsBuildNumber: String?,
    val termsLocale: String,
    val birthYear: Int? = null,
    val birthMonth: Int? = null,
)

@Serializable
data class CurrentTermsPolicy(
    val version: String,
    val documentSha256: String,
    val effectiveDate: String,
    val url: String,
)

@Serializable
private data class SignOutRequest(val session: String)

@Serializable
private data class DeleteAccountRequest(val password: String)

@Serializable
private data class PasswordResetRequest(val email: String)

@Serializable
private data class EmailVerificationResendRequest(val email: String)

@Serializable
private data class ConfirmEmailRequest(val token: String)

@Serializable
private data class ResetPasswordRequest(
    val token: String,
    val newPassword: String,
    val confirmPassword: String,
)

sealed interface AuthResult {
    data object SignedOut : AuthResult
    data class Authenticated(val user: AuthUser, val age: AccountAge? = null) : AuthResult
    data object SignupAccepted : AuthResult
    data class Failure(val reason: AuthFailure) : AuthResult
}

sealed interface AgeResult {
    data class Updated(val age: AccountAge) : AgeResult
    data class Failure(val failure: ApiFailure) : AgeResult
    data object InvalidResponse : AgeResult
}

sealed interface AuthFailure {
    data class Api(val failure: ApiFailure) : AuthFailure
    data object InvalidResponse : AuthFailure
    data object MissingSessionToken : AuthFailure
}

class AuthRepository(
    private val client: ApiClient,
    private val credentials: CredentialStore,
) {
    internal val apiClient: ApiClient get() = client
    /** Clears a bearer invalidated by a protected request without making another request. */
    fun invalidateSession(requestToken: String): Boolean {
        if (credentials.read(CredentialKey.SessionToken) != requestToken) return false
        credentials.delete(CredentialKey.SessionToken)
        return true
    }

    val sessionIsMemoryOnly: Boolean
        get() = (credentials as? ResilientCredentialStore)?.sessionIsMemoryOnly == true

    internal fun expireSessionForAuthentication() {
        credentials.delete(CredentialKey.SessionToken)
    }

    suspend fun restoreSession(): AuthResult {
        if (credentials.read(CredentialKey.SessionToken).isNullOrBlank()) return AuthResult.SignedOut
        return when (val result = client.execute(OperationId.GET_SESSION)) {
            is ApiResult.Success -> decodeUser(result.body)
            is ApiResult.Failure -> {
                val status = (result.failure as? ApiFailure.UnexpectedStatus)?.status
                if (status == 401) {
                    credentials.delete(CredentialKey.SessionToken)
                    AuthResult.SignedOut
                } else {
                    AuthResult.Failure(AuthFailure.Api(result.failure))
                }
            }
        }
    }

    suspend fun signIn(email: String, password: String): AuthResult =
        when (
            val result = client.execute(
                operation = OperationId.SIGN_IN,
                jsonBody = client.json.encodeToString(SignInRequest(email, password)),
                authenticated = false,
            )
        ) {
            is ApiResult.Success -> decodeAuthenticatedUser(result.body)
            is ApiResult.Failure -> AuthResult.Failure(AuthFailure.Api(result.failure))
        }

    suspend fun signUp(
        name: String,
        email: String,
        password: String,
        confirmPassword: String,
        acceptedTermsVersion: String,
        termsLocale: String,
        birthYear: Int? = null,
        birthMonth: Int? = null,
    ): AuthResult = when (
        val result = client.execute(
            operation = OperationId.SIGN_UP,
            jsonBody = client.json.encodeToString(
                SignUpRequest(
                    name = name,
                    email = email,
                    password = password,
                    confirmPassword = confirmPassword,
                    acceptedTerms = true,
                    acceptedTermsVersion = acceptedTermsVersion,
                    termsSource = "android",
                    termsAppVersion = BuildConfig.VERSION_NAME
                        .trim()
                        .takeIf { it.isNotEmpty() && it.length <= 64 },
                    termsBuildNumber = BuildConfig.VERSION_CODE
                        .toString()
                        .takeIf { it.length <= 32 },
                    termsLocale = termsLocale,
                    // The pair is sent together or not at all.
                    birthYear = birthYear.takeIf { birthMonth != null },
                    birthMonth = birthMonth.takeIf { birthYear != null },
                )
            ),
            authenticated = false,
        )
    ) {
        is ApiResult.Success -> AuthResult.SignupAccepted
        is ApiResult.Failure -> AuthResult.Failure(AuthFailure.Api(result.failure))
    }

    suspend fun currentTermsPolicy(locale: String): CurrentTermsPolicy? =
        when (
            val result = client.execute(
                operation = OperationId.GET_CURRENT_TERMS_POLICY,
                queryParameters = listOf("locale" to locale),
                authenticated = false,
            )
        ) {
            is ApiResult.Failure -> null
            is ApiResult.Success -> runCatching {
                client.json.decodeFromString<CurrentTermsPolicy>(result.body)
            }.getOrNull()?.takeIf { policy ->
                val documentUrl = runCatching { URI(policy.url) }.getOrNull()
                val expectedPath = if (locale == "pt-BR") "/terms" else "/terms/en"
                policy.version == policy.documentSha256 &&
                    policy.version.matches(Regex("^[a-f0-9]{64}$")) &&
                    policy.effectiveDate.matches(Regex("^\\d{4}-\\d{2}-\\d{2}$")) &&
                    policy.url.isNotBlank() && policy.url.length <= 2048 &&
                    documentUrl != null &&
                    allowsTermsDocumentTransport(documentUrl) &&
                    !documentUrl.host.isNullOrBlank() &&
                    documentUrl.rawUserInfo == null &&
                    documentUrl.rawFragment == null &&
                    documentUrl.rawPath == expectedPath &&
                    documentUrl.rawQuery == "version=${policy.version}"
            }
        }

    private fun allowsTermsDocumentTransport(documentUrl: URI): Boolean {
        if (documentUrl.scheme.equals("https", ignoreCase = true)) return true

        val apiBaseUrl = client.baseUrl
        if (!BuildConfig.DEBUG ||
            !documentUrl.scheme.equals("http", ignoreCase = true) ||
            apiBaseUrl.isHttps
        ) return false

        val localHosts = setOf("localhost", "127.0.0.1", "::1", "10.0.2.2")
        val apiHost = apiBaseUrl.host.lowercase()
        val documentHost = documentUrl.host
            ?.lowercase()
            ?.removePrefix("[")
            ?.removeSuffix("]")
        val documentPort = documentUrl.port.takeIf { it >= 0 } ?: 80

        return apiHost in localHosts &&
            documentHost == apiHost &&
            documentPort == apiBaseUrl.port
    }

    suspend fun signOut(): AuthResult {
        val result = client.execute(
            operation = OperationId.SIGN_OUT,
            jsonBody = client.json.encodeToString(SignOutRequest(session = "this")),
        )
        return when (result) {
            is ApiResult.Success -> {
                credentials.delete(CredentialKey.SessionToken)
                AuthResult.SignedOut
            }
            is ApiResult.Failure -> {
                val status = (result.failure as? ApiFailure.UnexpectedStatus)?.status
                if (status == 401 || status == 404) {
                    credentials.delete(CredentialKey.SessionToken)
                    AuthResult.SignedOut
                } else {
                    AuthResult.Failure(AuthFailure.Api(result.failure))
                }
            }
        }
    }

    suspend fun refreshUser(): AuthResult = when (val result = client.execute(OperationId.GET_SESSION)) {
        is ApiResult.Success -> decodeUser(result.body)
        is ApiResult.Failure -> AuthResult.Failure(AuthFailure.Api(result.failure))
    }

    /** Stores the birth month; the server answers with the new age projection. */
    suspend fun setBirthMonth(year: Int, month: Int): AgeResult = ageRequest(
        OperationId.SET_BIRTH_MONTH,
        client.json.encodeToString(BirthMonthRequest(birthYear = year, birthMonth = month)),
    )

    suspend fun recordAgeSignal(source: String, result: String): AgeResult = ageRequest(
        OperationId.RECORD_AGE_SIGNAL,
        client.json.encodeToString(AgeSignalRequest(source = source, result = result)),
    )

    private suspend fun ageRequest(operation: OperationId, body: String): AgeResult =
        when (val result = client.execute(operation = operation, jsonBody = body)) {
            is ApiResult.Failure -> AgeResult.Failure(result.failure)
            is ApiResult.Success -> runCatching {
                client.json.decodeFromString<AccountAgeEnvelope>(result.body).age
            }.fold(
                onSuccess = { AgeResult.Updated(it) },
                onFailure = { AgeResult.InvalidResponse },
            )
        }

    suspend fun updateName(name: String): AuthResult = updateAccount(
        buildJsonObject { put("name", name) }.toString()
    )

    /** Photo uploads are gone: a preset key picks a built-in avatar, null shows initials. */
    suspend fun updateAvatarPreset(preset: String?): AuthResult = updateAccount(
        buildJsonObject { put("avatarPreset", preset?.let(::JsonPrimitive) ?: JsonNull) }.toString()
    )

    internal suspend fun updateAccount(body: String): AuthResult = when (
        val result = client.execute(
            operation = OperationId.UPDATE_ACCOUNT,
            jsonBody = body,
        )
    ) {
        is ApiResult.Success -> decodeUser(result.body)
        is ApiResult.Failure -> AuthResult.Failure(AuthFailure.Api(result.failure))
    }

    suspend fun requestEmailVerification(): ApiResult = client.execute(
        operation = OperationId.REQUEST_EMAIL_VERIFICATION,
    )

    /** Non-enumerating recovery request. The server always accepts the same 202 shape. */
    suspend fun resendEmailVerification(email: String): ApiResult = client.execute(
        operation = OperationId.RESEND_EMAIL_VERIFICATION,
        jsonBody = client.json.encodeToString(EmailVerificationResendRequest(email)),
        authenticated = false,
    )

    suspend fun deleteAccount(password: String): AuthResult = when (
        val result = client.execute(
            operation = OperationId.DELETE_ACCOUNT,
            jsonBody = client.json.encodeToString(DeleteAccountRequest(password)),
        )
    ) {
        is ApiResult.Success -> {
            credentials.delete(CredentialKey.SessionToken)
            AuthResult.SignedOut
        }
        is ApiResult.Failure -> AuthResult.Failure(AuthFailure.Api(result.failure))
    }

    suspend fun requestPasswordReset(email: String): ApiResult = client.execute(
        operation = OperationId.REQUEST_PASSWORD_RESET,
        jsonBody = client.json.encodeToString(PasswordResetRequest(email)),
        authenticated = false,
    )

    suspend fun confirmEmail(token: String): ApiResult = client.execute(
        operation = OperationId.CONFIRM_EMAIL_VERIFICATION,
        jsonBody = client.json.encodeToString(ConfirmEmailRequest(token)),
        authenticated = false,
    )

    suspend fun resetPassword(
        token: String,
        newPassword: String,
        confirmPassword: String,
    ): ApiResult {
        val result = client.execute(
            operation = OperationId.RESET_PASSWORD,
            jsonBody = client.json.encodeToString(
                ResetPasswordRequest(token, newPassword, confirmPassword)
            ),
            authenticated = false,
        )
        if (result is ApiResult.Success) {
            // The server revokes every session after a password reset; mirror iOS by
            // removing this device's now-invalid bearer before returning to the UI.
            credentials.delete(CredentialKey.SessionToken)
        }
        return result
    }

    private fun decodeAuthenticatedUser(body: String): AuthResult {
        if (credentials.read(CredentialKey.SessionToken).isNullOrBlank()) {
            return AuthResult.Failure(AuthFailure.MissingSessionToken)
        }
        return decodeUser(body)
    }

    private fun decodeUser(body: String): AuthResult = runCatching {
        client.json.decodeFromString<AuthUserEnvelope>(body)
    }.fold(
        onSuccess = { AuthResult.Authenticated(it.user, it.age) },
        onFailure = { AuthResult.Failure(AuthFailure.InvalidResponse) },
    )
}
