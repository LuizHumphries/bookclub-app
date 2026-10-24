package com.bookclub.app.app

import com.bookclub.app.core.auth.AuthFailure
import com.bookclub.app.core.auth.CurrentTermsPolicy
import com.bookclub.app.core.auth.AuthUser
import com.bookclub.app.core.auth.models.AccountAge
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.network.ApiCallException
import com.bookclub.app.core.network.ApiFailure
import com.bookclub.app.core.network.ApiResult
import com.bookclub.app.core.product.clubs.ClubMembership
import com.bookclub.app.core.product.library.LibraryEntry
import com.bookclub.app.core.product.library.LibraryFilter
import com.bookclub.app.core.product.reactions.ReactionsUiState
import com.bookclub.app.core.settings.BookclubAppIcon
import com.bookclub.app.core.settings.BookclubAppearance
import com.bookclub.app.feature.clubs.invitations.models.memberCount
import kotlinx.coroutines.CancellationException
import com.bookclub.app.core.product.library.matches

enum class AccountField {
    Name,
    Email,
    Password,
    ConfirmPassword,
}

/** Result states for inbound verification and password-reset links. */
enum class AuthLinkResultState {
    Idle,
    Loading,
    Succeeded,
    TerminalExpiredOrUsed,
    TerminalMalformed,
    RetryableConnectivity,
    Failed,
}

internal fun authLinkResultState(failure: ApiFailure): AuthLinkResultState = when (failure) {
    is ApiFailure.Transport -> AuthLinkResultState.RetryableConnectivity
    is ApiFailure.UnexpectedStatus -> when (failure.code?.rawValue) {
        "TOKEN_EXPIRED" -> AuthLinkResultState.TerminalExpiredOrUsed
        "INVALID_TOKEN" -> AuthLinkResultState.TerminalMalformed
        else -> AuthLinkResultState.Failed
    }
    is ApiFailure.InvalidRequest, is ApiFailure.UnexpectedBody -> AuthLinkResultState.Failed
}

internal fun authLinkRetryIsAvailable(state: AuthLinkResultState): Boolean =
    state == AuthLinkResultState.RetryableConnectivity

internal fun authLinkNeedsRecovery(state: AuthLinkResultState): Boolean =
    state == AuthLinkResultState.TerminalExpiredOrUsed ||
        state == AuthLinkResultState.TerminalMalformed

internal fun authLinkRecoveryRoute(verification: Boolean): AppRoute =
    if (verification) AppRoute.VerificationRecovery else AppRoute.PasswordResetRequest

internal fun authLinkBackRoute(): AppRoute = AppRoute.SignIn

internal fun shouldIgnoreDuplicateVerificationLink(
    currentRoute: AppRoute,
    token: String,
    state: AuthLinkResultState,
): Boolean = currentRoute == AppRoute.VerifyEmail(token) &&
    state != AuthLinkResultState.Idle &&
    state != AuthLinkResultState.RetryableConnectivity

internal fun authLinkSuccessState(state: BookclubUiState, message: String): BookclubUiState =
    state.copy(
        form = state.form.copy(
            isSubmitting = false,
            invalidField = null,
            message = message,
            messageIsError = false,
            authLinkResultState = AuthLinkResultState.Succeeded,
        )
    )

internal const val RESEND_COOLDOWN_SECONDS = 60

/**
 * Drops screen-scoped state when the reader moves to another auth screen: feedback and the
 * resend confirmation belong to the screen that produced them, and a carried-over password
 * must come back masked. Typed field values and the resend cooldown intentionally survive.
 */
internal fun AuthFormState.leavingScreen(): AuthFormState = copy(
    invalidField = null,
    message = null,
    messageIsError = true,
    resendMessage = null,
    resendMessageIsError = false,
    passwordIsVisible = false,
    isResendingVerification = false,
    currentTermsPolicy = null,
    termsPolicyLocale = null,
    isLoadingCurrentTermsPolicy = false,
    termsPolicyRequestFailed = false,
    acceptedTermsVersion = null,
)

/** Drops the in-progress birth selection (sign-up form reset). */
internal fun AuthFormState.clearingBirthState(): AuthFormState = copy(
    birthMonth = null,
    birthYear = null,
    birthStepCompleted = false,
)

/**
 * True while an in-flight auth request still belongs to the screen visit that started it.
 * Leaving the screen bumps the generation, so a late completion cannot write into the form
 * of whichever screen the reader is on now (including the same route visited again).
 */
