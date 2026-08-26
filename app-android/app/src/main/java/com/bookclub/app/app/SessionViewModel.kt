package com.bookclub.app.app

import android.content.Intent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.bookclub.app.core.auth.AuthFailure
import com.bookclub.app.core.auth.AuthRepository
import com.bookclub.app.core.auth.AuthResult
import com.bookclub.app.core.auth.AuthUser
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.network.ApiFailure
import com.bookclub.app.core.network.ApiResult
import com.bookclub.app.core.push.PushDestination
import com.bookclub.app.core.push.PushPayload
import com.bookclub.app.core.settings.AppPreferences
import com.bookclub.app.core.settings.BookclubAppearance
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AccountField {
    Name,
    Email,
    Password,
    ConfirmPassword,
}

data class AuthFormState(
    val name: String = "",
    val email: String = "",
    val password: String = "",
    val confirmPassword: String = "",
    val passwordIsVisible: Boolean = false,
    val invalidField: AccountField? = null,
    val message: String? = null,
    val messageIsError: Boolean = true,
    val isSubmitting: Boolean = false,
)

sealed interface SessionState {
    data object Restoring : SessionState
    data object SignedOut : SessionState
    data class Authenticated(val user: AuthUser) : SessionState
}

data class BookclubUiState(
    val session: SessionState = SessionState.Restoring,
    val language: ProductLanguage = ProductLanguage.EnglishUS,
    val authRoute: AppRoute = AppRoute.AccountLanding,
    val form: AuthFormState = AuthFormState(),
    val selectedTab: AppTab = AppTab.Home,
    val detailRoute: AppRoute? = null,
    val appearance: BookclubAppearance = BookclubAppearance.Light,
)

