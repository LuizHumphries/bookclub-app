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
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Sign in, create account, password reset and auth form fields. */
internal class AuthController(
    store: SessionStore,
    private val repository: AuthRepository,
    private val copy: ProductCopy,
    private val authMessages: AuthMessages,
    private val authForm: AuthFormWriter,
    host: AccountHost,
) : AccountHost by host {
    private val mutableState = store.mutableState
    private val viewModelScope = store.scope

    fun backToLanding() {
        mutableState.update {
            it.copy(authRoute = AppRoute.AccountLanding, form = AuthFormState())
        }
    }

    fun updateName(value: String) = authForm.updateField(AccountField.Name) { copy(name = value) }

    fun updateEmail(value: String) = authForm.updateField(AccountField.Email) { copy(email = value) }

    fun updatePassword(value: String) = authForm.updateField(AccountField.Password) { copy(password = value) }

    fun updateConfirmPassword(value: String) =
        authForm.updateField(AccountField.ConfirmPassword) { copy(confirmPassword = value) }

    fun togglePasswordVisibility() {
        mutableState.update { current ->
            current.copy(form = current.form.copy(passwordIsVisible = !current.form.passwordIsVisible))
        }
    }

    fun signIn() {
        val snapshot = mutableState.value
        val form = snapshot.form
        val language = snapshot.language
        if (form.isSubmitting) return
        if (!authForm.validEmail(form.email)) {
            authForm.fail(AccountField.Email, copy.text("enterValidEmail", language))
            return
        }
        if (form.password.isEmpty()) {
            authForm.fail(AccountField.Password, copy.text("enterPassword", language))
            return
        }

        val email = form.email.trim().lowercase()
        mutableState.update { current ->
            current.copy(form = current.form.copy(email = email))
        }
        if (!authForm.beginSubmission()) return
        viewModelScope.launch {
            when (val result = repository.signIn(email, form.password)) {
                is AuthResult.Failure -> {
                    if (isEmailNotVerifiedFailure(result.reason)) {
                        // The repository only installs credentials after a valid 200.
                        // A code-and-status match is the sole dedicated-flow trigger.
                        mutableState.update { current -> emailNotVerifiedState(current, email) }
                    } else {
                        mutableState.update { current -> ordinaryAuthFailureState(current, result.reason, copy) }
                    }
                }
                else -> applyAuthResult(result)
            }
        }
    }

    fun createAccount() {
        val snapshot = mutableState.value
        val form = snapshot.form
        val language = snapshot.language
        if (form.isSubmitting) return
        if (form.name.isBlank()) {
            authForm.fail(AccountField.Name, copy.text("enterName", language))
            return
        }
        if (!authForm.validEmail(form.email)) {
            authForm.fail(AccountField.Email, copy.text("enterValidEmail", language))
            return
        }
        if (form.password.length < 8) {
            authForm.fail(AccountField.Password, copy.text("passwordTooShort", language))
            return
        }
        if (form.password != form.confirmPassword) {
            authForm.fail(AccountField.ConfirmPassword, copy.text("passwordsDoNotMatch", language))
            return
        }

        val email = form.email.trim().lowercase()
        mutableState.update { current ->
            current.copy(form = current.form.copy(email = email))
        }
        submit {
            repository.signUp(
                name = form.name.trim(),
                email = email,
                password = form.password,
                confirmPassword = form.confirmPassword,
            )
        }
    }

    fun requestPasswordReset() {
        val snapshot = mutableState.value
        val language = snapshot.language
        if (snapshot.form.isSubmitting) return
        if (!authForm.validEmail(snapshot.form.email)) {
            authForm.fail(AccountField.Email, copy.text("enterValidEmail", language))
            return
        }
        if (!authForm.beginSubmission()) return
        val generation = authForm.authScreenGeneration
        authForm.passwordResetRequestInFlight = true
        viewModelScope.launch {
            val result = repository.requestPasswordReset(snapshot.form.email.trim().lowercase())
            if (generation == authForm.authScreenGeneration) authForm.passwordResetRequestInFlight = false
            mutableState.update { current ->
                if (!requestOwnsScreen(current, snapshot.authRoute, generation, authForm.authScreenGeneration)) {
                    return@update current
                }
                current.copy(
                    form = current.form.copy(
                        isSubmitting = false,
                        invalidField = null,
                        message = if (result is ApiResult.Success) {
                            copy.text("resetRequested", current.language)
                        } else {
                            authMessages.apiMessage((result as ApiResult.Failure).failure, current.language)
                        },
                        messageIsError = result is ApiResult.Failure,
                    )
                )
            }
        }
    }

    fun resetPassword() {
        val snapshot = mutableState.value
        val route = snapshot.authRoute as? AppRoute.ResetPassword ?: return
        val form = snapshot.form
        if (form.isSubmitting) return
        if (form.password.length < 8) {
            authForm.fail(AccountField.Password, copy.text("passwordTooShort", snapshot.language))
            return
        }
        if (form.password != form.confirmPassword) {
            authForm.fail(AccountField.ConfirmPassword, copy.text("passwordsDoNotMatch", snapshot.language))
            return
        }
        if (!authForm.beginSubmission()) return
        mutableState.update { current ->
            current.copy(form = current.form.copy(authLinkResultState = AuthLinkResultState.Loading))
        }
        viewModelScope.launch {
            val result = repository.resetPassword(route.token, form.password, form.confirmPassword)
            if (result is ApiResult.Success) {
                applyAuthResult(
                    AuthResult.SignedOut,
                    signedOutRoute = route,
                    signedOutForm = AuthFormState(
                        message = copy.text("resetPasswordSuccess", mutableState.value.language),
                        messageIsError = false,
                        authLinkResultState = AuthLinkResultState.Succeeded,
                    ),
                )
            } else {
                mutableState.update { current ->
                    if ((current.authRoute as? AppRoute.ResetPassword)?.token != route.token) {
                        return@update current
                    }
                    current.copy(
                        form = current.form.copy(
                            isSubmitting = false,
                            invalidField = null,
                            message = authMessages.resetPasswordAuthLinkMessage(
                                (result as ApiResult.Failure).failure,
                                current.language,
                            ),
                            messageIsError = true,
                            authLinkResultState = authLinkResultState((result as ApiResult.Failure).failure),
                        )
                    )
                }
            }
        }
    }

    internal fun openPasswordReset(token: String) {
        mutableState.update { current ->
            current.copy(
                authRoute = AppRoute.ResetPassword(token),
                form = AuthFormState(),
            )
        }
    }

    private fun submit(operation: suspend () -> AuthResult) {
        if (!authForm.beginSubmission()) return
        viewModelScope.launch { applyAuthResult(operation()) }
    }
}
