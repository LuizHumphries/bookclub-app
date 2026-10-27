package com.bookclub.app.feature.account

import com.bookclub.app.app.*
import com.bookclub.app.core.auth.AuthRepository
import com.bookclub.app.core.auth.AuthResult
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.network.ApiResult
import com.bookclub.app.core.product.changelog.*
import com.bookclub.app.core.product.clubs.*
import com.bookclub.app.feature.library.models.*
import com.bookclub.app.core.product.reactions.*
import com.bookclub.app.core.product.safety.*
import com.bookclub.app.feature.clubs.services.contract.*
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
    private var termsPolicyRequestGeneration = 0

    fun backToLanding() {
        mutableState.update {
            it.copy(authRoute = AppRoute.AccountLanding, form = AuthFormState())
        }
    }

    fun selectBirthMonth(value: Int?) = mutableState.update { it.copy(form = it.form.copy(birthMonth = value)) }

    fun selectBirthYear(value: Int?) = mutableState.update { it.copy(form = it.form.copy(birthYear = value)) }

    fun completeBirthStep() = mutableState.update {
        if (it.form.hasBirthSelection) it.copy(form = it.form.copy(birthStepCompleted = true)) else it
    }

    fun updateName(value: String) = authForm.updateField(AccountField.Name) { copy(name = value) }

    fun updateEmail(value: String) = authForm.updateField(AccountField.Email) { copy(email = value) }

    fun updatePassword(value: String) = authForm.updateField(AccountField.Password) { copy(password = value) }

    fun updateConfirmPassword(value: String) =
        authForm.updateField(AccountField.ConfirmPassword) { copy(confirmPassword = value) }

    fun setTermsAcceptance(accepted: Boolean) {
        mutableState.update { current ->
            val policy = current.form.currentTermsPolicy
            val acceptedVersion = if (
                accepted && policy != null && current.form.termsPolicyLocale == current.language
            ) policy.version else null
            current.copy(form = current.form.copy(acceptedTermsVersion = acceptedVersion))
        }
    }

    fun loadCurrentTermsPolicy(language: ProductLanguage, force: Boolean = false) {
        val snapshot = mutableState.value
        if (snapshot.authRoute != AppRoute.CreateAccount || snapshot.language != language) return
        if (!force && snapshot.form.termsPolicyLocale == language && snapshot.form.currentTermsPolicy != null) return

        termsPolicyRequestGeneration += 1
        val requestGeneration = termsPolicyRequestGeneration
        val screenGeneration = authForm.authScreenGeneration
        mutableState.update { current ->
            if (current.authRoute != AppRoute.CreateAccount || current.language != language) return@update current
            current.copy(form = current.form.copy(
                currentTermsPolicy = null,
                termsPolicyLocale = language,
                isLoadingCurrentTermsPolicy = true,
                termsPolicyRequestFailed = false,
                acceptedTermsVersion = null,
            ))
        }

        viewModelScope.launch {
            val policy = repository.currentTermsPolicy(language.tag)
            if (requestGeneration != termsPolicyRequestGeneration) return@launch
            mutableState.update { current ->
                if (!requestOwnsScreen(
                        current,
                        AppRoute.CreateAccount,
                        screenGeneration,
                        authForm.authScreenGeneration,
                    ) || current.language != language
                ) return@update current
                current.copy(form = current.form.copy(
                    currentTermsPolicy = policy,
                    termsPolicyLocale = language,
                    isLoadingCurrentTermsPolicy = false,
                    termsPolicyRequestFailed = policy == null,
                    acceptedTermsVersion = null,
                ))
            }
        }
    }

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
        val termsPolicy = form.currentTermsPolicy
        if (form.termsPolicyRequestFailed) {
            mutableState.update { current -> current.copy(form = current.form.copy(
                isSubmitting = false,
                invalidField = null,
                message = copy.text("termsUnavailable", language),
                messageIsError = true,
            )) }
            return
        }
        if (termsPolicy == null || form.termsPolicyLocale != language ||
            form.acceptedTermsVersion != termsPolicy.version
        ) {
            mutableState.update { current -> current.copy(form = current.form.copy(
                invalidField = null,
                message = copy.text("termsAcceptanceRequired", language),
                messageIsError = true,
            )) }
            return
        }

        val email = form.email.trim().lowercase()
        mutableState.update { current ->
            current.copy(form = current.form.copy(email = email))
        }
        if (!authForm.beginSubmission()) return
        val screenGeneration = authForm.authScreenGeneration
        viewModelScope.launch {
            val result = repository.signUp(
                name = form.name.trim(),
                email = email,
                password = form.password,
                confirmPassword = form.confirmPassword,
                acceptedTermsVersion = termsPolicy.version,
                termsLocale = language.tag,
                birthYear = form.birthYear.takeIf { form.birthStepCompleted },
                birthMonth = form.birthMonth.takeIf { form.birthStepCompleted },
            )
            val current = mutableState.value
            if (!requestOwnsScreen(
                    current,
                    AppRoute.CreateAccount,
                    screenGeneration,
                    authForm.authScreenGeneration,
                )
            ) return@launch

            val failure = (result as? AuthResult.Failure)?.reason as? com.bookclub.app.core.auth.AuthFailure.Api
            val apiFailure = failure?.failure as? com.bookclub.app.core.network.ApiFailure.UnexpectedStatus
            when (apiFailure?.code?.rawValue) {
                "AGE_UNDER_MINIMUM" -> {
                    // Keep nothing from an under-16 attempt: no name, email, password or birth date.
                    authForm.authScreenGeneration++
                    mutableState.update { state -> state.copy(
                        authRoute = AppRoute.UnderAge,
                        form = AuthFormState(underAgeRejected = true),
                    ) }
                }
                "TERMS_VERSION_OUTDATED" -> {
                    mutableState.update { state -> state.copy(form = state.form.copy(
                        isSubmitting = false,
                        currentTermsPolicy = null,
                        termsPolicyRequestFailed = false,
                        acceptedTermsVersion = null,
                        message = copy.text("termsUpdated", state.language),
                        messageIsError = true,
                    )) }
                    loadCurrentTermsPolicy(language, force = true)
                }
                "TERMS_NOT_PUBLISHED" -> mutableState.update { state -> state.copy(form = state.form.copy(
                    isSubmitting = false,
                    currentTermsPolicy = null,
                    isLoadingCurrentTermsPolicy = false,
                    termsPolicyRequestFailed = true,
                    acceptedTermsVersion = null,
                    message = copy.text("termsUnavailable", state.language),
                    messageIsError = true,
                )) }
                else -> applyAuthResult(result)
            }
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
}