class SessionViewModel(
    private val repository: AuthRepository,
    private val copy: ProductCopy,
    private val preferences: AppPreferences,
) : ViewModel() {
    private val initialPreferences = preferences.load()
    private val mutableState = MutableStateFlow(
        BookclubUiState(
            language = initialPreferences.language,
            appearance = initialPreferences.appearance,
        )
    )
    val state: StateFlow<BookclubUiState> = mutableState.asStateFlow()

    private var pendingPush: PushDestination? = null
    private var pendingInvitationToken: String? = null

    init {
        viewModelScope.launch { applyAuthResult(repository.restoreSession()) }
    }

    fun navigate(route: AppRoute) {
        mutableState.update {
            it.copy(
                authRoute = route,
                form = if (route == it.authRoute) it.form else it.form.clearFeedback(),
            )
        }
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

    fun selectTab(tab: AppTab) {
        mutableState.update { current ->
            if (current.selectedTab == tab) current
            else current.copy(selectedTab = tab, detailRoute = null)
        }
    }

    fun setLanguage(language: ProductLanguage) {
        preferences.setLanguage(language)
        mutableState.update { it.copy(language = language) }
    }

    fun setAppearance(appearance: BookclubAppearance) {
        preferences.setAppearance(appearance)
        mutableState.update { it.copy(appearance = appearance) }
    }

    fun signIn() {
        val snapshot = mutableState.value
        val form = snapshot.form
        val language = snapshot.language
        if (!validEmail(form.email)) {
            fail(AccountField.Email, copy.text("enterValidEmail", language))
            return
        }
        if (form.password.isEmpty()) {
            fail(AccountField.Password, copy.text("enterPassword", language))
            return
        }

        submit {
            repository.signIn(form.email.trim().lowercase(), form.password)
        }
    }

    fun createAccount() {
        val snapshot = mutableState.value
        val form = snapshot.form
        val language = snapshot.language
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

        submit {
            repository.signUp(
                name = form.name.trim(),
                email = form.email.trim().lowercase(),
                password = form.password,
                confirmPassword = form.confirmPassword,
            )
        }
    }

    fun requestPasswordReset() {
        val snapshot = mutableState.value
        val language = snapshot.language
        if (!validEmail(snapshot.form.email)) {
            fail(AccountField.Email, copy.text("enterValidEmail", language))
            return
        }
        setSubmitting(true)
        viewModelScope.launch {
            val result = repository.requestPasswordReset(snapshot.form.email.trim().lowercase())
            mutableState.update { current ->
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
        if (form.password.length < 8) {
            fail(AccountField.Password, copy.text("passwordTooShort", snapshot.language))
            return
        }
        if (form.password != form.confirmPassword) {
            fail(AccountField.ConfirmPassword, copy.text("passwordsDoNotMatch", snapshot.language))
            return
        }
        setSubmitting(true)
        viewModelScope.launch {
            val result = repository.resetPassword(route.token, form.password, form.confirmPassword)
            mutableState.update { current ->
                current.copy(
                    session = if (result is ApiResult.Success) SessionState.SignedOut else current.session,
                    form = current.form.copy(
                        password = if (result is ApiResult.Success) "" else current.form.password,
                        confirmPassword = if (result is ApiResult.Success) "" else current.form.confirmPassword,
                        isSubmitting = false,
                        invalidField = null,
                        message = if (result is ApiResult.Success) {
                            copy.text("resetPasswordSuccess", current.language)
                        } else {
                            apiMessage((result as ApiResult.Failure).failure, current.language)
                        },
                        messageIsError = result is ApiResult.Failure,
                    )
                )
            }
        }
    }

    fun signOut() {
        pendingInvitationToken = null
        pendingPush = null
        setSubmitting(true)
        viewModelScope.launch { applyAuthResult(repository.signOut()) }
    }

    fun handleIntent(intent: Intent?) {
        val rawLink = intent?.dataString
        if (rawLink != null) {
            when (val link = AppLinkParser(com.bookclub.app.BuildConfig.APP_LINK_BASE_URL).parse(rawLink)) {
                is DeepLinkDestination.VerifyEmail -> confirmEmail(link.token)
                is DeepLinkDestination.PasswordReset -> navigate(AppRoute.ResetPassword(link.token))
                is DeepLinkDestination.ClubInvitation -> {
                    val current = mutableState.value
                    if (current.session is SessionState.Authenticated) {
                        openInvitation(link.token)
                    } else {
                        pendingInvitationToken = link.token
                        backToLanding()
                    }
                }
                null -> Unit
            }
        }

        PushPayload.fromIntent(intent)?.destination?.let { destination ->
            val current = mutableState.value
            if (current.session is SessionState.Authenticated) openPush(destination)
            else pendingPush = destination
        }
    }

    private fun confirmEmail(token: String) {
        navigate(AppRoute.VerifyEmail(token))
        setSubmitting(true)
        viewModelScope.launch {
            val result = repository.confirmEmail(token)
            mutableState.update { current ->
                current.copy(
                    form = current.form.copy(
                        isSubmitting = false,
                        message = if (result is ApiResult.Success) {
                            copy.text("verificationConfirmedBody", current.language)
                        } else {
                            apiMessage((result as ApiResult.Failure).failure, current.language)
                        },
                        messageIsError = result is ApiResult.Failure,
                    )
                )
            }
        }
    }

    private fun submit(operation: suspend () -> AuthResult) {
        setSubmitting(true)
        viewModelScope.launch { applyAuthResult(operation()) }
    }

    private fun applyAuthResult(result: AuthResult) {
        mutableState.update { current ->
            when (result) {
                is AuthResult.Authenticated -> current.copy(
                    session = SessionState.Authenticated(result.user),
                    authRoute = AppRoute.AccountLanding,
                    form = AuthFormState(),
                )
                AuthResult.SignedOut -> current.copy(
                    session = SessionState.SignedOut,
                    authRoute = AppRoute.AccountLanding,
                    form = AuthFormState(),
                    selectedTab = AppTab.Home,
                    detailRoute = null,
                )
                is AuthResult.Failure -> current.copy(
                    session = SessionState.SignedOut,
                    form = current.form.copy(
                        isSubmitting = false,
                        invalidField = null,
                        message = authMessage(result.reason, current.language),
                        messageIsError = true,
                    ),
                )
            }
        }
        if (result is AuthResult.Authenticated) {
            pendingInvitationToken?.let(::openInvitation)
            pendingInvitationToken = null
            pendingPush?.let(::openPush)
            pendingPush = null
        }
    }

    private fun openInvitation(token: String) {
        mutableState.update { current ->
            current.copy(
                selectedTab = AppTab.Clubs,
                detailRoute = AppRoute.EnterClub(token),
            )
        }
    }

    private fun openPush(destination: PushDestination) {
        mutableState.update { current ->
            when (destination) {
                PushDestination.Home -> current.copy(selectedTab = AppTab.Home, detailRoute = null)
                is PushDestination.Club -> current.copy(
                    selectedTab = AppTab.Clubs,
                    detailRoute = AppRoute.Club(destination.clubId),
                )
                is PushDestination.ClubBook -> current.copy(
                    selectedTab = AppTab.Clubs,
                    detailRoute = AppRoute.ClubBook(destination.clubId, destination.clubBookId),
                )
                is PushDestination.UserBook -> current.copy(
                    selectedTab = AppTab.Library,
                    detailRoute = AppRoute.PersonalBook(destination.userBookId),
                )
            }
        }
    }

    private fun authMessage(failure: AuthFailure, language: ProductLanguage): String = when (failure) {
        is AuthFailure.Api -> apiMessage(failure.failure, language)
        AuthFailure.InvalidResponse -> copy.text("authRequestFailed", language)
        AuthFailure.MissingSessionToken -> copy.text("sessionTokenMissing", language)
    }

    private fun apiMessage(failure: ApiFailure, language: ProductLanguage): String {
        if (failure is ApiFailure.UnexpectedStatus) {
            return when (failure.code?.rawValue) {
                "INVALID_EMAIL_OR_PASSWORD", "INVALID_PASSWORD" -> copy.text("invalidCredentials", language)
                "EMAIL_ALREADY_EXISTS", "EMAIL_TAKEN", "USER_ALREADY_EXISTS" ->
                    copy.text("emailAlreadyRegistered", language)
                "EMAIL_NOT_VERIFIED" -> copy.text("emailNotVerified", language)
                "INVALID_TOKEN", "TOKEN_EXPIRED" -> copy.text("verificationLinkExpired", language)
                else -> failure.serverMessage?.takeIf(String::isNotBlank)
                    ?: copy.text("authRequestFailed", language)
            }
        }
        return copy.text("authRequestFailed", language)
    }

    private fun fail(field: AccountField, message: String) {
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

    private fun setSubmitting(value: Boolean) {
        mutableState.update { current ->
            current.copy(form = current.form.copy(isSubmitting = value, message = null))
        }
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

    class Factory(
        private val repository: AuthRepository,
        private val copy: ProductCopy,
        private val preferences: AppPreferences,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            require(modelClass.isAssignableFrom(SessionViewModel::class.java))
            return SessionViewModel(repository, copy, preferences) as T
        }
    }
}
