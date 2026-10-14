package com.bookclub.app.feature.account

import com.bookclub.app.app.*
import com.bookclub.app.core.auth.AuthFailure
import com.bookclub.app.core.auth.AuthRepository
import com.bookclub.app.core.auth.AuthResult
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.network.ApiFailure
import com.bookclub.app.core.network.ApiResult
import com.bookclub.app.core.product.changelog.*
import com.bookclub.app.core.product.clubs.*
import com.bookclub.app.core.product.library.*
import com.bookclub.app.core.product.reactions.*
import com.bookclub.app.core.product.safety.*
import com.bookclub.app.core.product.userbook.*
import com.bookclub.app.core.settings.ProfileImageException
import com.bookclub.app.core.settings.ProfileImageStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal class AccountController(
    private val store: SessionStore,
    private val repository: AuthRepository,
    private val copy: ProductCopy,
    private val profileImages: ProfileImageStore,
    host: AccountHost,
) : AccountHost by host {
    private val mutableState = store.mutableState
    private val viewModelScope = store.scope
    private val updateAccountState = store::updateAccountState

    fun startNameEdit() {
        val user = (mutableState.value.session as? SessionState.Authenticated)?.user ?: return
        mutableState.update { current ->
            current.copy(
                product = current.product.copy(
                    account = current.product.account.copy(
                        isEditingName = true,
                        draftName = user.name.orEmpty(),
                        profileError = null,
                    ),
                    sheet = ProductSheet.EditName,
                )
            )
        }
    }

    fun updateDraftName(value: String) {
        mutableState.update { current ->
            current.copy(
                product = current.product.copy(
                    account = current.product.account.copy(draftName = value, profileError = null)
                )
            )
        }
    }

    fun saveName() {
        val name = mutableState.value.product.account.draftName.trim()
        if (name.isEmpty()) {
            updateAccountState { it.copy(profileError = copy.text("enterName", mutableState.value.language)) }
            return
        }
        updateAccountState { it.copy(isUpdatingProfile = true, profileError = null) }
        viewModelScope.launch {
            when (val result = repository.updateName(name)) {
                is AuthResult.Authenticated -> {
                    installAuthenticatedUser(result.user)
                    mutableState.update { current ->
                        current.copy(
                            product = current.product.copy(
                                account = current.product.account.copy(
                                    isUpdatingProfile = false,
                                    isEditingName = false,
                                    draftName = "",
                                    profileError = null,
                                ),
                                sheet = null,
                                sheetBackStack = emptyList(),
                                toast = copy.text("savedToast", current.language),
                            )
                        )
                    }
                }
                is AuthResult.Failure -> updateAccountState {
                    it.copy(
                        isUpdatingProfile = false,
                        profileError = authMessage(result.reason, mutableState.value.language),
                    )
                }
                AuthResult.SignedOut -> Unit
                AuthResult.SignupAccepted -> Unit
            }
        }
    }

    fun selectProfileImage(data: ByteArray) {
        updateAccountState { it.copy(isUpdatingProfile = true, profileError = null) }
        viewModelScope.launch {
            val normalized = sessionRunCatching {
                withContext(Dispatchers.Default) { profileImages.portableReference(data) }
            }
            if (normalized.isFailure) {
                val key = if ((normalized.exceptionOrNull() as? ProfileImageException)?.message == "tooLarge") {
                    "photoTooLarge"
                } else {
                    "photoFailed"
                }
                updateAccountState {
                    it.copy(
                        isUpdatingProfile = false,
                        profileError = copy.text(key, mutableState.value.language),
                    )
                }
                return@launch
            }

            when (val result = repository.updateImage(normalized.getOrThrow())) {
                is AuthResult.Authenticated -> {
                    val path = sessionRunCatching {
                        withContext(Dispatchers.IO) { profileImages.storeThumbnail(data) }
                    }.getOrNull()
                    installAuthenticatedUser(result.user)
                    mutableState.update { current ->
                        current.copy(
                            product = current.product.copy(
                                account = current.product.account.copy(
                                    isUpdatingProfile = false,
                                    profileError = if (path == null) copy.text("photoFailed", current.language) else null,
                                    localImagePath = path ?: current.product.account.localImagePath,
                                ),
                                toast = if (path != null) copy.text("savedToast", current.language) else current.product.toast,
                            )
                        )
                    }
                }
                is AuthResult.Failure -> updateAccountState {
                    it.copy(
                        isUpdatingProfile = false,
                        profileError = authMessage(result.reason, mutableState.value.language),
                    )
                }
                AuthResult.SignedOut -> Unit
                AuthResult.SignupAccepted -> Unit
            }
        }
    }

    fun removeProfileImage() {
        updateAccountState { it.copy(isUpdatingProfile = true, profileError = null) }
        viewModelScope.launch {
            when (val result = repository.updateImage(null)) {
                is AuthResult.Authenticated -> {
                    withContext(Dispatchers.IO) { profileImages.clear() }
                    installAuthenticatedUser(result.user)
                    mutableState.update { current ->
                        current.copy(
                            product = current.product.copy(
                                account = current.product.account.copy(
                                    isUpdatingProfile = false,
                                    localImagePath = null,
                                ),
                                toast = copy.text("savedToast", current.language),
                            )
                        )
                    }
                }
                is AuthResult.Failure -> updateAccountState {
                    it.copy(
                        isUpdatingProfile = false,
                        profileError = authMessage(result.reason, mutableState.value.language),
                    )
                }
                AuthResult.SignedOut -> Unit
                AuthResult.SignupAccepted -> Unit
            }
        }
    }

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
                        apiMessage((result as ApiResult.Failure).failure, mutableState.value.language)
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
        if (!validEmail(email) || snapshot.form.isResendingVerification ||
            snapshot.form.resendCooldownSeconds > 0
        ) return

        val generation = authScreenGeneration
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
                if (!requestOwnsScreen(current, snapshot.authRoute, generation, authScreenGeneration) ||
                    current.form.email.trim().lowercase() != email
                ) return@update current
                resendVerificationState(current, result, copy)
            }
            val cooldown = resendVerificationState(snapshot, result, copy).form.resendCooldownSeconds
            if (cooldown > 0 && generation == authScreenGeneration) startResendCooldown(email, snapshot.authRoute, cooldown)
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

    fun startPasswordChange() {
        mutableState.update { current ->
            current.copy(
                product = current.product.copy(
                    account = current.product.account.copy(
                        isChangingPassword = true,
                        resetMessage = null,
                        resetFailed = false,
                    ),
                    sheet = ProductSheet.ChangePassword,
                )
            )
        }
    }

    fun sendAccountPasswordReset() {
        val email = (mutableState.value.session as? SessionState.Authenticated)?.user?.email.orEmpty()
        if (email.isBlank()) return
        updateAccountState { it.copy(isSendingResetLink = true, resetMessage = null) }
        viewModelScope.launch {
            val result = repository.requestPasswordReset(email)
            updateAccountState {
                it.copy(
                    isSendingResetLink = false,
                    resetMessage = if (result is ApiResult.Success) {
                        copy.text("changePasswordSent", mutableState.value.language)
                    } else {
                        apiMessage((result as ApiResult.Failure).failure, mutableState.value.language)
                    },
                    resetFailed = result is ApiResult.Failure,
                )
            }
        }
    }

    fun startDeleteAccount() {
        mutableState.update { current ->
            current.copy(
                product = current.product.copy(
                    account = current.product.account.copy(
                        isConfirmingDelete = true,
                        deletePassword = "",
                        deleteError = null,
                    ),
                    sheet = ProductSheet.DeleteAccount,
                )
            )
        }
    }

    fun updateDeletePassword(value: String) {
        updateAccountState { it.copy(deletePassword = value, deleteError = null) }
    }

    fun toggleDeletePasswordVisibility() {
        updateAccountState { it.copy(deletePasswordVisible = !it.deletePasswordVisible) }
    }

    fun confirmDeleteAccount() {
        val password = mutableState.value.product.account.deletePassword
        if (password.isEmpty()) {
            updateAccountState {
                it.copy(deleteError = copy.text("enterPassword", mutableState.value.language))
            }
            return
        }
        updateAccountState { it.copy(isDeleting = true, deleteError = null) }
        viewModelScope.launch {
            when (val result = repository.deleteAccount(password)) {
                AuthResult.SignedOut -> applyAuthResult(result)
                is AuthResult.Failure -> updateAccountState {
                    val code = (result.reason as? AuthFailure.Api)
                        ?.failure
                        .let { failure -> (failure as? ApiFailure.UnexpectedStatus)?.code?.rawValue }
                    val messageKey = when (code) {
                        "INVALID_PASSWORD", "INVALID_EMAIL_OR_PASSWORD" -> "deleteWrongPassword"
                        "CLUB_OWNERSHIP_TRANSFER_REQUIRED", "OWNERSHIP_TRANSFER_REQUIRED" -> "deleteOwnsClub"
                        else -> null
                    }
                    it.copy(
                        isDeleting = false,
                        deleteError = messageKey?.let { key -> copy.text(key, mutableState.value.language) }
                            ?: authMessage(result.reason, mutableState.value.language),
                    )
                }
                is AuthResult.Authenticated -> Unit
                AuthResult.SignupAccepted -> Unit
            }
        }
    }

    internal var resendCooldownJob: Job? = null

    /** Replays a verification request only after a transport failure. */
    fun retryEmailVerification() {
        val route = mutableState.value.authRoute as? AppRoute.VerifyEmail ?: return
        if (mutableState.value.form.authLinkResultState != AuthLinkResultState.RetryableConnectivity) return
        confirmEmail(route.token)
    }

    fun backToLanding() {
        mutableState.update {
            it.copy(authRoute = AppRoute.AccountLanding, form = AuthFormState())
        }
    }

    fun updateName(value: String) = updateField(AccountField.Name) { copy(name = value) }

    fun updateEmail(value: String) = updateField(AccountField.Email) { copy(email = value) }

    fun updatePassword(value: String) = updateField(AccountField.Password) { copy(password = value) }

    fun updateConfirmPassword(value: String) =
        updateField(AccountField.ConfirmPassword) { copy(confirmPassword = value) }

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
        if (!validEmail(form.email)) {
            fail(AccountField.Email, copy.text("enterValidEmail", language))
            return
        }
        if (form.password.isEmpty()) {
            fail(AccountField.Password, copy.text("enterPassword", language))
            return
        }

        val email = form.email.trim().lowercase()
        mutableState.update { current ->
            current.copy(form = current.form.copy(email = email))
        }
        if (!beginSubmission()) return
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
            fail(AccountField.Name, copy.text("enterName", language))
            return
        }
        if (!validEmail(form.email)) {
            fail(AccountField.Email, copy.text("enterValidEmail", language))
            return
        }
        if (form.password.length < 8) {
            fail(AccountField.Password, copy.text("passwordTooShort", language))
            return
        }
        if (form.password != form.confirmPassword) {
            fail(AccountField.ConfirmPassword, copy.text("passwordsDoNotMatch", language))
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
        if (!validEmail(snapshot.form.email)) {
            fail(AccountField.Email, copy.text("enterValidEmail", language))
            return
        }
        if (!beginSubmission()) return
        val generation = authScreenGeneration
        passwordResetRequestInFlight = true
        viewModelScope.launch {
            val result = repository.requestPasswordReset(snapshot.form.email.trim().lowercase())
            if (generation == authScreenGeneration) passwordResetRequestInFlight = false
            mutableState.update { current ->
                if (!requestOwnsScreen(current, snapshot.authRoute, generation, authScreenGeneration)) {
                    return@update current
                }
                current.copy(
                    form = current.form.copy(
                        isSubmitting = false,
                        invalidField = null,
                        message = if (result is ApiResult.Success) {
                            copy.text("resetRequested", current.language)
                        } else {
                            apiMessage((result as ApiResult.Failure).failure, current.language)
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
            fail(AccountField.Password, copy.text("passwordTooShort", snapshot.language))
            return
        }
        if (form.password != form.confirmPassword) {
            fail(AccountField.ConfirmPassword, copy.text("passwordsDoNotMatch", snapshot.language))
            return
        }
        if (!beginSubmission()) return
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
                            message = resetPasswordAuthLinkMessage(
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
                            message = authLinkApiMessage(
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

    internal fun openPasswordReset(token: String) {
        mutableState.update { current ->
            current.copy(
                authRoute = AppRoute.ResetPassword(token),
                form = AuthFormState(),
            )
        }
    }

    private fun submit(operation: suspend () -> AuthResult) {
        if (!beginSubmission()) return
        viewModelScope.launch { applyAuthResult(operation()) }
    }

    internal fun authMessage(failure: AuthFailure, language: ProductLanguage): String = when (failure) {
        is AuthFailure.Api -> apiMessage(failure.failure, language)
        AuthFailure.InvalidResponse -> copy.text("authRequestFailed", language)
        AuthFailure.MissingSessionToken -> copy.text("sessionTokenMissing", language)
    }

    private fun apiMessage(failure: ApiFailure, language: ProductLanguage): String {
        if (failure is ApiFailure.UnexpectedStatus) {
            return copy.apiErrorMessage(
                code = failure.code?.rawValue,
                language = language,
                fallback = copy.text("authRequestFailed", language),
            )
        }
        return copy.text("authRequestFailed", language)
    }

    private fun verificationApiMessage(failure: ApiFailure, language: ProductLanguage): String {
        return authLinkApiMessage(failure, language)
    }

    private fun authLinkApiMessage(failure: ApiFailure, language: ProductLanguage): String {
        if (failure is ApiFailure.Transport) return copy.text("authLinkConnectivityFailure", language)
        if (failure is ApiFailure.UnexpectedStatus) {
            return when (failure.code?.rawValue) {
                "TOKEN_EXPIRED" -> copy.text("verificationLinkExpired", language)
                "INVALID_TOKEN" -> copy.text("verificationLinkMalformed", language)
                else -> apiMessage(failure, language)
            }
        }
        return apiMessage(failure, language)
    }

    private fun resetPasswordAuthLinkMessage(
        failure: ApiFailure,
        language: ProductLanguage,
    ): String {
        if (failure is ApiFailure.Transport) return copy.text("authLinkConnectivityFailure", language)
        if (failure is ApiFailure.UnexpectedStatus) {
            return when (failure.code?.rawValue) {
                "TOKEN_EXPIRED" -> copy.text("resetPasswordLinkExpired", language)
                "INVALID_TOKEN" -> copy.text("resetPasswordLinkMalformed", language)
                else -> apiMessage(failure, language)
            }
        }
        return apiMessage(failure, language)
    }

    internal fun fail(field: AccountField, message: String) {
        mutableState.update { current ->
            current.copy(
                session = if (current.session is SessionState.Restoring) SessionState.SignedOut else current.session,
                form = current.form.copy(
                    invalidField = field,
                    message = message,
                    messageIsError = true,
                    isSubmitting = false,
                ),
            )
        }
    }

    internal fun setSubmitting(value: Boolean) {
        mutableState.update { current ->
            current.copy(form = current.form.copy(isSubmitting = value, message = null))
        }
    }

    private fun beginSubmission(): Boolean {
        var accepted = false
        mutableState.update { current ->
            if (current.form.isSubmitting) {
                current
            } else {
                accepted = true
                current.copy(form = current.form.copy(isSubmitting = true, message = null))
            }
        }
        return accepted
    }

    private fun updateField(
        field: AccountField,
        transform: AuthFormState.() -> AuthFormState,
    ) {
        mutableState.update { current ->
            val updated = current.form.transform()
            current.copy(
                form = if (current.form.invalidField == field) updated.clearFeedback() else updated
            )
        }
    }

    private fun validEmail(value: String): Boolean {
        val normalized = value.trim()
        return '@' in normalized && '.' in normalized && ' ' !in normalized
    }

    private fun AuthFormState.clearFeedback(): AuthFormState = copy(
        invalidField = null,
        message = null,
        messageIsError = true,
    )

    internal var authScreenGeneration = 0

    internal var passwordResetRequestInFlight = false
}
