package com.bookclub.app.core.auth

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue

import com.bookclub.app.core.network.ApiCallException
import com.bookclub.app.core.network.ApiClient
import com.bookclub.app.core.network.ApiFailure
import com.bookclub.app.core.network.ApiResult
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/** A read of the shell's authoritative identity and epoch, never a second session cache. */
data class AuthSessionSnapshot(val user: AuthUser, val generation: Long)

/** Kotlin represents Swift's optional optional avatar explicitly: absent means unchanged, value null means initials. */
data class AvatarPresetUpdate(val value: String?)

/** Typed account access over the existing authenticated transport and shell-owned session. */
class AuthService(
    private val repository: AuthRepository,
    private val session: () -> AuthSessionSnapshot?,
    private val onUserUpdated: (AuthUser) -> Unit,
    private val onSignedOut: () -> Unit,
    var onAccountDeleted: ((String) -> Unit)? = null,
) {
    // Compose needs an invalidation signal for a value read through an injected getter.
    // Identity and epoch are always read from the authoritative session, never cached here.
    private var observationRevision by mutableIntStateOf(0)
    internal fun sessionDidChange() { observationRevision++ }
    private fun observedSession(): AuthSessionSnapshot? {
        observationRevision
        return session()
    }
    val currentUser: AuthUser? get() = observedSession()?.user
    val sessionGeneration: Long? get() = observedSession()?.generation
    val isAuthenticated: Boolean get() = currentUser != null
    val apiClient: ApiClient get() = repository.apiClient
    val sessionIsMemoryOnly: Boolean get() {
        observationRevision
        return session() != null && repository.sessionIsMemoryOnly
    }

    fun expireSessionForAuthentication() {
        repository.expireSessionForAuthentication()
        onSignedOut()
    }

    suspend fun signOut(expectedGeneration: Long? = sessionGeneration) {
        val captured = requireSession(expectedGeneration)
        when (val result = repository.signOut()) {
            AuthResult.SignedOut -> {
                requireCurrent(captured)
                onSignedOut()
            }
            is AuthResult.Failure -> throw failure(result.reason)
            else -> throw invalidResponse()
        }
    }

    suspend fun updateAccount(name: String? = null, avatarPreset: AvatarPresetUpdate? = null): AuthUser {
        val captured = requireSession()
        val result = repository.updateAccount(buildJsonObject {
            name?.let { put("name", it) }
            avatarPreset?.let { put("avatarPreset", it.value?.let(::JsonPrimitive) ?: JsonNull) }
        }.toString())
        val user = authenticated(result)
        requireCurrent(captured)
        onUserUpdated(user)
        return user
    }

    suspend fun requestEmailVerification() = repository.requestEmailVerification().requireSuccess()
    suspend fun requestPasswordReset(email: String) = repository.requestPasswordReset(email).requireSuccess()
    suspend fun confirmEmailVerification(token: String) = repository.confirmEmail(token).requireSuccess()

    suspend fun refreshCurrentUser() {
        val captured = requireSession()
        val user = authenticated(repository.refreshUser())
        requireCurrent(captured)
        onUserUpdated(user)
    }

    suspend fun deleteAccount(password: String) {
        val captured = requireSession()
        when (val result = repository.deleteAccount(password)) {
            AuthResult.SignedOut -> {
                requireCurrent(captured)
                captured.user.id?.let { onAccountDeleted?.invoke(it) }
                onSignedOut()
            }
            is AuthResult.Failure -> throw failure(result.reason)
            else -> throw invalidResponse()
        }
    }

    private fun requireSession(generation: Long? = sessionGeneration): AuthSessionSnapshot {
        val value = session() ?: throw CancellationException("Account session ended")
        if (value.generation != generation) throw CancellationException("Account session replaced")
        return value
    }

    private fun requireCurrent(captured: AuthSessionSnapshot) {
        val current = session()
        if (current == null || current.generation != captured.generation || current.user.id != captured.user.id)
            throw CancellationException("Account response belongs to an ended session")
    }

    private fun authenticated(result: AuthResult): AuthUser = when (result) {
        is AuthResult.Authenticated -> result.user
        is AuthResult.Failure -> throw failure(result.reason)
        else -> throw invalidResponse()
    }

    private fun failure(value: AuthFailure): Exception = when (value) {
        is AuthFailure.Api -> ApiCallException(value.failure)
        else -> invalidResponse()
    }

    private fun invalidResponse() = ApiCallException(ApiFailure.UnexpectedBody("account", 0))
    private fun ApiResult.requireSuccess() {
        if (this is ApiResult.Failure) throw ApiCallException(failure)
    }
}
