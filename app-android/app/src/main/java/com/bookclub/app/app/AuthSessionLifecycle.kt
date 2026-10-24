package com.bookclub.app.app

import com.bookclub.app.core.auth.AuthRepository
import com.bookclub.app.core.auth.AuthResult
import com.bookclub.app.core.auth.AuthUser
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.feature.push.services.PushInstallationSynchronizer
import com.bookclub.app.core.product.changelog.ChangelogPresentationState
import com.bookclub.app.core.settings.ProfileImageStore
import com.bookclub.app.feature.account.AuthMessages
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.update
import com.bookclub.app.core.product.reactions.ReactionsUiState

/**
 * Owns the signed-in/signed-out transition: session restore, sign-out, 401 invalidation and
 * the state reset that follows every [AuthResult]. Feature-specific resets and loads go through
 * [AuthSessionHost] so this class never calls another controller.
 */
internal class AuthSessionLifecycle(
    private val store: SessionStore,
    private val repository: AuthRepository,
    private val copy: ProductCopy,
    private val profileImages: ProfileImageStore,
    private val mutationIntents: MutationIntentStore,
    private val pushTokenSynchronizer: PushInstallationSynchronizer?,
    private val authMessages: AuthMessages,
    private val linkState: AppLinkState,
    host: AuthSessionHost,
) : AuthSessionHost by host {
    private val mutableState = store.mutableState
    private val viewModelScope = store.scope
    private var sessionGeneration: Long by store::sessionGeneration
    private var changelogPresentationState by store::changelogPresentationState
    private var pendingPush by linkState::pendingPush
    private var pendingInvitationToken by linkState::pendingInvitationToken
    private var queuedInvitationToken by linkState::queuedInvitationToken
    private val invitationAuthenticationHandoffs get() = linkState.invitationAuthenticationHandoffs

    fun restoreSession() {
        viewModelScope.launch { applyAuthResult(repository.restoreSession()) }
    }

    fun signOut() {
        if (mutableState.value.form.isSubmitting) return
        pendingInvitationToken = null
        queuedInvitationToken = null
        pendingPush = null
        invitationAuthenticationHandoffs.clear()
        clearPendingCompletionCorrections()
        mutationIntents.clear()
        setSubmitting(true)
        val accountID = (mutableState.value.session as? SessionState.Authenticated)?.user?.id
        val capturedSessionGeneration = sessionGeneration
        viewModelScope.launch {
            accountID?.let {
                pushTokenSynchronizer?.disable(it, pushSessionBinding(it, capturedSessionGeneration))
            }
            if (accountID != null && !isCurrentPushSession(accountID, capturedSessionGeneration)) {
                return@launch
            }
            val result = repository.signOut()
            if (accountID != null && !isCurrentPushSession(accountID, capturedSessionGeneration)) {
                return@launch
            }
            applyAuthResult(result)
        }
    }

    /**
     * Called by the shared API client when a protected request receives 401. Keep an
     * invitation that was opened before expiry so the next successful sign-in can
     * resume the same join intent, while discarding every other authenticated surface.
     */
    fun invalidateSession(requestToken: String) {
        // ApiClient already verified the token before invoking this callback. The
        // argument remains part of the seam so callers cannot accidentally treat an
        // unrelated transport failure as an authentication boundary.
        if (requestToken.isBlank()) return
        val current = mutableState.value
        val invitation = pendingInvitationToken
            ?: queuedInvitationToken
            // A reader may have typed a token into Enter Club without opening a
            // deep link. Preserve that draft too if a different protected request
            // discovers that the bearer expired while the sheet is visible.
            ?: current.product.clubs.invitationToken.takeIf(String::isNotBlank)
        if (invitation != null) pendingInvitationToken = invitation
        if (!repository.invalidateSession(requestToken)) return
        applyAuthResult(AuthResult.SignedOut)
        mutableState.update { state ->
            state.copy(
                form = state.form.copy(
                    message = copy.text("sessionExpired", state.language),
                    messageIsError = false,
                )
            )
        }
    }

    fun applyAuthResult(
        result: AuthResult,
        signedOutRoute: AppRoute = AppRoute.AccountLanding,
        signedOutForm: AuthFormState = AuthFormState(),
    ) {
        if (result is AuthResult.Authenticated || result is AuthResult.SignedOut) {
            sessionGeneration += 1L
            changelogPresentationState = ChangelogPresentationState()
            invalidateSessionScopedCaches()
        }
        if (result is AuthResult.Authenticated) {
            mutationIntents.setAccount(result.user.id)
        }
        mutableState.update { current ->
            when (result) {
                is AuthResult.Authenticated -> current.copy(
                    session = SessionState.Authenticated(result.user),
                    authRoute = AppRoute.AccountLanding,
                    form = AuthFormState(),
                    age = AgeUiState(age = result.age),
                    reactions = ReactionsUiState(),
                    product = current.product.copy(
                        account = current.product.account.copy(
                            sessionIsMemoryOnly = repository.sessionIsMemoryOnly,
                            localImagePath = profileImages.currentPath(),
                            engagementSettings = null,
                            isLoadingEngagementSettings = false,
                            isUpdatingEngagementSettings = false,
                            isChangelogDialogPresented = false,
                            changelogAcknowledgementError = null,
                            isChangelogAcknowledging = false,
                            notificationsEnabled = false,
                            notificationError = null,
                        ),
                        library = current.product.library.copy(isInitialLoad = !productHasLoaded),
                        communityNotes = emptyMap(),
                        clubs = current.product.clubs.copy(
                            settingsDraft = null,
                            settingsImageReferences = emptyMap(),
                            imageErrors = emptyMap(),
                        ),
                    ),
                )
                AuthResult.SignupAccepted -> signupAcceptedState(current)
                AuthResult.SignedOut -> current.copy(
                    session = SessionState.SignedOut,
                    authRoute = signedOutRoute,
                    form = signedOutForm,
                    selectedTab = AppTab.Home,
                    detailRoute = null,
                    detailBackStack = emptyList(),
                    reactions = ReactionsUiState(),
                    age = AgeUiState(),
                    product = ProductUiState(
                        badges = BadgesUiState(state = BadgesLoadState.SessionLost),
                    ),
                )
                is AuthResult.Failure -> current.copy(
                    session = SessionState.SignedOut,
                    age = AgeUiState(),
                    form = current.form.copy(
                        isSubmitting = false,
                        invalidField = null,
                        message = authMessages.authMessage(result.reason, current.language),
                        messageIsError = true,
                    ),
                )
            }
        }
        if (result is AuthResult.Authenticated) {
            loadAge()
            loadProduct()
            loadBadges()
            loadStreak()
            loadEngagementSettings()
            synchronizePush(mutableState.value.product.account.notificationsPermissionGranted)
            pendingInvitationToken?.let(::openInvitation)
            pendingInvitationToken = null
            pendingPush?.let(::openPush)
            pendingPush = null
        } else if (result is AuthResult.SignedOut) {
            resetFeatureStateForSignOut()
            queuedInvitationToken = null
            invitationAuthenticationHandoffs.clear()
            mutationIntents.clear()
        }
    }

    fun installAuthenticatedUser(user: AuthUser) {
        mutableState.update { current -> current.copy(session = SessionState.Authenticated(user)) }
    }
}
