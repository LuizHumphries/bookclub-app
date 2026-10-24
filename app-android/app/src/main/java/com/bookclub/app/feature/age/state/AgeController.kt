package com.bookclub.app.feature.age.state

import com.bookclub.app.app.AgeUiState
import com.bookclub.app.app.BookclubUiState
import com.bookclub.app.app.SessionState
import com.bookclub.app.app.SessionStore
import com.bookclub.app.core.auth.AgeResult
import com.bookclub.app.core.auth.AuthRepository
import com.bookclub.app.core.auth.AuthResult
import com.bookclub.app.core.auth.AuthUser
import com.bookclub.app.core.network.ApiFailure
import com.bookclub.app.feature.age.AgeSignalCoordinator
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal interface AgeHost {
    fun installAuthenticatedUser(user: AuthUser)
    fun loadEngagementSettings(force: Boolean)
}

/**
 * State behind the blocking "Confirm your birth date" screen shown while the API reports
 * `ageStatus: required`, the load-retry screen, and the store age signal. The server owns every
 * age decision; this only submits the month and year and renders what comes back.
 */
internal class AgeController(
    private val store: SessionStore,
    private val repository: AuthRepository,
    private val coordinator: AgeSignalCoordinator,
    private val host: AgeHost,
) {
    private val mutableState = store.mutableState

    init {
        store.scope.launch {
            mutableState
                .map { it.age.age to accountId(it) }
                .distinctUntilChanged()
                .collect { (age, accountId) ->
                    // The generation is bound before the provider is asked, so a signal requested for
                    // one account can never be posted with the next account's bearer.
                    val generation = store.sessionGeneration
                    store.scope.launch {
                        coordinator.run(age, accountId) { source, result -> recordSignal(generation, source, result) }
                    }
                }
        }
    }

    private fun accountId(state: BookclubUiState): String? =
        (state.session as? SessionState.Authenticated)?.user?.id

    private fun update(transform: (AgeUiState) -> AgeUiState) {
        mutableState.update { it.copy(age = transform(it.age)) }
    }

    /** Sign-in returns no `age`, so the gate loads it from the session when it is missing. */
    fun loadAge() {
        val current = mutableState.value
        if (current.session !is SessionState.Authenticated) return
        if (current.age.age != null || current.age.isLoading) return
        val generation = store.sessionGeneration
        update { it.copy(isLoading = true, loadFailed = false) }
        store.scope.launch {
            val result = repository.refreshUser()
            if (store.sessionGeneration != generation) return@launch
            val age = (result as? AuthResult.Authenticated)?.age
            if (result is AuthResult.Authenticated && age != null) {
                host.installAuthenticatedUser(result.user)
                update { if (it.age == null) it.copy(age = age, isLoading = false, loadFailed = false) else it.copy(isLoading = false, loadFailed = false) }
            } else {
                update { it.copy(isLoading = false, loadFailed = true) }
            }
        }
    }

    fun selectBirthMonth(month: Int?) = update { it.copy(birthMonth = month) }

    fun selectBirthYear(year: Int?) = update { it.copy(birthYear = year) }

    fun submitBirth() {
        val current = mutableState.value.age
        val month = current.birthMonth
        val year = current.birthYear
        if (!current.canSubmit || month == null || year == null) return
        val generation = store.sessionGeneration
        update { it.copy(isSubmitting = true, errorCode = null) }
        store.scope.launch {
            val result = repository.setBirthMonth(year, month)
            if (store.sessionGeneration != generation) return@launch
            when (result) {
                is AgeResult.Updated -> {
                    update { it.copy(age = result.age, isSubmitting = false) }
                    host.loadEngagementSettings(true)
                }
                is AgeResult.InvalidResponse -> update { it.copy(isSubmitting = false, errorCode = "UNKNOWN") }
                is AgeResult.Failure -> when (val code = (result.failure as? ApiFailure.UnexpectedStatus)?.code?.rawValue) {
                    "AGE_UNDER_MINIMUM" -> update {
                        it.copy(birthMonth = null, birthYear = null, isUnderMinimum = true, isSubmitting = false)
                    }
                    "AGE_ALREADY_SET" -> adoptServerAge(generation)
                    else -> update { it.copy(isSubmitting = false, errorCode = code ?: "UNKNOWN") }
                }
            }
        }
    }

    /** Someone else (another device) set it first: adopt the server's answer. */
    private suspend fun adoptServerAge(generation: Long) {
        val refreshed = repository.refreshUser() as? AuthResult.Authenticated
        if (store.sessionGeneration != generation) return
        refreshed?.let { host.installAuthenticatedUser(it.user) }
        update { it.copy(age = refreshed?.age ?: it.age, isSubmitting = false) }
        host.loadEngagementSettings(true)
    }

    private suspend fun recordSignal(generation: Long, source: String, result: String) {
        if (store.sessionGeneration != generation) return
        val outcome = repository.recordAgeSignal(source, result)
        if (store.sessionGeneration != generation) return
        if (outcome is AgeResult.Updated) update { it.copy(age = outcome.age) }
    }
}
