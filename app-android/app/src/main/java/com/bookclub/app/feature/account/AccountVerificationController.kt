package com.bookclub.app.feature.account

import com.bookclub.app.app.*
import com.bookclub.app.core.auth.AuthRepository
import com.bookclub.app.core.auth.AuthResult
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.network.ApiResult
import com.bookclub.app.core.product.changelog.*
import com.bookclub.app.core.product.clubs.*
import com.bookclub.app.core.product.library.*
import com.bookclub.app.core.product.reactions.*
import com.bookclub.app.core.product.safety.*
import com.bookclub.app.core.product.userbook.*
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Email verification: send, resend with cooldown, retry and confirm. */
internal class AccountVerificationController(
    store: SessionStore,
    private val repository: AuthRepository,
    private val copy: ProductCopy,
    private val authMessages: AuthMessages,
    private val authForm: AuthFormWriter,
) {
    private val mutableState = store.mutableState
    private val viewModelScope = store.scope
    private val updateAccountState = store::updateAccountState

    internal var resendCooldownJob: Job? = null

    fun sendVerificationEmail() {
        updateAccountState { it.copy(isSendingVerification = true, verificationMessage = null) }
        viewModelScope.launch {
            val result = repository.requestEmailVerification()
            updateAccountState {
                it.copy(
                    isSendingVerification = false,
                    verificationMessage = if (result is ApiResult.Success) {
                        copy.text("verifyEmailSent", mutableState.value.language)
                    } else {
                        authMessages.apiMessage((result as ApiResult.Failure).failure, mutableState.value.language)
                    },
                )
            }
        }
    }

    /** Resends the signed-out verification email without exposing an account lookup. */
    fun resendEmailVerification() {
        val snapshot = mutableState.value
        if (snapshot.authRoute !in setOf(
                AppRoute.EmailVerificationInstructions,
                AppRoute.EmailNotVerified,
                AppRoute.VerificationRecovery,
            )
        ) return
        val email = snapshot.form.email.trim().lowercase()
        if (!authForm.validEmail(email) || snapshot.form.isResendingVerification ||
            snapshot.form.resendCooldownSeconds > 0
        ) return

        val generation = authForm.authScreenGeneration
        mutableState.update { current ->
            if (current.authRoute != snapshot.authRoute ||
                current.form.email.trim().lowercase() != email
            ) return@update current
            current.copy(
                form = current.form.copy(
                    isResendingVerification = true,
                    resendMessage = null,
                    resendMessageIsError = false,
                )
            )
        }
        viewModelScope.launch {
            val result = repository.resendEmailVerification(email)
            mutableState.update { current ->
                if (!requestOwnsScreen(current, snapshot.authRoute, generation, authForm.authScreenGeneration) ||
                    current.form.email.trim().lowercase() != email
                ) return@update current
                resendVerificationState(current, result, copy)
            }
            val cooldown = resendVerificationState(snapshot, result, copy).form.resendCooldownSeconds
            if (cooldown > 0 && generation == authForm.authScreenGeneration) startResendCooldown(email, snapshot.authRoute, cooldown)
        }
    }

    private fun startResendCooldown(email: String, route: AppRoute, duration: Int) {
        resendCooldownJob?.cancel()
        resendCooldownJob = viewModelScope.launch {
            for (seconds in duration - 1 downTo 0) {
                delay(1_000)
                mutableState.update { current ->
                    if (current.authRoute != route ||
                        current.form.email.trim().lowercase() != email
                    ) return@update current
                    current.copy(form = current.form.copy(resendCooldownSeconds = seconds))
                }
            }
        }
    }

    /** Replays a verification request only after a transport failure. */
    fun retryEmailVerification() {
        val route = mutableState.value.authRoute as? AppRoute.VerifyEmail ?: return
        if (mutableState.value.form.authLinkResultState != AuthLinkResultState.RetryableConnectivity) return
        confirmEmail(route.token)
    }

    internal fun confirmEmail(token: String) {
        val current = mutableState.value
        if (shouldIgnoreDuplicateVerificationLink(
                currentRoute = current.authRoute,
                token = token,
                state = current.form.authLinkResultState,
            )
        ) return
        mutableState.update { current ->
            current.copy(
                authRoute = AppRoute.VerifyEmail(token),
                // Keep a signup/unverified-login address through the deep-link
                // confirmation so the eventual login form can be prefilled.
                form = AuthFormState(
                    email = current.form.email,
                    isSubmitting = true,
                    authLinkResultState = AuthLinkResultState.Loading,
                ),
            )
        }
        viewModelScope.launch {
            val result = repository.confirmEmail(token)
            val refreshedUser = if (result is ApiResult.Success &&
                mutableState.value.session is SessionState.Authenticated
            ) {
                (repository.refreshUser() as? AuthResult.Authenticated)?.user
            } else null
            mutableState.update { current ->
                if ((current.authRoute as? AppRoute.VerifyEmail)?.token != token) {
                    return@update current
                }
                val completed = if (result is ApiResult.Success) {
                    authLinkSuccessState(
                        current,
                        copy.text("verificationConfirmedBody", current.language),
                    )
                } else {
                    current.copy(
                        form = current.form.copy(
                            isSubmitting = false,
                            message = authMessages.authLinkApiMessage(
                                (result as ApiResult.Failure).failure,
                                current.language,
                            ),
                            messageIsError = true,
                            authLinkResultState = authLinkResultState(
                                (result as ApiResult.Failure).failure
                            ),
                        )
                    )
                }
                completed.copy(
                    session = refreshedUser?.let(SessionState::Authenticated) ?: completed.session,
                )
            }
        }
    }
}