internal fun requestOwnsScreen(
    current: BookclubUiState,
    route: AppRoute,
    requestGeneration: Int,
    currentGeneration: Int,
): Boolean = current.authRoute == route && requestGeneration == currentGeneration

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
    val isResendingVerification: Boolean = false,
    val resendCooldownSeconds: Int = 0,
    val resendMessage: String? = null,
    val resendMessageIsError: Boolean = false,
    val authLinkResultState: AuthLinkResultState = AuthLinkResultState.Idle,
    val currentTermsPolicy: CurrentTermsPolicy? = null,
    val termsPolicyLocale: ProductLanguage? = null,
    val isLoadingCurrentTermsPolicy: Boolean = false,
    val termsPolicyRequestFailed: Boolean = false,
    val acceptedTermsVersion: String? = null,
    val birthMonth: Int? = null,
    val birthYear: Int? = null,
    val birthStepCompleted: Boolean = false,
    val underAgeRejected: Boolean = false,
) {
    val hasBirthSelection: Boolean get() = birthMonth != null && birthYear != null
}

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
    val detailBackStack: List<AppRoute> = emptyList(),
    val appearance: BookclubAppearance = BookclubAppearance.Light,
    val appIcon: BookclubAppIcon = BookclubAppIcon.NooklingA1,
    val product: ProductUiState = ProductUiState(),
    val reactions: ReactionsUiState = ReactionsUiState(),
    val age: AgeUiState = AgeUiState(),
)

/** Server-owned age projection plus the transient state of the blocking age screens. */
data class AgeUiState(
    val age: AccountAge? = null,
    val isLoading: Boolean = false,
    val loadFailed: Boolean = false,
    val birthMonth: Int? = null,
    val birthYear: Int? = null,
    val isSubmitting: Boolean = false,
    val errorCode: String? = null,
    val isUnderMinimum: Boolean = false,
) {
    val canSubmit: Boolean get() = birthMonth != null && birthYear != null && !isSubmitting && !isUnderMinimum
}

/** Dedicated signed-out handoff for the one sign-in failure that permits recovery UI. */
internal fun emailNotVerifiedState(state: BookclubUiState, email: String): BookclubUiState =
    state.copy(
        session = SessionState.SignedOut,
        authRoute = AppRoute.EmailNotVerified,
        form = state.form.copy(
            email = email,
            password = "",
            confirmPassword = "",
            passwordIsVisible = false,
            invalidField = null,
            message = null,
            messageIsError = false,
            isSubmitting = false,
        ),
    )

internal fun isEmailNotVerifiedFailure(failure: AuthFailure): Boolean {
    val apiFailure = (failure as? AuthFailure.Api)?.failure as? ApiFailure.UnexpectedStatus
    return apiFailure?.status == 403 && apiFailure.code?.rawValue == "EMAIL_NOT_VERIFIED"
}

/** A 202 signup is deliberately a signed-out mailbox-instructions state. */
internal fun signupAcceptedState(state: BookclubUiState): BookclubUiState = state.copy(
    session = SessionState.SignedOut,
    authRoute = AppRoute.EmailVerificationInstructions,
    form = AuthFormState(email = state.form.email),
)

/** Applies a failed public sign-in without changing the current auth route. */
internal fun ordinaryAuthFailureState(
    state: BookclubUiState,
    failure: AuthFailure,
    copy: ProductCopy,
): BookclubUiState = state.copy(
    session = SessionState.SignedOut,
    form = state.form.copy(
        isSubmitting = false,
        invalidField = null,
        message = when (failure) {
            is AuthFailure.Api -> when (val apiFailure = failure.failure) {
                is ApiFailure.UnexpectedStatus -> copy.apiErrorMessage(
                    code = apiFailure.code?.rawValue,
                    language = state.language,
                    fallback = copy.text("authRequestFailed", state.language),
                )
                else -> copy.text("authRequestFailed", state.language)
            }
            AuthFailure.InvalidResponse -> copy.text("authRequestFailed", state.language)
            AuthFailure.MissingSessionToken -> copy.text("sessionTokenMissing", state.language)
        },
        messageIsError = true,
    ),
)

/** Applies the resend response after the single-flight request has completed. */
internal fun resendVerificationState(
    state: BookclubUiState,
    result: ApiResult,
    copy: ProductCopy,
): BookclubUiState {
    val accepted = result is ApiResult.Success
    val failure = (result as? ApiResult.Failure)?.failure
    val rateLimitFailure = (failure as? ApiFailure.UnexpectedStatus)?.takeIf { it.status == 429 }
    val retryAfter = rateLimitFailure?.retryAfterSeconds
        ?.coerceAtLeast(1L)
        ?.coerceAtMost(Int.MAX_VALUE.toLong())
        ?.toInt()
    val cooldown = when {
        accepted -> RESEND_COOLDOWN_SECONDS
        retryAfter != null -> retryAfter
        rateLimitFailure != null -> RESEND_COOLDOWN_SECONDS
        else -> 0
    }
    val message = if (accepted) {
        copy.text("resendVerificationAccepted", state.language)
    } else if (rateLimitFailure != null) {
        // Rate limiting is a transport outcome even when the server omits its
        // optional error envelope/code; keep the existing localized rate-limit
        // copy and let Retry-After determine the cooldown above.
        copy.text("apiErrorTooManyRequests", state.language)
    } else if (failure is ApiFailure.UnexpectedStatus) {
        copy.apiErrorMessage(
            code = failure.code?.rawValue,
            language = state.language,
            fallback = copy.text("resendVerificationFailed", state.language),
        )
    } else {
        copy.text("resendVerificationFailed", state.language)
    }
    return state.copy(
        form = state.form.copy(
            isResendingVerification = false,
            resendCooldownSeconds = cooldown,
            resendMessage = message,
            resendMessageIsError = !accepted,
        ),
    )
}

/**
 * Resolves the first useful status filter for the initial Library projection. Keep this pure so
 * both the load path and unit tests exercise the same exact priority, including an empty shelf.
 */
internal fun preferredLibraryFilter(entries: List<LibraryEntry>): LibraryFilter {
    val hasEntries: (LibraryFilter) -> Boolean = { filter -> entries.any(filter::matches) }
    return listOf(
        LibraryFilter.Reading,
        LibraryFilter.WantToRead,
        LibraryFilter.Paused,
        LibraryFilter.Finished,
        LibraryFilter.All,
    ).firstOrNull(hasEntries) ?: LibraryFilter.All
}

/** Keeps a useful filter selected by the reader and replaces only an empty initial choice. */
internal fun resolveInitialLibraryFilter(
    current: LibraryFilter,
    entries: List<LibraryEntry>,
): LibraryFilter {
    val currentHasEntries = entries.any(current::matches)
    return if (currentHasEntries) current else preferredLibraryFilter(entries)
}

/** Maps stable safety-report HTTP outcomes to product copy without exposing server text. */
internal fun safetyReportErrorMessage(
    error: Throwable,
    language: ProductLanguage,
    copy: ProductCopy,
): String {
    val failure = (error as? ApiCallException)?.failure
    return when (failure) {
        is ApiFailure.UnexpectedStatus -> when (failure.status) {
            400 -> copy.text("safetyReportBadRequest", language)
            403 -> copy.text("safetyReportForbidden", language)
            404 -> copy.text("safetyReportNotFound", language)
            409 -> copy.text("safetyReportConflict", language)
            429 -> copy.text("safetyReportRateLimited", language)
            else -> copy.text("safetyReportFailed", language)
        }
        else -> copy.text("safetyReportFailed", language)
    }
}

/**
 * The cached roster after an accepted member action (null [updated] removes the member), with the
 * Clubs-list member count recomputed from it and no Club load left pending for it: a load already in
 * flight was requested before the action.
 */
internal fun ClubsUiState.applyingMembershipChange(
    clubId: String,
    membershipId: String,
    updated: ClubMembership?,
): ClubsUiState {
    val snapshot = snapshots[clubId] ?: return copy(loadingClubIds = loadingClubIds - clubId)
    val memberships = if (updated == null) {
        snapshot.memberships.filterNot { it.id == membershipId }
    } else {
        snapshot.memberships.map { if (it.id == updated.id) updated else it }
            .let { rows -> if (rows.none { it.id == updated.id }) rows + updated else rows }
    }
    val summary = summaries[clubId]
    return copy(
        snapshots = snapshots + (clubId to snapshot.copy(memberships = memberships)),
        summaries = if (summary == null) summaries else summaries + (
            clubId to summary.copy(memberCount = memberships.count { it.state == "active" })
        ),
        loadingClubIds = loadingClubIds - clubId,
    )
}

/** Every bottom-tab press is a root transition, including a press on the active tab. */
internal fun BookclubUiState.selectingTab(tab: AppTab): BookclubUiState = copy(
    selectedTab = tab,
    detailRoute = null,
    detailBackStack = emptyList(),
    product = product.copy(badges = product.badges.copy(selectedId = null)),
)

/** Coroutine failures must not turn lifecycle cancellation into a visible product error. */
internal suspend inline fun <R> sessionRunCatching(
    crossinline block: suspend () -> R,
): Result<R> = try {
    Result.success(block())
} catch (error: CancellationException) {
    throw error
} catch (error: Throwable) {
    Result.failure(error)
}

/** Marks an invitation command busy only after its existing idempotency key is available. */
internal fun beginInvitationMutation(
    mutationId: () -> String?,
    setBusy: () -> Unit,
): String? {
    val id = mutationId() ?: return null
    setBusy()
    return id
}
