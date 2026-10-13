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
import com.bookclub.app.core.network.ApiCallException
import com.bookclub.app.core.network.OperationId
import com.bookclub.app.core.network.ApiResult
import com.bookclub.app.core.push.PushDestination
import com.bookclub.app.core.push.PushPayload
import com.bookclub.app.core.push.PushSessionBinding
import com.bookclub.app.core.push.PushTokenSyncResult
import com.bookclub.app.core.push.PushTokenSynchronizer
import com.bookclub.app.core.product.ProductRepository
import com.bookclub.app.core.product.ActivityDayReason
import com.bookclub.app.core.product.APIClubBookPageReaction
import com.bookclub.app.core.product.APIUserBookPageReaction
import com.bookclub.app.core.product.BookNoteDeletion
import com.bookclub.app.core.product.BadgeDefinition
import com.bookclub.app.core.product.LibraryEntry
import com.bookclub.app.core.product.LibraryFilter
import com.bookclub.app.core.product.Club
import com.bookclub.app.core.product.ClubBook
import com.bookclub.app.core.product.ClubBookAudienceOption
import com.bookclub.app.core.product.ClubBookMutation
import com.bookclub.app.core.product.ClubInvitation
import com.bookclub.app.core.product.ClubMembership
import com.bookclub.app.core.product.ClubReading
import com.bookclub.app.core.product.ClubSummary
import com.bookclub.app.core.product.ClubSnapshot
import com.bookclub.app.core.product.PastReadImportDraft
import com.bookclub.app.core.product.ChangelogPresentation
import com.bookclub.app.core.product.ChangelogPresentationState
import com.bookclub.app.core.product.CatalogBook
import com.bookclub.app.core.product.AnnotationPatch
import com.bookclub.app.core.product.CommunityNote
import com.bookclub.app.core.product.ReactionKind
import com.bookclub.app.core.product.ReactionsUiState
import com.bookclub.app.core.product.PageReactionAudienceUpdateRequest
import com.bookclub.app.core.product.PageReactionContentInput
import com.bookclub.app.core.product.PageReactionCreateRequest
import com.bookclub.app.core.product.PageReactionHideRequest
import com.bookclub.app.core.product.PageReactionMediaRequest
import com.bookclub.app.core.product.PageReactionMutationRequest
import com.bookclub.app.core.product.PageReactionTarget
import com.bookclub.app.core.product.PageReactionVisibility
import com.bookclub.app.core.product.hasAtMostCodePoints
import com.bookclub.app.core.product.AnnotationKind
import com.bookclub.app.core.product.noteTexts
import com.bookclub.app.core.product.pageReactionContainsPage
import com.bookclub.app.core.product.shouldCelebrateFirstReaction
import com.bookclub.app.core.product.MembershipMutation
import com.bookclub.app.core.product.ReadingRecord
import com.bookclub.app.core.product.ReadingStatus
import com.bookclub.app.core.product.ReadingTransition
import com.bookclub.app.core.product.SearchBook
import com.bookclub.app.core.product.SharedReadingRound
import com.bookclub.app.core.product.UserBook
import com.bookclub.app.core.product.UserBookAnnotation
import com.bookclub.app.core.product.UserBookAnnotationAudience
import com.bookclub.app.core.product.audienceAfterHidingFromClub
import com.bookclub.app.core.product.pageReactionAudienceAfterHidingFromClub
import com.bookclub.app.core.product.SafetyReportReason
import com.bookclub.app.core.product.SafetyReportTarget
import com.bookclub.app.core.settings.AppPreferences
import com.bookclub.app.core.settings.AppIconManager
import com.bookclub.app.core.settings.BookclubAppIcon
import com.bookclub.app.core.settings.BookclubAppearance
import com.bookclub.app.core.settings.ProgressHistorySort
import com.bookclub.app.core.product.PartialDate
import com.bookclub.app.core.product.ProgressHistory
import com.bookclub.app.core.settings.ProfileImageStore
import com.bookclub.app.core.settings.ProfileImageException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.supervisorScope
import kotlinx.coroutines.withContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlin.coroutines.coroutineContext
import java.time.Instant
import java.util.TimeZone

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
    val detailBackStack: List<AppRoute> = emptyList(),
    val appearance: BookclubAppearance = BookclubAppearance.Light,
    val appIcon: BookclubAppIcon = BookclubAppIcon.NooklingA1,
    val product: ProductUiState = ProductUiState(),
    val reactions: ReactionsUiState = ReactionsUiState(),
)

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
private suspend inline fun <R> sessionRunCatching(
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

class SessionViewModel(
    private val repository: AuthRepository,
    private val productRepository: ProductRepository,
    private val copy: ProductCopy,
    private val preferences: AppPreferences,
    private val appIconManager: AppIconManager,
    private val profileImages: ProfileImageStore,
    private val mutationIntents: MutationIntentStore = MutationIntentStore(),
    private val pushTokenSynchronizer: PushTokenSynchronizer? = null,
) : ViewModel() {
    private val initialPreferences = preferences.load()
    private val mutableState = MutableStateFlow(
        BookclubUiState(
            language = initialPreferences.language,
            appearance = initialPreferences.appearance,
            appIcon = appIconManager.current(),
        )
    )
    val state: StateFlow<BookclubUiState> = mutableState.asStateFlow()

    private var pendingPush: PushDestination? = null
    private var pendingInvitationToken: String? = null
    private var queuedInvitationToken: String? = null
    private var productLoadJob: Job? = null
    private var badgesLoadJob: Job? = null
    private var streakLoadJob: Job? = null
    private var streakLoadGeneration = 0L
    private val streakMonthCache = StreakMonthCache()
    /** The in-flight streak load also refreshes stats, so a cached month page must not cancel it. */
    private var streakJobRefreshesStats = false
    private var productHasLoaded = false
    private var productLoadGeneration = 0L
    private var badgesLoadGeneration = 0L
    private var badgesRefreshRequestedAfterCurrent = false
    private val badgesAwardTracker = BadgeAwardTracker()
    private val pendingBadgeSeenMutationIds = mutableMapOf<String, String>()
    private val badgeSeenAcknowledgementJobs = mutableMapOf<String, Job>()
    private val confirmedBadgeSeenAt = mutableMapOf<String, String>()
    private var badgeAwardDismissalInFlight = false
    private val badgeAwardDismissalBatchIds = mutableSetOf<String>()
    private var sessionGeneration = 0L
    private var changelogPresentationState = ChangelogPresentationState()
    private val clubRemovalGenerations = mutableMapOf<String, Long>()
    private val clubLoadGenerations = mutableMapOf<String, Long>()
    private val invitationLoadGenerations = mutableMapOf<String, Long>()
    private val sharedReadingLoadGenerations = mutableMapOf<String, Long>()
    private val pastReadReviewLoadGenerations = mutableMapOf<String, Long>()
    private val sharedClubBookLoadGenerations = mutableMapOf<String, Long>()
    private val userBookReactionLoadGenerations = mutableMapOf<String, Long>()
    private val clubBookReactionLoadGenerations = mutableMapOf<String, Long>()
    private val annotationAudienceLoadGenerations = mutableMapOf<String, Long>()
    private var searchJob: Job? = null
    private var searchGeneration = 0L
    private val communityNotesGenerations = mutableMapOf<String, Long>()
    private val communityNotesSheetTokens = mutableMapOf<String, Long>()
    private var authorSearchJob: Job? = null
    private var authorSearchGeneration = 0L
    private var clubBookSearchJob: Job? = null
    /** Club whose settings form opened Invitations; only Back from that route reopens it. */
    private var settingsReturnClubId: String? = null
    private val sharedReadingJobs = mutableMapOf<String, Job>()
    private val sharedClubBookJobs = mutableMapOf<String, Job>()
    private val userBookReactionJobs = mutableMapOf<String, Job>()
    private val clubBookReactionJobs = mutableMapOf<String, Job>()
    private var clubBookSearchGeneration = 0L
    private var bookPickerMutationGeneration = 0L
    private var bookPickerMutationIntent: MutationIntent? = null
    private data class PendingCompletionCorrection(
        val userBookId: String,
        val oldRecordId: String,
        val deletionIntent: MutationIntent,
        val replacementIntent: MutationIntent,
        val deletionCompleted: Boolean,
    )
    private val pendingCompletionCorrections = mutableMapOf<String, PendingCompletionCorrection>()
    private val clubBookSearchGate = ClubBookSearchRequestGate()
    private var resendCooldownJob: Job? = null
    private var authScreenGeneration = 0
    private var passwordResetRequestInFlight = false
    private val invitationAuthenticationHandoffs = mutableSetOf<String>()

    init {
        mutationIntents.onExpired = { intent ->
            requestMutationReconciliation(intent)
        }
        viewModelScope.launch { applyAuthResult(repository.restoreSession()) }
    }

    private fun requestMutationReconciliation(intent: MutationIntent) {
        mutableState.update { current ->
            current.copy(
                product = current.product.copy(
                    mutationReconciliation = MutationReconciliationState(
                        operation = intent.operation,
                        target = intent.target,
                        payload = intent.payload,
                    )
                )
            )
        }
    }

    private fun mutationIdOrNull(intent: MutationIntent): String? = try {
        mutationIntents.idFor(intent)
    } catch (_: MutationIntentExpiredException) {
        requestMutationReconciliation(intent)
        null
    }

    fun dismissMutationReconciliation() {
        mutableState.update { current ->
            current.copy(product = current.product.copy(mutationReconciliation = null))
        }
    }

    /** Refreshes every authenticated product domain before retiring expired attempts. */
    fun reconcileExpiredMutation() {
        val requested = mutableState.value.product.mutationReconciliation ?: return
        val capturedSessionGeneration = sessionGeneration
        val capturedAccountId = (mutableState.value.session as? SessionState.Authenticated)?.user?.id
        mutableState.update { current ->
            current.copy(product = current.product.copy(mutationReconciliation = null))
        }
        viewModelScope.launch {
            loadProduct(force = true)
            val requestedProductLoadGeneration = productLoadGeneration
            productLoadJob?.join()
            val current = mutableState.value
            fun sessionStillMatches(): Boolean {
                val session = mutableState.value.session as? SessionState.Authenticated
                return session != null &&
                    sessionGeneration == capturedSessionGeneration &&
                    session.user.id == capturedAccountId
            }
            val sessionStillMatches = sessionStillMatches()
            val refreshStillCurrent = productLoadGeneration == requestedProductLoadGeneration &&
                !current.product.library.isLoading &&
                !current.product.clubs.isLoadingList
            val refreshSucceeded = sessionStillMatches && refreshStillCurrent &&
                !current.product.library.libraryLoadFailed &&
                !current.product.library.clubsLoadFailed
            // A sign-out or account switch during the refresh owns the new session's UI.
            // The old request must finish silently instead of reopening its alert there.
            if (!sessionStillMatches) return@launch
            val affectedDomainSucceeded = refreshSucceeded &&
                refreshExpiredMutationDomain(requested, ::sessionStillMatches)
            if (!sessionStillMatches()) return@launch
            if (affectedDomainSucceeded) {
                if (requested.operation == "reading.correction.delete" ||
                    requested.operation == "reading.correction.create"
                ) {
                    markAbsentCorrectionDeletions()
                }
                mutationIntents.retireExpired(
                    MutationIntent.safe(
                        operation = requested.operation,
                        target = requested.target,
                        payload = requested.payload,
                    )
                )
            } else if (sessionStillMatches()) {
                requestMutationReconciliation(
                    MutationIntent.safe(requested.operation, requested.target, requested.payload)
                )
            }
        }
    }

    private suspend fun refreshExpiredMutationDomain(
        intent: MutationReconciliationState,
        sessionStillMatches: () -> Boolean,
    ): Boolean {
        val operation = intent.operation
        val clubOperation = operation.startsWith("club.") || operation.startsWith("shared-reading.") ||
            operation.startsWith("invitation.")
        if (!clubOperation) return true
        val clubId = intent.target.substringBefore('/').takeIf(String::isNotBlank) ?: return false
        return runCatching {
            val snapshot = try {
                productRepository.getClubSnapshot(clubId)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Throwable) {
                if ((operation == "club.leave" || operation == "club.delete") &&
                    isMissingClubSnapshot(error)
                ) {
                    if (!sessionStillMatches()) return@runCatching false
                    removeClubLocally(clubId)
                    return@runCatching true
                }
                throw error
            }
            if (!sessionStillMatches()) return@runCatching false
            mutableState.update { current ->
                current.copy(
                    product = current.product.copy(
                        library = current.product.library.copy(
                            clubs = current.product.library.clubs
                                .filterNot { it.id == clubId } + snapshot.club
                        ),
                        clubs = current.product.clubs.copy(
                            snapshots = current.product.clubs.snapshots + (clubId to snapshot),
                        ),
                    )
                )
            }
            if (!sessionStillMatches()) return@runCatching false
            if (operation.startsWith("shared-reading.")) {
                val rounds = productRepository.listSharedReadingRounds(clubId)
                val polls = productRepository.listSharedReadingPolls(clubId)
                if (!sessionStillMatches()) return@runCatching false
                mutableState.update { current ->
                    current.copy(
                        product = current.product.copy(
                            clubs = current.product.clubs.copy(
                                sharedReadingRounds = current.product.clubs.sharedReadingRounds + (clubId to rounds),
                                sharedReadingPolls = current.product.clubs.sharedReadingPolls + (clubId to polls),
                            )
                        )
                    )
                }
            }
            if (operation.startsWith("invitation.")) {
                val invitations = productRepository.listInvitations(clubId)
                if (!sessionStillMatches()) return@runCatching false
                mutableState.update { current ->
                    current.copy(
                        product = current.product.copy(
                            clubs = current.product.clubs.copy(
                                invitationRows = current.product.clubs.invitationRows + (clubId to invitations)
                            )
                        )
                    )
                }
            }
            true
        }.getOrDefault(false)
    }

    private fun isMissingClubSnapshot(error: Throwable): Boolean {
        val failure = (error as? ApiCallException)?.failure as? ApiFailure.UnexpectedStatus
        return failure?.status in setOf(403, 404) ||
            failure?.code?.rawValue in setOf("FORBIDDEN", "NOT_FOUND")
    }

    /** A missing old record proves an ambiguous correction DELETE already took effect. */
    private fun markAbsentCorrectionDeletions() {
        val entries = mutationIntents.allIntents()
        entries.asSequence()
            .filter {
                it.operation == "reading.correction.create" &&
                    it.phase in setOf(MutationPhase.Pending, MutationPhase.Retryable, MutationPhase.Expired)
            }
            .groupBy { it.target }
            .values
            .mapNotNull { it.lastOrNull() }
            .forEach { replacement ->
                val oldRecordId = replacement.payload ?: return@forEach
                val book = mutableState.value.product.library.entries
                    .firstOrNull { it.id == replacement.target } ?: return@forEach
                if (book.history.any { it.id == oldRecordId } || book.currentRecord?.id == oldRecordId) {
                    return@forEach
                }
                val deletion = entries.asReversed()
                    .firstOrNull {
                        it.operation == "reading.correction.delete" &&
                            it.target == oldRecordId &&
                            it.payload == replacement.target &&
                            it.phase in setOf(
                                MutationPhase.Pending,
                                MutationPhase.Retryable,
                                MutationPhase.Expired,
                            )
                    }
                deletion?.let {
                    mutationIntents.mark(it, MutationPhase.Completed)
                }
                val currentRecord = book.currentRecord
                if (currentRecord != null &&
                    currentRecord.id != oldRecordId &&
                    currentRecord.readingStatus in setOf(
                        ReadingStatus.Reading,
                        ReadingStatus.Paused,
                        ReadingStatus.Unknown,
                    )
                ) {
                    mutationIntents.mark(replacement, MutationPhase.Completed)
                    pendingCompletionCorrections.remove(replacement.target)
                } else if (deletion != null) {
                    pendingCompletionCorrections[replacement.target]?.let { pending ->
                        pendingCompletionCorrections[replacement.target] = pending.copy(deletionCompleted = true)
                    }
                }
            }
        syncPendingCompletionCorrectionState()
    }

    fun navigate(route: AppRoute) {
        if (route != mutableState.value.authRoute) authScreenGeneration++
        mutableState.update {
            val returningFromVerifiedLink = route == AppRoute.SignIn &&
                it.authRoute is AppRoute.VerifyEmail &&
                it.form.message != null &&
                !it.form.messageIsError
            it.copy(
                authRoute = route,
                form = if (route == it.authRoute || returningFromVerifiedLink) {
                    if (returningFromVerifiedLink) {
                        it.form.copy(
                            isSubmitting = false,
                            invalidField = null,
                            message = copy.text("verificationSignInSuccess", it.language),
                            messageIsError = false,
                        )
                    } else {
                        it.form.copy(isSubmitting = false, invalidField = null)
                    }
                } else {
                    val abandonedReset = passwordResetRequestInFlight
                    passwordResetRequestInFlight = false
                    it.form.leavingScreen().let { form ->
                        if (abandonedReset) form.copy(isSubmitting = false) else form
                    }
                },
            )
        }
    }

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

    fun selectTab(tab: AppTab) {
        discardSettingsReturn()
        mutableState.update { current -> current.selectingTab(tab) }
        if (tab == AppTab.Home) refreshStreakIfIdle()
    }

    fun setLanguage(language: ProductLanguage) {
        preferences.setLanguage(language)
        mutableState.update { it.copy(language = language) }
    }

    suspend fun loadProgressHistory(recordId: String, order: ProgressHistorySort, page: Int): ProgressHistory =
        productRepository.progressHistory(recordId, order, page)

    fun setAppearance(appearance: BookclubAppearance) {
        preferences.setAppearance(appearance)
        mutableState.update { it.copy(appearance = appearance) }
    }

    fun setAppIcon(icon: BookclubAppIcon) {
        appIconManager.set(icon)
        mutableState.update { it.copy(appIcon = appIconManager.current()) }
    }

    fun openDetail(route: AppRoute) {
        val target = route.clubIdOrNull()
        val rejected = target != null && target in mutableState.value.product.clubs.departedClubIds
        if (!rejected && route !is AppRoute.ClubInvitations) discardSettingsReturn()
        mutableState.update { current ->
            val routeClubId = route.clubIdOrNull()
            if (routeClubId != null && routeClubId in current.product.clubs.departedClubIds) {
                return@update current
            }
            val selectedTab = when (route) {
                is AppRoute.Club,
                is AppRoute.SharedReading,
                is AppRoute.ClubBook,
                is AppRoute.ClubMembers,
                is AppRoute.ClubInvitations,
                is AppRoute.ClubOwnershipTransfer,
                AppRoute.CreateClub,
                is AppRoute.EnterClub -> AppTab.Clubs
                is AppRoute.Reactions -> if (
                    route.route.initialScope == com.bookclub.app.core.product.ReactionsScope.Club &&
                        route.route.hasClubScope
                ) AppTab.Clubs else current.selectedTab
                else -> current.selectedTab
            }
            if (current.detailRoute == route && current.selectedTab == selectedTab) {
                return@update current
            }
            val switchesTab = current.selectedTab != selectedTab
            val replacesPath = switchesTab || route is AppRoute.Club || route == AppRoute.CreateClub ||
                route is AppRoute.EnterClub || route is AppRoute.SearchBookDetail ||
                (route is AppRoute.PersonalBook && current.detailRoute !is AppRoute.ClubBook)
            val history = when {
                replacesPath || current.detailRoute == null -> emptyList()
                else -> current.detailBackStack + current.detailRoute
            }
            current.copy(
                selectedTab = selectedTab,
                detailRoute = route,
                detailBackStack = history,
                product = current.product.copy(
                    badges = current.product.badges.copy(
                        selectedId = null,
                    )
                ),
            )
        }
        when (route) {
            is AppRoute.PersonalBook -> hydrateUserBook(route.userBookId)
            is AppRoute.Reactions -> {
                route.route.userBookId?.let {
                    hydrateUserBook(it)
                    loadUserBookReactions(it)
                }
                route.route.clubId?.let { loadClub(it) }
                if (route.route.hasClubScope) {
                    loadSharedClubBook(route.route.clubId!!, route.route.clubBookId!!)
                    loadClubBookReactions(route.route.clubId, route.route.clubBookId)
                }
            }
            is AppRoute.Club -> loadClub(route.clubId)
            is AppRoute.SharedReading -> {
                loadClub(route.clubId)
                loadSharedReadingRounds(route.clubId)
            }
            is AppRoute.ClubBook -> {
                loadClub(route.clubId)
                loadSharedClubBook(route.clubId, route.clubBookId)
            }
            is AppRoute.ClubInvitations -> {
                if (settingsReturnClubId == route.clubId) loadClub(route.clubId, true)
                loadInvitations(route.clubId)
            }
            is AppRoute.Badges -> loadBadges()
            else -> Unit
        }
    }

    private fun hydrateUserBook(userBookId: String, allowWhenNotVisible: Boolean = false) {
        val currentState = mutableState.value
        val reader = (currentState.session as? SessionState.Authenticated)?.user?.id ?: return
        val original = currentState.product.library.entries.firstOrNull { it.id == userBookId }
            ?.userBook ?: return
        if (original.annotations != null || userBookId in currentState.product.library.notesLoadingIds) return
        val capturedSessionGeneration = sessionGeneration
        mutableState.update { current ->
            current.copy(product = current.product.copy(library = current.product.library.copy(
                notesLoadingIds = current.product.library.notesLoadingIds + userBookId,
                entries = current.product.library.entries.map { entry ->
                    if (entry.id == userBookId) entry.copy(notesLoadFailed = false) else entry
                },
            )))
        }
        viewModelScope.launch {
            sessionRunCatching {
                productRepository.listUserBookAnnotations(userBookId)
            }
                .onSuccess { annotations ->
                    mutableState.update { current ->
                        val entry = current.product.library.entries.firstOrNull { it.id == userBookId }
                        if (capturedSessionGeneration != sessionGeneration ||
                            (current.session as? SessionState.Authenticated)?.user?.id != reader ||
                            (!allowWhenNotVisible && !current.isShowingUserBook(userBookId)) ||
                                entry?.userBook?.annotations != original.annotations) {
                            return@update current
                        }
                        current.copy(product = current.product.copy(library = current.product.library.copy(
                            notesLoadingIds = current.product.library.notesLoadingIds - userBookId,
                            entries = current.product.library.entries.map { row ->
                                if (row.id == userBookId) {
                                    row.copy(
                                        userBook = row.userBook.copy(
                                            annotations = annotations,
                                            notes = annotations.noteTexts(),
                                        ),
                                        notesLoadFailed = false,
                                    )
                                } else row
                            }
                        )))
                    }
                }
                .onFailure {
                    mutableState.update { current ->
                        val entry = current.product.library.entries.firstOrNull { it.id == userBookId }
                        if (capturedSessionGeneration != sessionGeneration ||
                            (current.session as? SessionState.Authenticated)?.user?.id != reader ||
                            (!allowWhenNotVisible && !current.isShowingUserBook(userBookId)) || entry?.userBook != original) return@update current
                        current.copy(product = current.product.copy(library = current.product.library.copy(
                            notesLoadingIds = current.product.library.notesLoadingIds - userBookId,
                            entries = current.product.library.entries.map { entry ->
                                if (entry.id == userBookId) entry.copy(notesLoadFailed = true) else entry
                            }
                        )))
                    }
                }
        }
    }

    /** Hydrates annotations before a ClubVault note editor is presented. */
    fun loadUserBookAnnotations(userBookId: String, force: Boolean = false) {
        val entry = mutableState.value.product.library.entries.firstOrNull { it.id == userBookId } ?: return
        if (!force && entry.userBook.annotations != null) return
        hydrateUserBook(userBookId, allowWhenNotVisible = true)
    }

    fun setNoteEditorDraftDirty(dirty: Boolean) {
        mutableState.update { current ->
            if (current.product.noteEditorDraftDirty == dirty) current
            else current.copy(product = current.product.copy(noteEditorDraftDirty = dirty))
        }
    }

    /** Loads concrete ClubBook targets for the personal note audience checklist. */
    fun loadAnnotationAudienceOptions(userBookId: String, force: Boolean = false) {
        val current = mutableState.value
        val entry = current.product.library.entries.firstOrNull { it.id == userBookId } ?: return
        if (current.product.clubs.isLoadingList && current.product.clubs.summaries.isEmpty()) return
        if (!force && userBookId in current.product.library.annotationAudienceLoadingIds) return
        if (!force && current.product.library.annotationAudienceOptions.containsKey(userBookId)) return

        val generation = (annotationAudienceLoadGenerations[userBookId] ?: 0L) + 1L
        annotationAudienceLoadGenerations[userBookId] = generation
        val capturedSessionGeneration = sessionGeneration
        mutableState.update { state ->
            state.copy(
                product = state.product.copy(
                    library = state.product.library.copy(
                        annotationAudienceLoadingIds = state.product.library.annotationAudienceLoadingIds + userBookId,
                    )
                )
            )
        }

        viewModelScope.launch {
            val summaries = mutableState.value.product.clubs.summaries.values.toList()
            val cachedSnapshots = mutableState.value.product.clubs.snapshots
            val found = mutableListOf<ClubBookAudienceOption>()
            val fetchedSnapshots = mutableMapOf<String, com.bookclub.app.core.product.ClubSnapshot>()
            var hadFailure = false

            for (summary in summaries) {
                val club = summary.club
                if (club.isRestricted || !club.isOpen || club.viewerMembership?.state != "active") continue
                val matchesSummary = summary.bookConnections.any { connection ->
                    connection.bookId == entry.book.id ||
                        (connection.externalId?.isNotBlank() == true &&
                            connection.externalId == entry.book.externalId)
                }
                if (!matchesSummary) continue

                val snapshot = cachedSnapshots[club.id] ?: runCatching {
                    productRepository.getClubSnapshot(club.id)
                }.onFailure { hadFailure = true }
                    .getOrNull()
                    ?.also { fetchedSnapshots[club.id] = it }
                    ?: continue
                val target = snapshot.books.firstOrNull { clubBook ->
                    clubBook.state == "available" &&
                        (clubBook.book.id == entry.book.id ||
                            (clubBook.book.source == entry.book.source &&
                                clubBook.book.externalId?.isNotBlank() == true &&
                                clubBook.book.externalId == entry.book.externalId))
                } ?: continue
                found += ClubBookAudienceOption(
                    clubId = club.id,
                    clubName = club.name,
                    clubBookId = target.id,
                    bookId = target.book.id,
                )
            }

            mutableState.update { state ->
                if (capturedSessionGeneration != sessionGeneration ||
                    annotationAudienceLoadGenerations[userBookId] != generation
                ) return@update state
                state.copy(
                    product = state.product.copy(
                        library = state.product.library.copy(
                            annotationAudienceOptions = state.product.library.annotationAudienceOptions +
                                (userBookId to found.sortedBy { it.clubName.lowercase() }),
                            annotationAudienceLoadingIds = state.product.library.annotationAudienceLoadingIds - userBookId,
                        ),
                        clubs = state.product.clubs.copy(
                            snapshots = state.product.clubs.snapshots + fetchedSnapshots,
                        ),
                    ),
                    reactions = state.reactions.copy(
                        audienceOptionsLoadedIds = state.reactions.audienceOptionsLoadedIds + userBookId,
                        audienceOptionsErrors = if (hadFailure) {
                            state.reactions.audienceOptionsErrors + (
                                userBookId to copy.text("reactionsLoadFailed", state.language)
                            )
                        } else {
                            state.reactions.audienceOptionsErrors - userBookId
                        },
                    ),
                )
            }
        }
    }

    fun closeDetail() {
        if (mutableState.value.detailRoute == AppRoute.CreateClub) {
            mutationIntents.abandon(clubCreateIntent())
        }
        mutableState.update { current ->
            val closing = current.detailRoute
            val popped = popDetail(current)
            // Invitations opens from Club settings; Back returns to the settings form that was kept alive.
            val reopenSettingsFor = (closing as? AppRoute.ClubInvitations)?.clubId
                ?.takeIf { it == settingsReturnClubId && current.product.clubs.settingsDraft?.clubId == it }
            settingsReturnClubId = null
            popped.copy(
                product = popped.product.copy(
                    badges = popped.product.badges.copy(selectedId = null),
                    sheet = reopenSettingsFor?.let { ProductSheet.ClubSettings(it) } ?: popped.product.sheet,
                ),
            )
        }
    }

    fun loadBadges(force: Boolean = false) {
        if (mutableState.value.session !is SessionState.Authenticated) return
        if (!force && mutableState.value.product.badges.state == BadgesLoadState.Loaded) return
        if (badgesLoadJob?.isActive == true) {
            if (!force) return
            badgesRefreshRequestedAfterCurrent = true
            return
        }
        val generation = ++badgesLoadGeneration
        val capturedSessionGeneration = sessionGeneration
        badgesLoadJob = viewModelScope.launch {
            mutableState.update { current ->
                val badges = current.product.badges
                current.copy(product = current.product.copy(badges = badges.copy(
                    state = if (badges.items.isEmpty()) BadgesLoadState.Loading else BadgesLoadState.Refreshing,
                    errorMessage = null,
                )))
            }
            try {
                val response = productRepository.getBadges()
                if (generation != badgesLoadGeneration || capturedSessionGeneration != sessionGeneration) return@launch
                val currentBadges = mutableState.value.product.badges
                val normalizedItems = mergeConfirmedBadgeSeenAt(response.items)
                // The server-owned seenAt value determines whether an earned badge is
                // pending. Every unseen earned badge is eligible on the first response;
                // the tracker only suppresses IDs already shown in this session.
                val unseenAwards = badgesAwardTracker.unseenAwards(normalizedItems)
                val queuedIds = currentBadges.awardQueue.mapTo(mutableSetOf()) { it.id }
                val queued = currentBadges.awardQueue + unseenAwards.filter { it.id !in queuedIds }
                val latestById = normalizedItems.associateBy { it.id }
                val awardQueue = queued.mapNotNull { queuedItem ->
                    val latest = latestById[queuedItem.id] ?: queuedItem
                    if (latest.seenAt != null && !badgesAwardTracker.isPresented(queuedItem.id)) null else latest
                }
                val shouldPresentNewAwards = unseenAwards.isNotEmpty() &&
                    currentBadges.awardQueue.isEmpty() && !badgeAwardDismissalInFlight
                retryPendingBadgeSeenAcknowledgements(normalizedItems, capturedSessionGeneration)
                mutableState.update { current ->
                    current.copy(product = current.product.copy(badges = current.product.badges.copy(
                        items = normalizedItems,
                        families = response.families,
                        state = BadgesLoadState.Loaded,
                        errorMessage = null,
                        selectedId = current.product.badges.selectedId
                            ?.takeIf { id -> normalizedItems.any { it.id == id } },
                        awardQueue = awardQueue,
                        isAwardPresented = if (awardQueue.isEmpty() && !badgeAwardDismissalInFlight) {
                            false
                        } else {
                            current.product.badges.isAwardPresented || shouldPresentNewAwards
                        },
                    )))
                }
                finishBadgesLoad()
            } catch (error: CancellationException) {
                throw error
            } catch (error: Throwable) {
                if (generation != badgesLoadGeneration || capturedSessionGeneration != sessionGeneration) return@launch
                mutableState.update { current ->
                    current.copy(product = current.product.copy(badges = current.product.badges.copy(
                        state = BadgesLoadState.Failed,
                        errorMessage = copy.text("badgesFailedBody", current.language),
                    )))
                }
                finishBadgesLoad()
            }
        }
    }

    private fun finishBadgesLoad() {
        if (badgesRefreshRequestedAfterCurrent) {
            badgesRefreshRequestedAfterCurrent = false
            badgesLoadJob = null
            loadBadges(force = true)
        } else {
            badgesLoadJob = null
        }
    }

    fun dismissBadgeAward() {
        val queue = mutableState.value.product.badges.awardQueue
        val visibleIDs = badgesAwardTracker.presentedIds(queue).ifEmpty {
            queue.firstOrNull()?.id?.let(::setOf) ?: emptySet()
        }
        dismissBadgeAward(ids = visibleIDs.toList())
    }

    /**
     * Closes the native award dialog for the IDs that were visible when dismissal
     * began. A badge earned while the dialog exits remains queued for its own dialog.
     */
    fun dismissBadgeAward(ids: List<String>?) {
        val current = mutableState.value.product.badges
        if (current.awardQueue.isEmpty()) {
            badgeAwardDismissalInFlight = false
            badgeAwardDismissalBatchIds.clear()
            mutableState.update { state ->
                state.copy(product = state.product.copy(badges = state.product.badges.copy(isAwardPresented = false)))
            }
            return
        }
        badgeAwardDismissalBatchIds.clear()
        val requestedIDs = ids?.toSet() ?: current.awardQueue.mapTo(mutableSetOf()) { it.id }
        badgeAwardDismissalBatchIds += current.awardQueue.map { it.id }.filter(requestedIDs::contains)
        current.awardQueue.filter { it.id in badgeAwardDismissalBatchIds }.forEach(::presentBadgeAward)
        if (badgeAwardDismissalBatchIds.isEmpty()) {
            mutableState.update { state ->
                state.copy(product = state.product.copy(badges = state.product.badges.copy(isAwardPresented = true)))
            }
            return
        }
        badgeAwardDismissalInFlight = true
        mutableState.update { current ->
            current.copy(product = current.product.copy(badges = current.product.badges.copy(
                isAwardPresented = false,
            )))
        }
    }

    fun advanceBadgeAward() {
        if (badgeAwardDismissalBatchIds.isEmpty()) {
            badgeAwardDismissalInFlight = false
            mutableState.update { current ->
                current.copy(product = current.product.copy(badges = current.product.badges.copy(isAwardPresented = false)))
            }
            return
        }
        val dismissed = badgeAwardDismissalBatchIds.toSet()
        mutableState.update { current ->
            val badges = current.product.badges
            val remaining = badges.awardQueue.filter { it.id !in dismissed }
            current.copy(product = current.product.copy(badges = badges.copy(
                awardQueue = remaining,
                isAwardPresented = remaining.isNotEmpty(),
            )))
        }
        badgeAwardDismissalBatchIds.clear()
        badgeAwardDismissalInFlight = false
    }

    /** Called by the native dialog after an award page is actually visible. */
    fun badgeAwardDidAppear(id: String) {
        mutableState.value.product.badges.awardQueue.firstOrNull { it.id == id }
            ?.let(::presentBadgeAward)
    }

    /** Called when the visible award is dismissed on Android's native dialog. */
    private fun presentBadgeAward(item: BadgeDefinition) {
        if (item.earnedAt == null || item.seenAt != null) return
        if (badgesAwardTracker.markPresented(item.id)) {
            startBadgeSeenAcknowledgement(item)
        }
    }

    private fun startBadgeSeenAcknowledgement(item: BadgeDefinition) {
        val id = item.id
        if (item.earnedAt == null || item.seenAt != null || badgeSeenAcknowledgementJobs[id] != null) return
        val intent = badgeSeenIntent(id)
        val mutationId = runCatching {
            if (mutationIntents.isExpired(intent)) {
                // This acknowledgement starts only after a fresh GET still reports
                // seenAt = null. Reconcile that authoritative projection explicitly,
                // then begin a new idempotency window instead of replaying an expired ID.
                mutationIntents.reconcileExpired(intent)
            } else {
                mutationIntents.idFor(intent)
            }
        }.getOrElse { return }
        pendingBadgeSeenMutationIds[id] = mutationId
        val requestSessionGeneration = sessionGeneration
        val job = viewModelScope.launch(start = CoroutineStart.LAZY) {
            try {
                val receipt = productRepository.markBadgeSeen(id, mutationId)
                check(receipt.id == id) { "markBadgeSeen returned a different badge" }
                if (requestSessionGeneration != sessionGeneration) return@launch
                // A fresh GET can win the race with this older POST response. Keep
                // the server-confirmed timestamp already published by that GET.
                if (mutableState.value.product.badges.items.firstOrNull { it.id == id }?.seenAt != null) {
                    pendingBadgeSeenMutationIds.remove(id)
                    mutationIntents.latest(intent)?.let { recovery ->
                        mutationIntents.mark(recovery, MutationPhase.Completed)
                    }
                    return@launch
                }
                confirmedBadgeSeenAt[id] = receipt.seenAt
                pendingBadgeSeenMutationIds.remove(id)
                mutationIntents.complete(intent)
                mutableState.update { current ->
                    current.copy(product = current.product.copy(badges = current.product.badges.copy(
                        items = current.product.badges.items.map { badge ->
                            if (badge.id == id) badge.copy(seenAt = receipt.seenAt) else badge
                        },
                        awardQueue = current.product.badges.awardQueue.map { badge ->
                            if (badge.id == id) badge.copy(seenAt = receipt.seenAt) else badge
                        },
                    )))
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Throwable) {
                if (requestSessionGeneration != sessionGeneration) return@launch
                if (!mutationIntents.hasAmbiguousOutcome(error)) {
                    // A server response or malformed receipt has a known outcome;
                    // retain the presentation suppression without replaying it.
                    pendingBadgeSeenMutationIds.remove(id)
                }
                mutationIntents.fail(intent, error)
            } finally {
                if (requestSessionGeneration == sessionGeneration &&
                    badgeSeenAcknowledgementJobs[id] === coroutineContext[Job]
                ) {
                    badgeSeenAcknowledgementJobs.remove(id)
                }
            }
        }
        badgeSeenAcknowledgementJobs[id] = job
        job.start()
    }

    private fun mergeConfirmedBadgeSeenAt(items: List<BadgeDefinition>): List<BadgeDefinition> {
        val normalizedItems = items.distinctBy { it.id }
        return normalizedItems.map { item ->
            if (item.seenAt != null) {
                confirmedBadgeSeenAt[item.id] = item.seenAt
                pendingBadgeSeenMutationIds.remove(item.id)
                mutationIntents.latest(badgeSeenIntent(item.id))?.let { recovery ->
                    mutationIntents.mark(recovery, MutationPhase.Completed)
                }
                badgeSeenAcknowledgementJobs[item.id]?.cancel()
                item
            } else {
                val intent = badgeSeenIntent(item.id)
                if (pendingBadgeSeenMutationIds[item.id] == null) {
                    mutationIntents.latest(intent)
                        ?.takeIf { it.phase == MutationPhase.Pending || it.phase == MutationPhase.Retryable }
                        ?.let { pendingBadgeSeenMutationIds[item.id] = it.mutationId }
                }
                confirmedBadgeSeenAt[item.id]?.let { item.copy(seenAt = it) } ?: item
            }
        }
    }

    private fun retryPendingBadgeSeenAcknowledgements(
        items: List<BadgeDefinition>,
        requestSessionGeneration: Long,
    ) {
        if (requestSessionGeneration != sessionGeneration) return
        items.filter { it.earnedAt != null && it.seenAt == null }
            .filter { pendingBadgeSeenMutationIds[it.id] != null }
            .forEach(::startBadgeSeenAcknowledgement)
    }

    fun onAuthenticatedMutationSucceeded(operation: OperationId) {
        if (mutableState.value.session !is SessionState.Authenticated) return
        if (operation.affectsBadges) loadBadges(force = true)
        if (operation.affectsStreak) {
            streakMonthCache.invalidate()
            loadStreak()
        }
    }

    /**
     * Loads reading stats (streak, tier, the reader's "today") and the visible month's calendar.
     * Both are best effort: a failure keeps what Home already shows and never surfaces an error.
     */
    fun loadStreak(month: java.time.LocalDate? = null) {
        if (mutableState.value.session !is SessionState.Authenticated) return
        val capturedSessionGeneration = sessionGeneration
        val cacheEpoch = streakMonthCache.epoch
        // Paging to a month already fetched is a pure state change: no request, no loading flag,
        // and stats (the frame tier, the streak) are untouched.
        val cached = month?.let { streakMonthCache[it] }
        if (month != null && cached != null) {
            if (!(streakJobRefreshesStats && streakLoadJob?.isActive == true)) {
                streakLoadGeneration++
                streakLoadJob?.cancel()
            }
            mutableState.update { current ->
                val streak = current.product.streak
                current.copy(product = current.product.copy(streak = streak.copy(
                    visibleMonth = month,
                    paged = month != streakMonthStart(streak.stats?.asOfDate),
                    days = cached,
                    monthFailed = false,
                    isLoadingCalendar = false,
                )))
            }
            return
        }
        val generation = ++streakLoadGeneration
        streakLoadJob?.cancel()
        streakJobRefreshesStats = month == null
        streakLoadJob = viewModelScope.launch {
            val previous = mutableState.value.product.streak
            val previousCurrentMonth = streakMonthStart(previous.stats?.asOfDate)
            if (month != null) {
                mutableState.update { current ->
                    current.copy(product = current.product.copy(streak = current.product.streak.copy(
                        isLoadingCalendar = true,
                        visibleMonth = month,
                        paged = month != previousCurrentMonth,
                        monthFailed = if (month != current.product.streak.visibleMonth) false else current.product.streak.monthFailed,
                    )))
                }
            } else if (previous.visibleMonth == null || previous.hasLoadFailure) {
                // A revalidation of a month already on screen stays silent (stale-while-revalidate);
                // only a first load or a retry shows the pending state.
                mutableState.update { current ->
                    current.copy(product = current.product.copy(streak = current.product.streak.copy(isLoadingCalendar = true)))
                }
            }
            // Explicit month paging fetches only the calendar (like iOS loadMonth), so a stats-only
            // failure cannot mark a successfully loaded month unavailable.
            val statsFetched = month == null
            val stats = if (statsFetched) sessionRunCatching { productRepository.getReadingStats() }.getOrNull() else null
            val currentMonth = streakMonthStart(stats?.asOfDate ?: previous.stats?.asOfDate)
            // Resolve against the latest state: the reader may have paged (to a cached month) while stats loaded.
            val monthWhenResolved = mutableState.value.product.streak.visibleMonth
            val (visibleMonth, paged) = resolveStreakMonth(month, mutableState.value.product.streak, currentMonth)
            val calendar = sessionRunCatching {
                productRepository.getReadingCalendar(
                    from = visibleMonth,
                    to = visibleMonth.plusMonths(1).minusDays(1),
                )
            }.getOrNull()
            if (generation != streakLoadGeneration || capturedSessionGeneration != sessionGeneration) return@launch
            val days = calendar?.days?.associateBy { it.date }
            if (days != null) streakMonthCache.put(visibleMonth, days, cacheEpoch)
            mutableState.update { current ->
                // The reader paged (to a cached month) while this refresh awaited its calendar:
                // keep their month; only the stats half of the refresh applies (like iOS loadMonth).
                if (month == null && current.product.streak.visibleMonth != monthWhenResolved) {
                    return@update current.copy(product = current.product.copy(
                        streak = current.product.streak.withStatsOnlyResult(stats, statsFetched),
                    ))
                }
                current.copy(product = current.product.copy(streak = current.product.streak.withCalendarResult(
                    stats = stats,
                    previousMonth = mutableState.value.product.streak.visibleMonth,
                    visibleMonth = visibleMonth,
                    paged = paged,
                    calendar = days,
                    statsFetched = statsFetched,
                )))
            }
        }
    }

    /** Retry after a failed load: an unpinned reload, like iOS retry(), so the profile month still wins. */
    fun retryStreak() = loadStreak()

    fun showStreakMonth(offset: Int) {
        val streak = mutableState.value.product.streak
        val current = streak.visibleMonth ?: return
        val target = current.plusMonths(offset.toLong())
        // Paging forward past the reader's current month has nothing to show.
        if (target.isAfter(streakMonthStart(streak.stats?.asOfDate))) return
        loadStreak(target)
    }

    fun selectBadge(id: String) {
        mutableState.update { current ->
            val badges = current.product.badges
            if (badges.items.none { it.id == id }) current
            else current.copy(product = current.product.copy(badges = badges.copy(
                selectedId = if (badges.selectedId == id) null else id,
            )))
        }
    }

    fun closeBadgesDetail() {
        mutableState.update { current -> current.copy(product = current.product.copy(badges = current.product.badges.copy(selectedId = null))) }
    }

    fun showSheet(sheet: ProductSheet) {
        val presentedSheet = mutableState.value.product.sheet
        if (presentedSheet is ProductSheet.ClubBookPicker && sheet !is ProductSheet.ClubBookPicker) {
            abandonBookPickerMutation()
        }
        val replacesBookManagement = presentedSheet is ProductSheet.ClubBookManagement &&
            sheet is ProductSheet.ClubBookManagement &&
            presentedSheet.clubId == sheet.clubId && presentedSheet.clubBookId == sheet.clubBookId
        if (replacesBookManagement) {
            mutationIntents.abandon(
                clubBookMutationIntent(
                    presentedSheet.clubId,
                    presentedSheet.clubBookId,
                    presentedSheet.intent,
                )
            )
        }
        mutableState.update { current ->
            if (current.product.sheet == sheet) return@update current
            val clubs = when (sheet) {
                is ProductSheet.ClubBookPicker -> current.product.clubs.resetBookPicker()
                is ProductSheet.ClubInvite -> current.product.clubs.copy(
                    issuedInvitations = current.product.clubs.issuedInvitations - sheet.clubId,
                )
                ProductSheet.EnterClub -> current.product.clubs.copy(
                    invitationToken = "",
                    invitationIsInbound = false,
                    invitationIntentId = current.product.clubs.invitationIntentId + 1L,
                    invitationError = null,
                )
                is ProductSheet.SafetyReport -> current.product.clubs.copy(
                    safetyReportIsSubmitting = false,
                    safetyReportError = null,
                    safetyReportReceipt = null,
                    safetyReportPresentationId = sheet.presentationId,
                )
                else -> current.product.clubs
            }.copy(mutationMessage = null, mutationFailed = false, mutationErrorCode = null)
            val previousSettingsClubId = current.product.clubs.settingsDraft?.clubId
                ?: (current.product.sheet as? ProductSheet.ClubSettings)?.clubId
            val changesSettingsIdentity = sheet is ProductSheet.ClubSettings &&
                previousSettingsClubId != null && previousSettingsClubId != sheet.clubId
            val clubsWithSettingsDraft = if (sheet is ProductSheet.ClubSettings) {
                val existingDraft = clubs.settingsDraft
                val nextDraft = if (existingDraft?.clubId == sheet.clubId) {
                    existingDraft
                } else {
                    current.product.clubs.snapshots[sheet.clubId]?.club?.toSettingsDraft()
                }
                val retiredClubId = previousSettingsClubId?.takeUnless { it == sheet.clubId }
                clubs.copy(
                    settingsDraft = nextDraft,
                    settingsImageReferences = retiredClubId?.let {
                        clubs.settingsImageReferences - it
                    } ?: clubs.settingsImageReferences,
                    imageErrors = retiredClubId?.let {
                        clubs.imageErrors - it
                    } ?: clubs.imageErrors,
                )
            } else {
                clubs
            }
            current.copy(
                product = current.product.copy(
                    clubs = clubsWithSettingsDraft,
                    sheet = sheet,
                    noteEditorDraftDirty = false,
                    sheetBackStack = if (replacesBookManagement) {
                        current.product.sheetBackStack
                    } else if (changesSettingsIdentity) {
                        emptyList()
                    } else current.product.sheet?.let {
                        current.product.sheetBackStack + it
                    } ?: emptyList(),
                )
            )
        }
    }

    /** Abandons a pending settings-to-Invitations journey: the kept draft would otherwise leak into the next settings sheet. */
    private fun discardSettingsReturn() {
        val clubId = settingsReturnClubId ?: return
        settingsReturnClubId = null
        mutableState.update { current ->
            val clubs = current.product.clubs
            if (current.product.sheet is ProductSheet.ClubSettings) return@update current
            current.copy(
                product = current.product.copy(
                    clubs = clubs.copy(
                        settingsDraft = clubs.settingsDraft?.takeIf { it.clubId != clubId },
                        settingsImageReferences = clubs.settingsImageReferences - clubId,
                        imageErrors = clubs.imageErrors - clubId,
                    ),
                ),
            )
        }
    }

    /** Closes Club settings to open a related screen while keeping unsaved edits for when it reopens. */
    fun dismissSheetKeepingSettingsDraft() {
        val before = mutableState.value.product.clubs
        val draft = before.settingsDraft
        val staged = draft?.let { before.settingsImageReferences[it.clubId] }
        val stagedError = draft?.let { before.imageErrors[it.clubId] }
        dismissSheet()
        if (draft == null) return
        settingsReturnClubId = draft.clubId
        mutableState.update { current ->
            val clubs = current.product.clubs
            current.copy(
                product = current.product.copy(
                    clubs = clubs.copy(
                        settingsDraft = draft,
                        settingsImageReferences = if (draft.clubId in before.settingsImageReferences) {
                            clubs.settingsImageReferences + (draft.clubId to staged)
                        } else {
                            clubs.settingsImageReferences
                        },
                        imageErrors = stagedError?.let { clubs.imageErrors + (draft.clubId to it) } ?: clubs.imageErrors,
                    ),
                ),
            )
        }
    }

    fun dismissSheet() {
        clubBookSearchGeneration += 1L
        clubBookSearchJob?.cancel()
        clubBookSearchGate.cancel()
        authorSearchGeneration += 1L
        authorSearchJob?.cancel()
        val beforeDismissal = mutableState.value
        abandonMutationForSheet(beforeDismissal.product.sheet, beforeDismissal.product.clubs)
        mutableState.update { current ->
            val sheet = current.product.sheet
            var clubs = current.product.clubs.resetBookPicker().copy(
                mutationMessage = null,
                mutationFailed = false,
                mutationErrorCode = null,
            )
            clubs = when (sheet) {
                is ProductSheet.ClubInvite -> clubs.copy(
                    issuedInvitations = clubs.issuedInvitations - sheet.clubId,
                )
                is ProductSheet.ClubSettings -> clubs.copy(
                    settingsDraft = null,
                    settingsImageReferences = clubs.settingsImageReferences - sheet.clubId,
                    imageErrors = clubs.imageErrors - sheet.clubId,
                )
                ProductSheet.EnterClub -> clubs.copy(
                    invitationToken = "",
                    invitationIsInbound = false,
                    invitationError = null,
                )
                is ProductSheet.SafetyReport -> clubs.copy(
                    safetyReportIsSubmitting = false,
                    safetyReportError = null,
                    safetyReportReceipt = null,
                )
                else -> clubs
            }
            val account = when (sheet) {
                ProductSheet.EditName -> current.product.account.copy(
                    isEditingName = false,
                    draftName = "",
                    profileError = null,
                )
                ProductSheet.ChangePassword -> current.product.account.copy(
                    isChangingPassword = false,
                    resetMessage = null,
                    resetFailed = false,
                )
                ProductSheet.DeleteAccount -> current.product.account.copy(
                    isConfirmingDelete = false,
                    deletePassword = "",
                    deleteError = null,
                )
                else -> current.product.account
            }
            val previous = current.product.sheetBackStack.lastOrNull()
            current.copy(
                product = current.product.copy(
                    account = account,
                    clubs = clubs,
                    sheet = previous,
                    noteEditorDraftDirty = false,
                    sheetBackStack = if (previous == null) emptyList()
                    else current.product.sheetBackStack.dropLast(1),
                )
            )
        }
        presentQueuedInvitationIfPossible()
    }

    fun reportSafetyConcern(target: SafetyReportTarget) {
        mutableState.update { current ->
            val presentationId = current.product.clubs.safetyReportPresentationId + 1L
            current.copy(
                product = current.product.copy(
                    clubs = current.product.clubs.copy(
                        safetyReportIsSubmitting = false,
                        safetyReportError = null,
                        safetyReportReceipt = null,
                        safetyReportPresentationId = presentationId,
                    ),
                    sheet = ProductSheet.SafetyReport(target, presentationId),
                    sheetBackStack = emptyList(),
                )
            )
        }
    }

    fun clearSafetyReportError() {
        updateClubsState { it.copy(safetyReportError = null) }
    }

    fun submitSafetyReport(
        target: SafetyReportTarget,
        presentationId: Long,
        reason: SafetyReportReason,
        explanation: String?,
        mutationId: String,
    ) {
        val currentSheet = mutableState.value.product.sheet
        if (currentSheet !is ProductSheet.SafetyReport ||
            currentSheet.target != target ||
            currentSheet.presentationId != presentationId ||
            mutableState.value.product.clubs.safetyReportIsSubmitting ||
            mutableState.value.product.clubs.safetyReportReceipt != null
        ) return
        updateClubsState {
            it.copy(safetyReportIsSubmitting = true, safetyReportError = null)
        }
        val capturedSessionGeneration = sessionGeneration
        viewModelScope.launch {
            try {
                val receipt = productRepository.submitSafetyReport(
                    target = target,
                    reason = reason,
                    explanation = explanation?.trim()?.takeIf(String::isNotEmpty),
                    mutationId = mutationId,
                )
                mutableState.update { current ->
                    val sheet = current.product.sheet
                    if (sessionGeneration != capturedSessionGeneration ||
                        sheet !is ProductSheet.SafetyReport ||
                        sheet.target != target || sheet.presentationId != presentationId
                    ) return@update current
                    current.copy(
                        product = current.product.copy(
                            clubs = current.product.clubs.copy(
                                safetyReportIsSubmitting = false,
                                safetyReportError = null,
                                safetyReportReceipt = receipt,
                            )
                        )
                    )
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Throwable) {
                mutableState.update { current ->
                    val sheet = current.product.sheet
                    if (sessionGeneration != capturedSessionGeneration ||
                        sheet !is ProductSheet.SafetyReport ||
                        sheet.target != target || sheet.presentationId != presentationId
                    ) return@update current
                    current.copy(
                        product = current.product.copy(
                            clubs = current.product.clubs.copy(
                                safetyReportIsSubmitting = false,
                                safetyReportError = safetyReportErrorMessage(
                                    error,
                                    mutableState.value.language,
                                    copy,
                                ),
                            )
                        )
                    )
                }
            }
        }
    }

    fun dismissInvitationSheet(expectedIntentId: Long) {
        if (mutableState.value.product.clubs.invitationIntentId != expectedIntentId) return
        dismissSheet()
    }

    private fun closeAllSheets() {
        clubBookSearchGeneration += 1L
        clubBookSearchJob?.cancel()
        clubBookSearchGate.cancel()
        authorSearchGeneration += 1L
        authorSearchJob?.cancel()
        mutableState.update { current ->
            current.copy(
                product = current.product.copy(
                    clubs = current.product.clubs.resetBookPicker().copy(
                        mutationMessage = null,
                        mutationFailed = false,
                        mutationErrorCode = null,
                    ),
                    sheet = null,
                    sheetBackStack = emptyList(),
                )
            )
        }
        presentQueuedInvitationIfPossible()
    }

    private fun abandonMutationForSheet(sheet: ProductSheet?, clubs: ClubsUiState) {
        when (sheet) {
            ProductSheet.EnterClub -> clubs.invitationToken.takeIf(String::isNotBlank)?.let {
                mutationIntents.abandon(invitationAcceptIntent(it))
                invitationAuthenticationHandoffs.remove(it)
            }
            is ProductSheet.ClubInvite -> mutationIntents.abandon(invitationIssueIntent(sheet.clubId))
            is ProductSheet.InvitationRevoke -> mutationIntents.abandon(
                invitationRevokeIntent(sheet.clubId, sheet.invitationId)
            )
            is ProductSheet.ClubLifecycle -> mutationIntents.abandon(
                clubLifecycleIntent(sheet.clubId, sheet.action == "reopen")
            )
            is ProductSheet.ClubLeave -> mutationIntents.abandon(clubLeaveIntent(sheet.clubId))
            is ProductSheet.ClubBookManagement -> mutationIntents.abandon(
                clubBookMutationIntent(sheet.clubId, sheet.clubBookId, sheet.intent)
            )
            is ProductSheet.ClubReadingWithdrawal -> mutationIntents.abandon(
                clubReadingWithdrawalIntent(sheet.clubId, sheet.readingId)
            )
            is ProductSheet.TransferConfirmation -> mutationIntents.abandon(
                clubTransferIntent(sheet.clubId, sheet.candidateMembershipId)
            )
            is ProductSheet.ClubBookPicker -> abandonBookPickerMutation()
            else -> Unit
        }
    }

    private fun abandonBookPickerMutation() {
        bookPickerMutationGeneration += 1L
        bookPickerMutationIntent?.let(mutationIntents::abandon)
        bookPickerMutationIntent = null
    }

    fun clearToast() {
        mutableState.update { current ->
            current.copy(product = current.product.copy(toast = null))
        }
    }

    fun clearAcceptedClubFeedback() {
        mutableState.update { current ->
            current.copy(
                product = current.product.copy(
                    clubs = current.product.clubs.copy(acceptedFeedbackClubId = null),
                ),
            )
        }
    }

    fun dismissFinishCelebration() {
        mutableState.update { current ->
            current.copy(
                product = current.product.copy(finishCelebrationBookId = null)
            )
        }
    }

    fun loadProduct(force: Boolean = false) {
        if (!force && productHasLoaded) return
        if (productLoadJob?.isActive == true) {
            if (!force) return
            productLoadJob?.cancel()
        }
        val generation = ++productLoadGeneration
        val capturedSessionGeneration = sessionGeneration
        productLoadJob = viewModelScope.launch {
            val initial = !productHasLoaded
            mutableState.update { current ->
                current.copy(
                    product = current.product.copy(
                        library = current.product.library.copy(
                            isInitialLoad = initial,
                            isLoading = true,
                        ),
                        clubs = current.product.clubs.copy(isLoadingList = true),
                    )
                )
            }

            supervisorScope {
                val books = async { sessionRunCatching { productRepository.listUserBooks() } }
                val records = async { sessionRunCatching { productRepository.listReadingRecords() } }
                val clubs = async { sessionRunCatching { productRepository.listClubSummaries() } }
                val bookResult = books.await()
                val recordResult = records.await()
                val clubResult = clubs.await()

                if (generation == productLoadGeneration && capturedSessionGeneration == sessionGeneration) {
                    mutableState.update { current ->
                        val old = current.product.library
                        val librarySucceeded = bookResult.isSuccess && recordResult.isSuccess
                        val entries = if (librarySucceeded) {
                            preserveHydratedNotes(
                                joinLibrary(bookResult.getOrThrow(), recordResult.getOrThrow()),
                                old.entries,
                            )
                        } else {
                            old.entries
                        }
                        val nextFilter = if (initial && librarySucceeded) {
                            resolveInitialLibraryFilter(old.filter, entries)
                        } else {
                            old.filter
                        }
                        val clubProjection = clubResult.getOrNull()
                        val fetchedIds = clubProjection?.mapTo(mutableSetOf()) { it.club.id }.orEmpty()
                        val retiredDepartures = current.product.clubs.departedClubIds.filterTo(mutableSetOf()) { id ->
                            id !in fetchedIds && generation > (clubRemovalGenerations[id] ?: Long.MAX_VALUE)
                        }
                        retiredDepartures.forEach(clubRemovalGenerations::remove)
                        val departed = current.product.clubs.departedClubIds - retiredDepartures
                        val visibleSummaries = clubProjection?.filterNot { it.club.id in departed }
                        val visibleClubs = visibleSummaries?.map(ClubSummary::club)
                        val restrictedClubIds = visibleSummaries
                            ?.filter { it.club.isRestricted }
                            ?.mapTo(mutableSetOf(), { it.club.id })
                            .orEmpty()
                        current.copy(
                            product = current.product.copy(
                                library = old.copy(
                                    entries = entries,
                                    clubs = visibleClubs ?: old.clubs,
                                    isInitialLoad = false,
                                    isLoading = false,
                                    libraryLoadFailed = !librarySucceeded,
                                    clubsLoadFailed = clubResult.isFailure,
                                    filter = nextFilter,
                                    pendingCompletionCorrectionIds = pendingCompletionCorrectionBookIds(),
                                ),
                                clubs = current.product.clubs.copy(
                                    summaries = visibleSummaries?.associateBy { it.club.id }
                                        ?: current.product.clubs.summaries,
                                    settingsImageReferences = current.product.clubs.settingsImageReferences
                                        .filterKeys { it !in restrictedClubIds },
                                    isLoadingList = false,
                                    listError = if (clubResult.isFailure) {
                                        copy.text("clubsLoadFailed", current.language)
                                    } else null,
                                    departedClubIds = departed,
                                ),
                            )
                        )
                    }
                    productHasLoaded = productHasLoaded ||
                        (bookResult.isSuccess && recordResult.isSuccess && clubResult.isSuccess)
                    clubResult.getOrNull()
                        ?.map(ClubSummary::club)
                        ?.filterNot { it.id in mutableState.value.product.clubs.departedClubIds }
                        ?.forEach { loadPastReadReviews(it.id) }
                    val visibleBook = (mutableState.value.detailRoute as? AppRoute.PersonalBook)?.userBookId
                        ?.let { id -> mutableState.value.product.library.entries.firstOrNull { it.id == id } }
                    if (visibleBook != null && !visibleBook.notesLoadFailed) {
                        hydrateUserBook(visibleBook.id)
                    }
                }
            }
        }
    }

    fun selectLibraryFilter(filter: LibraryFilter) {
        mutableState.update { current ->
            current.copy(
                product = current.product.copy(
                    library = current.product.library.copy(filter = filter)
                )
            )
        }
    }

    fun setLibraryGrid(showsGrid: Boolean) {
        mutableState.update { current ->
            current.copy(
                product = current.product.copy(
                    library = current.product.library.copy(showsGrid = showsGrid)
                )
            )
        }
    }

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

    fun updateBookPage(userBookId: String, page: Int, finish: Boolean, readAt: PartialDate? = null) {
        val entry = mutableState.value.product.library.entries.firstOrNull { it.id == userBookId } ?: return
        if (userBookId in mutableState.value.product.library.mutatingIds) return
        val bounded = page.coerceIn(0, entry.pageCount.coerceAtLeast(0))
        val createIntent = readingCreateIntent(userBookId)
        var progressIntent: MutationIntent? = null
        var transitionIntent: MutationIntent? = null
        setLibraryMutation(userBookId, true)
        viewModelScope.launch {
            var createAccepted = false
            var progressAccepted: ReadingRecord? = null
            var transitionStarted = false
            try {
                val startingRecord = entry.currentRecord?.takeIf {
                    it.readingStatus in setOf(ReadingStatus.Reading, ReadingStatus.Paused, ReadingStatus.Unknown)
                } ?: productRepository.createReadingRecord(
                    userBookId,
                    mutationIntents.idFor(createIntent),
                ).also {
                    createAccepted = true
                    mutationIntents.complete(createIntent)
                    // Keep the first phase locally visible before the progress phase. A
                    // response-less progress request can now be retried against the same
                    // server record instead of creating another reading history row.
                    applyReadingRecord(it)
                    refreshClubProjectionsAfterLibraryMutation(userBookId)
                }
                progressIntent = readingProgressIntent(startingRecord.id, bounded, readAt)
                val progressed = productRepository.recordProgress(
                    startingRecord.id,
                    bounded,
                    mutationIntents.idFor(progressIntent),
                    readAt,
                )
                // Retire the progress intent as soon as its response is accepted. If the
                // optional Complete phase fails, a retry must continue from this confirmed
                // page rather than replaying a command that already landed.
                progressAccepted = progressed
                mutationIntents.complete(progressIntent)
                applyReadingRecord(progressed)
                refreshClubProjectionsAfterLibraryMutation(userBookId)

                var updated = progressed
                if (finish && updated.readingStatus != ReadingStatus.Completed) {
                    transitionIntent = readingTransitionIntent(updated.id, ReadingTransition.Complete.name)
                    val transitionMutationId = mutationIntents.idFor(transitionIntent)
                    transitionStarted = true
                    updated = productRepository.transitionReading(
                        updated.id,
                        ReadingTransition.Complete,
                        transitionMutationId,
                    )
                    mutationIntents.complete(transitionIntent)
                    applyReadingRecord(updated)
                    refreshClubProjectionsAfterLibraryMutation(userBookId)
                }

                mutableState.update { current ->
                    current.copy(
                        product = current.product.copy(
                            library = current.product.library.copy(
                                mutatingIds = current.product.library.mutatingIds - userBookId,
                                operationErrors = current.product.library.operationErrors - userBookId,
                            ),
                            sheet = null,
                            sheetBackStack = emptyList(),
                            toast = if (!finish || current.detailRoute is AppRoute.ClubBook) {
                                copy.text("savedToast", current.language)
                            } else current.product.toast,
                            finishCelebrationBookId = if (finish && current.detailRoute !is AppRoute.ClubBook) {
                                userBookId
                            } else current.product.finishCelebrationBookId,
                        )
                    )
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Throwable) {
                // A confirmed phase must remain complete in the journal. In particular,
                // Complete can fail after page progress succeeded; the saved page and its
                // Club refresh are still durable and must not be retried as one transaction.
                if (!createAccepted && progressAccepted == null) {
                    mutationIntents.fail(createIntent, error)
                }
                if (progressAccepted == null) {
                    progressIntent?.let { mutationIntents.fail(it, error) }
                }
                if (transitionStarted) {
                    transitionIntent?.let { mutationIntents.fail(it, error) }
                }
                setLibraryError(userBookId, error, "bookUpdateFailed")
                // iOS closes BookPageSheet after the save task completes, then shows
                // the recoverable error on the presenting book/home/vault surface.
                mutableState.update { current ->
                    val presented = current.product.sheet
                    if (presented is ProductSheet.Page && presented.userBookId == userBookId) {
                        current.copy(
                            product = current.product.copy(
                                sheet = null,
                                sheetBackStack = emptyList(),
                            )
                        )
                    } else {
                        current
                    }
                }
            }
        }
    }

    /**
     * Logs reading for a tapped streak day. Today omits `readAt`; a past day sends its local date.
     * Reuses the progress intent journal, so a retry of the same page and day replays the same
     * clientMutationId. Resolves with the API's activity-day verdict, then refreshes the streak.
     */
    fun logStreakDay(
        userBookId: String,
        page: Int,
        readAt: PartialDate?,
        onResult: (Result<ActivityDayReason?>) -> Unit,
    ) {
        val entry = mutableState.value.product.library.entries.firstOrNull { it.id == userBookId }
        val record = entry?.currentRecord?.takeIf { it.readingStatus == ReadingStatus.Reading }
        if (record == null || userBookId in mutableState.value.product.library.mutatingIds) {
            onResult(Result.failure(IllegalStateException("The book cannot take progress right now")))
            return
        }
        val intent = readingProgressIntent(record.id, page, readAt)
        setLibraryMutation(userBookId, true)
        viewModelScope.launch {
            try {
                val progressed = productRepository.recordProgress(
                    record.id, page, mutationIntents.idFor(intent), readAt,
                    // The sheet already gated the day against the profile-local today.
                    today = maxOf(readAt?.date ?: java.time.LocalDate.MIN, com.bookclub.app.core.product.PartialDate.todayLocal()),
                )
                mutationIntents.complete(intent)
                applyReadingRecord(progressed, refreshStreak = false)
                finishLibraryMutation(userBookId, null)
                // Streak refresh comes from onAuthenticatedMutationSucceeded (affectsStreak).
                onResult(Result.success(progressed.activityDayVerdict))
            } catch (error: CancellationException) {
                throw error
            } catch (error: Throwable) {
                mutationIntents.fail(intent, error)
                // Nothing was accepted: clear the mutating state only, no club reconciliation.
                setLibraryMutation(userBookId, false)
                onResult(Result.failure(error))
            }
        }
    }

    fun startOrResumeReading(userBookId: String) {
        val entry = mutableState.value.product.library.entries.firstOrNull { it.id == userBookId } ?: return
        if (userBookId in mutableState.value.product.library.mutatingIds) return
        // A correction whose DELETE already landed must finish its page-zero replacement.
        // Starting a fresh pass here would create a second mutation identity and strand the
        // original Undo action.
        if (recoverableCompletionCorrection(userBookId) != null) {
            correctCompletion(userBookId)
            return
        }
        val createIntent = readingCreateIntent(userBookId)
        val transitionIntent = entry.currentRecord?.let { record ->
            if (entry.status == ReadingStatus.Paused) {
                readingTransitionIntent(record.id, ReadingTransition.Resume.name)
            } else null
        }
        val mutationId = when (entry.status) {
            ReadingStatus.Reading -> null
            ReadingStatus.Paused -> transitionIntent?.let(::mutationIdOrNull) ?: return
            else -> mutationIdOrNull(createIntent) ?: return
        }
        setLibraryMutation(userBookId, true)
        viewModelScope.launch {
            sessionRunCatching {
                when (entry.status) {
                    ReadingStatus.Reading -> entry.currentRecord
                    ReadingStatus.Paused -> productRepository.transitionReading(
                        entry.currentRecord!!.id,
                        ReadingTransition.Resume,
                        requireNotNull(mutationId),
                    )
                    else -> productRepository.createReadingRecord(
                        userBookId,
                        requireNotNull(mutationId),
                    )
                }
            }.onSuccess { record ->
                if (entry.status == ReadingStatus.Paused) {
                    transitionIntent?.let(mutationIntents::complete)
                } else if (record != null) {
                    mutationIntents.complete(createIntent)
                }
                record?.let(::applyReadingRecord)
                finishLibraryMutation(userBookId, copy.text("savedToast", mutableState.value.language))
            }.onFailure { error ->
                mutationIntents.fail(createIntent, error)
                transitionIntent?.let { mutationIntents.fail(it, error) }
                setLibraryError(userBookId, error, "bookUpdateFailed")
            }
        }
    }

    fun transitionReading(userBookId: String, transition: ReadingTransition) {
        val record = mutableState.value.product.library.entries
            .firstOrNull { it.id == userBookId }
            ?.currentRecord ?: return
        if (userBookId in mutableState.value.product.library.mutatingIds) return
        val intent = readingTransitionIntent(record.id, transition.name)
        val mutationId = mutationIdOrNull(intent) ?: return
        setLibraryMutation(userBookId, true)
        viewModelScope.launch {
            sessionRunCatching { productRepository.transitionReading(record.id, transition, mutationId) }
                .onSuccess {
                    mutationIntents.complete(intent)
                    applyReadingRecord(it, removeRecordId = if (transition == ReadingTransition.Reset) record.id else null)
                    if (transition == ReadingTransition.Complete) {
                        refreshClubProjectionsAfterLibraryMutation(userBookId)
                        mutableState.update { current ->
                            val library = current.product.library
                            current.copy(
                                product = current.product.copy(
                                    library = library.copy(
                                        mutatingIds = library.mutatingIds - userBookId,
                                        operationErrors = library.operationErrors - userBookId,
                                    ),
                                    finishCelebrationBookId = userBookId,
                                )
                            )
                        }
                    } else {
                        finishLibraryMutation(userBookId, copy.text("savedToast", mutableState.value.language))
                    }
                }
                .onFailure { error ->
                    mutationIntents.fail(intent, error)
                    setLibraryError(userBookId, error, "bookUpdateFailed")
                }
        }
    }

    fun correctCompletion(userBookId: String) {
        if (userBookId in mutableState.value.product.library.mutatingIds) return
        val recovered = pendingCompletionCorrections[userBookId]
            ?: recoverableCompletionCorrection(userBookId)
        if (recovered != null) {
            runCompletionCorrection(requireNotNull(recovered))
            return
        }
        val entry = mutableState.value.product.library.entries.firstOrNull { it.id == userBookId } ?: return
        val record = entry.currentRecord?.takeIf { it.readingStatus == ReadingStatus.Completed } ?: return
        beginCompletionCorrection(userBookId, record.id)?.let(::runCompletionCorrection)
    }

    private fun beginCompletionCorrection(
        userBookId: String,
        oldRecordId: String,
    ): PendingCompletionCorrection? {
        val deletionIntent = readingCorrectionDeleteIntent(userBookId, oldRecordId)
        val replacementIntent = readingCorrectionCreateIntent(userBookId, oldRecordId)
        val existingDeletion = mutationIntents.latest(deletionIntent)
        // Persist the replacement before DELETE so process death between phases still
        // carries the old record identity needed to resume the create safely.
        val replacementMutationId = mutationIdOrNull(replacementIntent) ?: return null
        val deletionCompleted = existingDeletion?.phase == MutationPhase.Completed
        val deletionMutationId = if (deletionCompleted) {
            existingDeletion.mutationId
        } else {
            mutationIdOrNull(deletionIntent) ?: return null
        }
        return PendingCompletionCorrection(
            userBookId = userBookId,
            oldRecordId = oldRecordId,
            deletionIntent = deletionIntent,
            replacementIntent = replacementIntent,
            deletionCompleted = deletionCompleted,
        ).also {
            check(replacementMutationId.isNotBlank() && deletionMutationId.isNotBlank())
        }
    }

    private fun recoverableCompletionCorrection(
        userBookId: String,
    ): PendingCompletionCorrection? {
        val replacement = mutationIntents.allIntents()
            .asReversed()
            .firstOrNull {
                it.operation == "reading.correction.create" &&
                    it.target == userBookId &&
                    !it.payload.isNullOrBlank()
            } ?: return null
        if (replacement.phase !in setOf(MutationPhase.Pending, MutationPhase.Retryable, MutationPhase.Expired)) {
            return null
        }
        val oldRecordId = replacement.payload ?: return null
        val deletionIntent = readingCorrectionDeleteIntent(userBookId, oldRecordId)
        val deletion = mutationIntents.latest(deletionIntent) ?: return null
        if (deletion.phase !in setOf(
                MutationPhase.Pending,
                MutationPhase.Retryable,
                MutationPhase.Completed,
                MutationPhase.Expired,
            )
        ) {
            return null
        }
        return PendingCompletionCorrection(
            userBookId = userBookId,
            oldRecordId = oldRecordId,
            deletionIntent = deletionIntent,
            replacementIntent = readingCorrectionCreateIntent(userBookId, oldRecordId),
            deletionCompleted = deletion.phase == MutationPhase.Completed,
        )
    }

    private fun runCompletionCorrection(pending: PendingCompletionCorrection) {
        pendingCompletionCorrections[pending.userBookId] = pending
        setLibraryMutation(pending.userBookId, true)
        viewModelScope.launch {
            var deletionCompleted = pending.deletionCompleted
            sessionRunCatching {
                if (!deletionCompleted) {
                    productRepository.deleteReadingRecord(
                        pending.oldRecordId,
                        mutationIntents.idFor(pending.deletionIntent),
                    )
                    mutationIntents.complete(pending.deletionIntent)
                    deletionCompleted = true
                    pendingCompletionCorrections[pending.userBookId] = pending.copy(deletionCompleted = true)
                    removeReadingRecordLocally(pending.userBookId, pending.oldRecordId)
                    // DELETE is its own accepted personal mutation. If replacement
                    // creation later fails, the Club projection still needs the same
                    // post-accept refresh and the deletion must remain durable.
                    refreshClubProjectionsAfterLibraryMutation(pending.userBookId)
                }
                productRepository.createReadingRecord(
                    pending.userBookId,
                    mutationIntents.idFor(pending.replacementIntent),
                )
            }.onSuccess {
                mutationIntents.complete(pending.replacementIntent)
                pendingCompletionCorrections.remove(pending.userBookId)
                syncPendingCompletionCorrectionState()
                applyReadingRecord(it)
                finishLibraryMutation(
                    pending.userBookId,
                    copy.text("bookCompletionCorrected", mutableState.value.language),
                )
            }.onFailure { error ->
                if (error is MutationIntentExpiredException) {
                    // Expiry is awaiting authoritative refresh. Keep both phase records so
                    // the original correction can resume after reconciliation.
                } else if (deletionCompleted) {
                    // The completed deletion is durable. Keep the replacement intent even
                    // for a deterministic response so the next explicit correction can
                    // re-enter without needing a completed local record.
                    mutationIntents.retainForExplicitRetry(pending.replacementIntent)
                } else {
                    if (mutationIntents.hasAmbiguousOutcome(error)) {
                        mutationIntents.fail(pending.deletionIntent, error)
                    } else {
                        mutationIntents.abandon(pending.deletionIntent)
                        mutationIntents.abandon(pending.replacementIntent)
                        pendingCompletionCorrections.remove(pending.userBookId)
                    }
                }
                setLibraryError(
                    pending.userBookId,
                    error,
                    "bookCompletionCorrectionFailed",
                )
                syncPendingCompletionCorrectionState()
            }
        }
    }

    fun setBookRating(userBookId: String, rating: Double?) {
        if (userBookId in mutableState.value.product.library.mutatingIds) return
        val intent = userBookRatingIntent(userBookId, rating)
        val mutationId = mutationIdOrNull(intent) ?: return
        setLibraryMutation(userBookId, true)
        viewModelScope.launch {
            sessionRunCatching {
                productRepository.updateUserBook(
                    id = userBookId,
                    rating = rating,
                    includeRating = true,
                    mutationId = mutationId,
                )
            }.onSuccess {
                mutationIntents.complete(intent)
                applyUserBook(it)
                finishLibraryMutation(userBookId, copy.text("savedToast", mutableState.value.language))
            }.onFailure { error ->
                mutationIntents.fail(intent, error)
                setLibraryError(userBookId, error, "bookUpdateFailed")
            }
        }
    }

    fun setBookNotes(userBookId: String, notes: List<String>) {
        setBookNotesAudience(userBookId, notes, UserBookAnnotationAudience.AllClubs)
    }

    fun setBookNotesAudience(
        userBookId: String,
        notes: List<String>,
        audience: UserBookAnnotationAudience,
        sharedWithCommunity: Boolean = false,
    ) {
        val entry = mutableState.value.product.library.entries.firstOrNull { it.id == userBookId }
        if (entry?.userBook?.annotations == null) return
        val current = entry.notes
        if (notes.size == current.size + 1 && notes.dropLast(1) == current) {
            addBookNote(userBookId, notes.last(), audience, sharedWithCommunity)
        }
    }

    /** A book has at most one review; the composer hides the option once one exists. */
    fun addBookReview(
        userBookId: String,
        text: String,
        audience: UserBookAnnotationAudience = UserBookAnnotationAudience.AllClubs,
        sharedWithCommunity: Boolean = false,
    ) {
        val entry = mutableState.value.product.library.entries.firstOrNull { it.id == userBookId }
        if (entry?.userBook?.annotations == null) return
        addBookNote(userBookId, text, audience, sharedWithCommunity, AnnotationKind.REVIEW)
    }

    private fun addBookNote(
        userBookId: String,
        text: String,
        audience: UserBookAnnotationAudience = UserBookAnnotationAudience.AllClubs,
        sharedWithCommunity: Boolean = false,
        kind: String = AnnotationKind.NOTE,
    ) {
        val trimmed = text.trim()
        if (trimmed.isEmpty() || userBookId in mutableState.value.product.library.mutatingIds) return
        // A private note is never shared; the flag is dropped rather than sent and rejected.
        val shares = sharedWithCommunity && audience.visibility.isSharableWithCommunity
        val intent = userBookAnnotationCreateIntent(
            userBookId,
            trimmed,
            (if (shares) "${audience.mutationKey}:community" else audience.mutationKey) +
                if (kind == AnnotationKind.REVIEW) ":review" else "",
        )
        val mutationId = mutationIdOrNull(intent) ?: return
        setLibraryMutation(userBookId, true)
        viewModelScope.launch {
            sessionRunCatching {
                productRepository.createUserBookAnnotation(
                    userBookId = userBookId,
                    text = trimmed,
                    audience = audience,
                    sharedWithCommunity = shares,
                    kind = kind,
                    mutationId = mutationId,
                )
            }.onSuccess { annotation ->
                mutationIntents.complete(intent)
                applyAnnotation(userBookId, annotation)
                val audienceLabel = when (audience.visibility) {
                    com.bookclub.app.core.product.UserBookAnnotationVisibility.Private ->
                        copy.text("bookNoteAudiencePrivate", mutableState.value.language)
                    com.bookclub.app.core.product.UserBookAnnotationVisibility.Club ->
                        copy.text("bookNoteAudiencePerClub", mutableState.value.language)
                    else -> copy.text("bookNoteAudienceAllClubs", mutableState.value.language)
                }
                finishLibraryMutation(
                    userBookId,
                    copy.text(
                        "bookNoteSaved",
                        mutableState.value.language,
                        parameters = mapOf("audience" to audienceLabel),
                    ),
                )
            }.onFailure { error ->
                mutationIntents.fail(intent, error)
                if (kind == AnnotationKind.REVIEW && isReviewAlreadyExists(error)) {
                    // Another device already wrote the review: pull it in and offer to edit it.
                    sessionRunCatching { productRepository.listUserBookAnnotations(userBookId) }
                        .onSuccess { annotations -> annotations.forEach { applyAnnotation(userBookId, it) } }
                    setLibraryError(userBookId, copy.text("bookReviewExists", mutableState.value.language))
                    mutableState.update { current ->
                        val library = current.product.library
                        current.copy(product = current.product.copy(
                            library = library.copy(reviewConflictIds = library.reviewConflictIds + userBookId),
                        ))
                    }
                } else {
                    setLibraryError(userBookId, error, "bookUpdateFailed")
                    showToast("bookUpdateFailed")
                }
            }
        }
    }

    private fun isReviewAlreadyExists(error: Throwable): Boolean =
        ((error as? ApiCallException)?.failure as? ApiFailure.UnexpectedStatus)
            ?.code?.rawValue == "REVIEW_ALREADY_EXISTS"

    /** Replaces the text of the viewer's own review; the audience is left as saved. */
    fun updateBookReviewText(userBookId: String, annotationId: String, text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty() || userBookId in mutableState.value.product.library.mutatingIds) return
        val entry = mutableState.value.product.library.entries.firstOrNull { it.id == userBookId } ?: return
        if (entry.noteAnnotations.none { it.annotationId == annotationId && it.isReview }) return
        val intent = userBookAnnotationUpdateIntent(userBookId, annotationId, "text:${trimmed.hashCode()}")
        val mutationId = mutationIdOrNull(intent) ?: return
        setLibraryMutation(userBookId, true)
        viewModelScope.launch {
            sessionRunCatching {
                productRepository.updateUserBookAnnotation(
                    userBookId = userBookId,
                    annotationId = annotationId,
                    text = trimmed,
                    mutationId = mutationId,
                )
            }.onSuccess { updated ->
                mutationIntents.complete(intent)
                applyAnnotation(userBookId, updated)
                finishLibraryMutation(userBookId, copy.text("clubVaultReviewUpdated", mutableState.value.language))
            }.onFailure { error ->
                mutationIntents.fail(intent, error)
                setLibraryError(userBookId, error, "bookNotePrivacySaveFailed")
                showToast("bookNotePrivacySaveFailed")
            }
        }
    }

    fun updateBookNoteAudience(
        userBookId: String,
        annotationId: String,
        audience: UserBookAnnotationAudience,
    ) {
        if (userBookId in mutableState.value.product.library.mutatingIds) return
        val entry = mutableState.value.product.library.entries.firstOrNull { it.id == userBookId }
            ?: return
        val annotation = entry.noteAnnotations.firstOrNull { it.annotationId == annotationId }
            ?: return
        val intent = userBookAnnotationUpdateIntent(userBookId, annotationId, audience.mutationKey)
        val mutationId = mutationIdOrNull(intent) ?: return
        setLibraryMutation(userBookId, true)
        viewModelScope.launch {
            sessionRunCatching {
                productRepository.updateUserBookAnnotation(
                    userBookId = userBookId,
                    annotationId = annotationId,
                    text = com.bookclub.app.core.product.AnnotationPatch.Omit,
                    reaction = com.bookclub.app.core.product.AnnotationPatch.Omit,
                    audience = audience,
                    mutationId = mutationId,
                )
            }.onSuccess { updated ->
                mutationIntents.complete(intent)
                applyAnnotation(userBookId, updated)
                finishLibraryMutation(userBookId, copy.text("bookNotePrivacySaved", mutableState.value.language))
            }.onFailure { error ->
                mutationIntents.fail(intent, error)
                setLibraryError(userBookId, error, "bookNotePrivacySaveFailed")
                showToast("bookNotePrivacySaveFailed")
            }
        }
    }

    /**
     * Applies the note audience editor in one library mutation: the audience (when changed) and the anonymous book-page flag in a single PATCH, so a failure cannot leave the privacy
     * choice half applied.
     */
    fun updateBookNoteAudienceAndSharing(
        userBookId: String,
        annotationId: String,
        audience: UserBookAnnotationAudience?,
        sharedWithCommunity: Boolean?,
    ) {
        if (audience == null && sharedWithCommunity == null) return
        if (userBookId in mutableState.value.product.library.mutatingIds) return
        val entry = mutableState.value.product.library.entries.firstOrNull { it.id == userBookId } ?: return
        if (entry.noteAnnotations.none { it.annotationId == annotationId }) return
        val intent = userBookAnnotationUpdateIntent(
            userBookId,
            annotationId,
            listOfNotNull(audience?.mutationKey, sharedWithCommunity?.let { "community:$it" }).joinToString(":"),
        )
        val mutationId = mutationIdOrNull(intent) ?: return
        setLibraryMutation(userBookId, true)
        viewModelScope.launch {
            sessionRunCatching {
                val updated = productRepository.updateUserBookAnnotation(
                    userBookId = userBookId,
                    annotationId = annotationId,
                    text = com.bookclub.app.core.product.AnnotationPatch.Omit,
                    reaction = com.bookclub.app.core.product.AnnotationPatch.Omit,
                    audience = audience,
                    sharedWithCommunity = sharedWithCommunity,
                    mutationId = mutationId,
                )
                mutationIntents.complete(intent)
                applyAnnotation(userBookId, updated)
            }.onSuccess {
                finishLibraryMutation(userBookId, copy.text("bookNotePrivacySaved", mutableState.value.language))
            }.onFailure { error ->
                mutationIntents.fail(intent, error)
                setLibraryError(userBookId, error, "bookNotePrivacySaveFailed")
                showToast("bookNotePrivacySaveFailed")
            }
        }
    }

    /** PATCHes only the flag, so text and audience are untouched. The accepted response replaces the note. */
    fun setBookNoteSharedWithCommunity(userBookId: String, annotationId: String, shared: Boolean) {
        if (userBookId in mutableState.value.product.library.mutatingIds) return
        val entry = mutableState.value.product.library.entries.firstOrNull { it.id == userBookId } ?: return
        val annotation = entry.noteAnnotations.firstOrNull { it.annotationId == annotationId } ?: return
        if (shared && !annotation.canShareWithCommunity) return
        val intent = userBookAnnotationUpdateIntent(userBookId, annotationId, "community:$shared")
        val mutationId = mutationIdOrNull(intent) ?: return
        setLibraryMutation(userBookId, true)
        viewModelScope.launch {
            sessionRunCatching {
                productRepository.updateUserBookAnnotation(
                    userBookId = userBookId,
                    annotationId = annotationId,
                    sharedWithCommunity = shared,
                    mutationId = mutationId,
                )
            }.onSuccess { updated ->
                mutationIntents.complete(intent)
                applyAnnotation(userBookId, updated)
                finishLibraryMutation(userBookId, null)
            }.onFailure { error ->
                mutationIntents.fail(intent, error)
                setLibraryError(userBookId, error, "shareWithCommunityFailed")
                showToast("shareWithCommunityFailed")
            }
        }
    }

    /** Clears a stale inline error before reopening the reaction composer. */
    fun clearBookOperationError(userBookId: String) {
        mutableState.update { current ->
            val library = current.product.library
            if (userBookId !in library.operationErrors) return@update current
            current.copy(
                product = current.product.copy(
                    library = library.copy(operationErrors = library.operationErrors - userBookId),
                ),
            )
        }
    }

    /**
     * Creates a reaction annotation using only the documented annotation fields. Whole-book
     * reactions intentionally omit a record; page reactions validate the selected pass and use
     * its server-owned page-count snapshot. The intent descriptor includes every semantic input,
     * so a response-less retry reuses the same id and payload.
     */
    fun saveBookReaction(
        userBookId: String,
        reaction: ReactionKind,
        page: Int?,
        readingRecordId: String?,
        commentary: String?,
        audience: UserBookAnnotationAudience,
    ) {
        val current = mutableState.value
        if (userBookId in current.product.library.mutatingIds) return
        val entry = current.product.library.entries.firstOrNull { it.id == userBookId } ?: return
        if (entry.userBook.annotations == null || reaction is ReactionKind.Unknown) {
            setLibraryError(userBookId, copy.text("reactionsSaveFailed", current.language))
            showToast("reactionsSaveFailed")
            return
        }
        val normalizedCommentary = commentary?.trim()?.takeIf(String::isNotEmpty)
        if (normalizedCommentary != null && !normalizedCommentary.hasAtMostCodePoints(AnnotationKind.NOTE_MAX_CODE_POINTS)) {
            setLibraryError(userBookId, copy.text("reactionsSaveFailed", current.language))
            showToast("reactionsSaveFailed")
            return
        }
        val selectedRecord = if (page != null) {
            if (page < 0 || readingRecordId.isNullOrBlank()) {
                null
            } else {
                (listOfNotNull(entry.currentRecord) + entry.previousReadings)
                    .firstOrNull { it.id == readingRecordId }
            }
        } else {
            null
        }
        if (page != null && (selectedRecord == null || page > selectedRecord.pageCount)) {
            setLibraryError(userBookId, copy.text("reactionsSaveFailed", current.language))
            showToast("reactionsSaveFailed")
            return
        }
        if (page == null && readingRecordId != null) {
            setLibraryError(userBookId, copy.text("reactionsSaveFailed", current.language))
            showToast("reactionsSaveFailed")
            return
        }
        val intent = userBookReactionCreateIntent(
            userBookId = userBookId,
            reaction = reaction.wireValue,
            page = page,
            readingRecordId = selectedRecord?.id,
            commentary = normalizedCommentary,
            audienceKey = audience.mutationKey,
        )
        val mutationId = mutationIdOrNull(intent) ?: return
        setLibraryMutation(userBookId, true)
        viewModelScope.launch {
            sessionRunCatching {
                productRepository.createUserBookAnnotation(
                    userBookId = userBookId,
                    text = normalizedCommentary,
                    reaction = reaction.wireValue,
                    audience = audience,
                    page = page,
                    readingRecordId = selectedRecord?.id,
                    mutationId = mutationId,
                )
            }.onSuccess { annotation ->
                mutationIntents.complete(intent)
                applyAnnotation(userBookId, annotation)
                finishLibraryMutation(userBookId, copy.text("reactionsSaved", mutableState.value.language))
            }.onFailure { error ->
                mutationIntents.fail(intent, error)
                setLibraryError(userBookId, error, "reactionsSaveFailed")
                showToast("reactionsSaveFailed")
            }
        }
    }

    /** Removes only a saved reaction; commentary survives through reaction:null. */
    fun deleteBookReaction(userBookId: String, annotationId: String) {
        if (userBookId in mutableState.value.product.library.mutatingIds) return
        val entry = mutableState.value.product.library.entries.firstOrNull { it.id == userBookId } ?: return
        val annotation = entry.noteAnnotations.firstOrNull { it.annotationId == annotationId } ?: return
        val keepsText = !annotation.text.isNullOrBlank()
        val intent = if (keepsText) {
            userBookAnnotationUpdateIntent(userBookId, annotationId, "reaction:null")
        } else {
            userBookAnnotationDeleteIntent(userBookId, annotationId)
        }
        val mutationId = mutationIdOrNull(intent) ?: return
        setLibraryMutation(userBookId, true)
        viewModelScope.launch {
            sessionRunCatching {
                if (keepsText) {
                    productRepository.updateUserBookAnnotation(
                        userBookId = userBookId,
                        annotationId = annotationId,
                        text = AnnotationPatch.Omit,
                        reaction = AnnotationPatch.Null,
                        mutationId = mutationId,
                    )
                } else {
                    productRepository.deleteUserBookAnnotation(userBookId, annotationId, mutationId)
                    null
                }
            }.onSuccess { updatedOrEmpty ->
                mutationIntents.complete(intent)
                if (keepsText) {
                    updatedOrEmpty?.let { applyAnnotation(userBookId, it) }
                } else {
                    removeAnnotation(userBookId, annotationId)
                }
                finishLibraryMutation(userBookId, copy.text("reactionsDeleted", mutableState.value.language))
            }.onFailure { error ->
                mutationIntents.fail(intent, error)
                setLibraryError(userBookId, error, "reactionsDeleteFailed")
                showToast("reactionsDeleteFailed")
            }
        }
    }

    /** Hides the viewer's reaction from one ClubBook using the contract-safe audience transform. */
    fun hideBookReactionFromClub(
        userBookId: String,
        annotationId: String,
        clubId: String,
        clubBookId: String,
    ) {
        if (userBookId in mutableState.value.product.library.mutatingIds) return
        val current = mutableState.value
        val entry = current.product.library.entries.firstOrNull { it.id == userBookId } ?: return
        val annotation = entry.noteAnnotations.firstOrNull { it.annotationId == annotationId } ?: return
        val options = current.product.library.annotationAudienceOptions[userBookId].orEmpty()
        val audience = audienceAfterHidingFromClub(
            audience = annotation.audience,
            clubBookId = clubBookId,
            eligibleClubBookIds = options.map(ClubBookAudienceOption::clubBookId),
        ) ?: run {
            setLibraryError(userBookId, copy.text("reactionsHideFailed", current.language))
            showToast("reactionsHideFailed")
            return
        }
        val intent = userBookAnnotationUpdateIntent(userBookId, annotationId, audience.mutationKey)
        val mutationId = mutationIdOrNull(intent) ?: return
        setLibraryMutation(userBookId, true)
        viewModelScope.launch {
            sessionRunCatching {
                productRepository.updateUserBookAnnotation(
                    userBookId = userBookId,
                    annotationId = annotationId,
                    text = AnnotationPatch.Omit,
                    reaction = AnnotationPatch.Omit,
                    audience = audience,
                    mutationId = mutationId,
                )
            }.onSuccess { updated ->
                mutationIntents.complete(intent)
                applyAnnotation(userBookId, updated)
                loadSharedClubBook(clubId, clubBookId, force = true)
                finishLibraryMutation(userBookId, copy.text("reactionsHidden", mutableState.value.language))
            }.onFailure { error ->
                mutationIntents.fail(intent, error)
                setLibraryError(userBookId, error, "reactionsHideFailed")
                showToast("reactionsHideFailed")
            }
        }
    }

    fun deleteBookNote(userBookId: String, deletion: BookNoteDeletion) {
        if (userBookId in mutableState.value.product.library.mutatingIds) return
        val entry = mutableState.value.product.library.entries.firstOrNull { it.id == userBookId }
        if (entry?.userBook?.annotations == null) return
        val currentNotes = entry.notes
        // A review is not in the notes list, so only a note's snapshot is validated.
        val deletesReview = entry.noteAnnotations.any { it.annotationId == deletion.annotationId && it.isReview }
        if ((!deletesReview && deletion.remainingNotes(currentNotes) == null) || deletion.annotationId.isNullOrBlank()) {
            setLibraryError(userBookId, copy.text("bookNoteDeleteFailed", mutableState.value.language))
            showToast("bookNoteDeleteFailed")
            return
        }
        val annotationId = deletion.annotationId ?: return
        val intent = userBookAnnotationDeleteIntent(userBookId, annotationId)
        val mutationId = mutationIdOrNull(intent) ?: return
        setLibraryMutation(userBookId, true)
        viewModelScope.launch {
            sessionRunCatching {
                productRepository.deleteUserBookAnnotation(userBookId, annotationId, mutationId)
            }.onSuccess {
                mutationIntents.complete(intent)
                removeAnnotation(userBookId, annotationId)
                finishLibraryMutation(userBookId, copy.text("bookNoteDeleted", mutableState.value.language))
            }.onFailure { error ->
                mutationIntents.fail(intent, error)
                setLibraryError(userBookId, error, "bookNoteDeleteFailed")
                showToast("bookNoteDeleteFailed")
            }
        }
    }

    fun removeBook(userBookId: String) {
        if (userBookId in mutableState.value.product.library.mutatingIds) return
        val intent = userBookDeleteIntent(userBookId)
        val mutationId = mutationIdOrNull(intent) ?: return
        setLibraryMutation(userBookId, true)
        viewModelScope.launch {
            sessionRunCatching { productRepository.deleteUserBook(userBookId, mutationId) }
                .onSuccess {
                    mutationIntents.complete(intent)
                    refreshClubProjectionsAfterLibraryMutation(userBookId)
                    mutableState.update { current ->
                        popDetail(current).copy(
                            product = current.product.copy(
                                library = current.product.library.copy(
                                    entries = current.product.library.entries.filterNot { it.id == userBookId },
                                    mutatingIds = current.product.library.mutatingIds - userBookId,
                                ),
                                sheet = null,
                                sheetBackStack = emptyList(),
                            )
                        )
                    }
                }
                .onFailure { error ->
                    mutationIntents.fail(intent, error)
                    setLibraryError(userBookId, error, "bookUpdateFailed")
                }
        }
    }

    fun deleteReading(userBookId: String, recordId: String) {
        if (userBookId in mutableState.value.product.library.mutatingIds) return
        val intent = readingDeleteIntent(recordId)
        val mutationId = mutationIdOrNull(intent) ?: return
        setLibraryMutation(userBookId, true)
        viewModelScope.launch {
            sessionRunCatching { productRepository.deleteReadingRecord(recordId, mutationId) }
                .onSuccess {
                    mutationIntents.complete(intent)
                    removeReadingRecordLocally(userBookId, recordId)
                    finishLibraryMutation(userBookId, copy.text("bookReadingDeleted", mutableState.value.language))
                    closeAllSheets()
                }
                .onFailure { error ->
                    mutationIntents.fail(intent, error)
                    setLibraryError(userBookId, error, "bookReadingDeleteFailed")
                }
        }
    }

    fun updateSearchTerm(value: String) {
        searchGeneration += 1
        val generation = searchGeneration
        searchJob?.cancel()
        mutableState.update { current ->
            val clear = value.trim().length < 2
            current.copy(
                product = current.product.copy(
                    search = current.product.search.copy(
                        term = value,
                        submittedTerm = if (clear) "" else current.product.search.submittedTerm,
                        results = if (clear) emptyList() else current.product.search.results,
                        errorMessage = null,
                        isSearching = false,
                    )
                )
            )
        }
        val term = value.trim()
        if (term.length < 2) return
        searchJob = viewModelScope.launch {
            delay(400)
            runSearch(term, generation)
        }
    }

    fun submitSearch() {
        val term = mutableState.value.product.search.term.trim()
        if (term.isEmpty()) return
        searchGeneration += 1
        val generation = searchGeneration
        searchJob?.cancel()
        searchJob = viewModelScope.launch { runSearch(term, generation) }
    }

    fun loadMoreSearch() {
        val search = mutableState.value.product.search
        if (!search.hasNextPage || search.isSearching || search.isLoadingMore || search.submittedTerm.isEmpty()) return
        mutableState.update { current ->
            current.copy(
                product = current.product.copy(
                    search = current.product.search.copy(isLoadingMore = true, errorMessage = null)
                )
            )
        }
        viewModelScope.launch {
            sessionRunCatching {
                productRepository.searchBooks(search.submittedTerm, search.page + 1)
            }.onSuccess { page ->
                mutableState.update { current ->
                    if (current.product.search.submittedTerm != search.submittedTerm) return@update current
                    current.copy(
                        product = current.product.copy(
                            search = current.product.search.copy(
                                results = current.product.search.results + page.items,
                                page = page.page,
                                hasNextPage = page.hasNextPage,
                                isLoadingMore = false,
                            )
                        )
                    )
                }
            }.onFailure {
                updateSearchFailure(it, loadingMore = true)
            }
        }
    }

    fun openAuthorBooks(author: String) {
        val query = author.trim()
        if (query.isEmpty()) return

        authorSearchGeneration += 1L
        val generation = authorSearchGeneration
        authorSearchJob?.cancel()
        showSheet(ProductSheet.AuthorBooks(query))
        mutableState.update { current ->
            current.copy(
                product = current.product.copy(
                    search = current.product.search.copy(
                        authorBooks = AuthorBooksUiState(
                            author = query,
                            isSearching = true,
                        )
                    )
                )
            )
        }
        authorSearchJob = viewModelScope.launch {
            runAuthorSearch(query, generation)
        }
    }

    fun loadMoreAuthorBooks() {
        val authorBooks = mutableState.value.product.search.authorBooks
        if (!authorBooks.hasNextPage || authorBooks.isSearching ||
            authorBooks.isLoadingMore || authorBooks.author.isEmpty()
        ) return
        val generation = authorSearchGeneration
        mutableState.update { current ->
            current.copy(
                product = current.product.copy(
                    search = current.product.search.copy(
                        authorBooks = current.product.search.authorBooks.copy(
                            isLoadingMore = true,
                            errorMessage = null,
                        )
                    )
                )
            )
        }
        viewModelScope.launch {
            sessionRunCatching {
                productRepository.searchBooks(authorBooks.author, authorBooks.page + 1)
            }.onSuccess { page ->
                if (generation != authorSearchGeneration) return@onSuccess
                mutableState.update { current ->
                    val active = current.product.search.authorBooks
                    if (active.author != authorBooks.author) return@update current
                    current.copy(
                        product = current.product.copy(
                            search = current.product.search.copy(
                                authorBooks = active.copy(
                                    results = active.results + page.items,
                                    page = page.page,
                                    hasNextPage = page.hasNextPage,
                                    isLoadingMore = false,
                                )
                            )
                        )
                    )
                }
            }.onFailure { error ->
                if (generation != authorSearchGeneration) return@onFailure
                mutableState.update { current ->
                    current.copy(
                        product = current.product.copy(
                            search = current.product.search.copy(
                                authorBooks = current.product.search.authorBooks.copy(
                                    isLoadingMore = false,
                                    errorMessage = searchError(error, current.language),
                                )
                            )
                        )
                    )
                }
            }
        }
    }

    fun addSearchBook(itemId: String) {
        val state = mutableState.value
        val item = state.product.search.item(withID = itemId) ?: return
        if (state.product.search.addingId != null || !item.isAddable || isSearchBookOwned(item)) return
        val externalId = item.externalId ?: return
        val intent = userBookAddIntent(externalId)
        val mutationId = mutationIdOrNull(intent) ?: return
        mutableState.update { current ->
            current.copy(
                product = current.product.copy(
                    search = current.product.search.copy(
                        addingId = item.id,
                        addErrorMessage = null,
                    )
                )
            )
        }
        viewModelScope.launch {
            sessionRunCatching {
                productRepository.addUserBook(
                    externalId = externalId,
                    mutationId = mutationId,
                )
            }.onSuccess { userBook ->
                mutationIntents.complete(intent)
                insertUserBook(userBook)
                refreshClubProjectionsAfterLibraryMutation(userBook.id)
                mutableState.update { current ->
                    val closesAuthorSheet = current.product.sheet is ProductSheet.AuthorBooks
                    current.copy(
                        detailRoute = AppRoute.PersonalBook(userBook.id),
                        detailBackStack = emptyList(),
                        product = current.product.copy(
                            search = current.product.search.copy(
                                addingId = null,
                                addedIds = current.product.search.addedIds + item.id,
                            ),
                            sheet = if (closesAuthorSheet) null else current.product.sheet,
                            sheetBackStack = if (closesAuthorSheet) {
                                emptyList()
                            } else {
                                current.product.sheetBackStack
                            },
                        )
                    )
                }
            }.onFailure { error ->
                mutationIntents.fail(intent, error)
                mutableState.update { current ->
                    current.copy(
                        product = current.product.copy(
                            search = current.product.search.copy(
                                addingId = null,
                                addErrorMessage = searchError(error, current.language, add = true),
                            )
                        )
                    )
                }
            }
        }
    }

    /** Adds the selected ClubBook to the personal shelf without starting a ClubReading.
     * Shared-reading membership is a separate server decision exposed by the round screen.
     */
    fun addClubBookToLibrary(source: String, externalId: String) {
        if (source != "google_books") return
        val normalizedExternalId = externalId.trim()
        if (normalizedExternalId.isEmpty()) return
        val library = mutableState.value.product.library
        if (library.addingExternalBookId != null) return
        if (library.entries.any {
                it.book.source == source && it.book.externalId == normalizedExternalId
            }) return

        val intent = userBookAddIntent(normalizedExternalId)
        val mutationId = mutationIdOrNull(intent) ?: return
        mutableState.update { current ->
            current.copy(
                product = current.product.copy(
                    library = current.product.library.copy(
                        addingExternalBookId = normalizedExternalId,
                        externalBookAddError = null,
                    )
                )
            )
        }
        viewModelScope.launch {
            sessionRunCatching {
                productRepository.addUserBook(
                    externalId = normalizedExternalId,
                    mutationId = mutationId,
                )
            }.onSuccess { userBook ->
                mutationIntents.complete(intent)
                insertUserBook(userBook)
                refreshClubProjectionsAfterLibraryMutation(userBook.id)
                mutableState.update { current ->
                    current.copy(
                        product = current.product.copy(
                            library = current.product.library.copy(
                                addingExternalBookId = null,
                                externalBookAddError = null,
                            )
                        )
                    )
                }
            }.onFailure { error ->
                mutationIntents.fail(intent, error)
                mutableState.update { current ->
                    current.copy(
                        product = current.product.copy(
                            library = current.product.library.copy(
                                addingExternalBookId = null,
                                externalBookAddError = copy.apiErrorMessage(
                                    code = ((error as? ApiCallException)?.failure as? ApiFailure.UnexpectedStatus)
                                        ?.code
                                        ?.rawValue,
                                    language = current.language,
                                    fallback = copy.text("searchAddFailed", current.language),
                                ),
                            )
                        )
                    )
                }
            }
        }
    }

    /** Notes and reviews page separately, so a reviews list lives under its own key. */
    private fun communityNotesKey(bookId: String, kind: String?) = if (kind == null) bookId else "$bookId#$kind"

    /** Starts over from page one. A reload makes any older in-flight request stale. */
    fun loadCommunityNotes(bookId: String, kind: String? = null) {
        val key = communityNotesKey(bookId, kind)
        val generation = (communityNotesGenerations[key] ?: 0L) + 1L
        communityNotesGenerations[key] = generation
        updateCommunityNotes(key) {
            it.copy(
                phase = CommunityNotesPhase.Loading,
                sheetPage = 1,
                isLoadingSheet = false,
                sheetFailed = false,
            )
        }
        viewModelScope.launch {
            sessionRunCatching {
                productRepository.listBookCommunityNotes(bookId, 1, COMMUNITY_NOTES_PAGE_SIZE, kind)
            }.onSuccess { page ->
                if (communityNotesGenerations[key] != generation) return@onSuccess
                val notes = page.items.distinctBy(CommunityNote::noteId)
                updateCommunityNotes(key) {
                    it.copy(
                        notes = notes,
                        phase = CommunityNotesPhase.Loaded,
                        hasNextPage = page.hasNextPage,
                        total = page.total,
                        sheetNotes = notes,
                        sheetHasNextPage = page.hasNextPage,
                    )
                }
            }.onFailure { error ->
                if (communityNotesGenerations[key] != generation) return@onFailure
                settleCommunityNotesFailure(key, error, isFirstPage = true)
            }
        }
    }

    /** Reopens the sheet on the cached first page so a page the reader left on never reappears. */
    fun resetCommunityNotesSheet(bookId: String, kind: String? = null) {
        val key = communityNotesKey(bookId, kind)
        // A page still in flight from the last time the sheet was open must not land on this one.
        communityNotesSheetTokens[key] = (communityNotesSheetTokens[key] ?: 0L) + 1L
        updateCommunityNotes(key) {
            it.copy(
                sheetNotes = it.notes,
                sheetPage = 1,
                sheetHasNextPage = it.hasNextPage,
                sheetFailed = false,
                isLoadingSheet = false,
            )
        }
    }

    /** Shows one page of the "See more notes" sheet; the page that was showing stays until the new one arrives. */
    fun loadCommunityNotesPage(bookId: String, page: Int, kind: String? = null) {
        val key = communityNotesKey(bookId, kind)
        val state = mutableState.value.product.communityNotes[key] ?: return
        if (state.phase != CommunityNotesPhase.Loaded || state.isLoadingSheet) return
        if (page < 1 || page > state.sheetPageCount) return
        val generation = communityNotesGenerations[key] ?: return
        val sheetToken = communityNotesSheetTokens[key] ?: 0L
        updateCommunityNotes(key) { it.copy(isLoadingSheet = true, sheetFailed = false) }
        viewModelScope.launch {
            sessionRunCatching {
                productRepository.listBookCommunityNotes(bookId, page, COMMUNITY_NOTES_PAGE_SIZE, kind)
            }.onSuccess { response ->
                if (communityNotesGenerations[key] != generation || (communityNotesSheetTokens[key] ?: 0L) != sheetToken) return@onSuccess
                updateCommunityNotes(key) {
                    val refreshed = it.copy(
                        sheetNotes = response.items.distinctBy(CommunityNote::noteId),
                        sheetHasNextPage = response.hasNextPage,
                        total = response.total ?: it.total,
                        isLoadingSheet = false,
                    )
                    // A smaller total (notes unshared meanwhile) must not leave "Page 3 of 1".
                    refreshed.copy(
                        sheetPage = if (refreshed.total == null) {
                            response.page
                        } else {
                            response.page.coerceIn(1, refreshed.sheetPageCount)
                        },
                    )
                }
            }.onFailure { error ->
                if (communityNotesGenerations[key] != generation || (communityNotesSheetTokens[key] ?: 0L) != sheetToken) return@onFailure
                updateCommunityNotes(key) { it.copy(isLoadingSheet = false) }
                settleCommunityNotesFailure(key, error, isFirstPage = false)
            }
        }
    }

    /** A 404 is terminal: the book is gone, so nothing already shown for it is kept. */
    private fun settleCommunityNotesFailure(key: String, error: Throwable, isFirstPage: Boolean) {
        val code = ((error as? ApiCallException)?.failure as? ApiFailure.UnexpectedStatus)?.code?.rawValue
        updateCommunityNotes(key) { current ->
            when {
                code == "NOT_FOUND" -> current.copy(
                    notes = emptyList(),
                    sheetNotes = emptyList(),
                    hasNextPage = false,
                    phase = CommunityNotesPhase.NotFound,
                )
                isFirstPage -> current.copy(
                    notes = emptyList(),
                    sheetNotes = emptyList(),
                    hasNextPage = false,
                    phase = CommunityNotesPhase.Failed,
                )
                else -> current.copy(sheetFailed = true)
            }
        }
    }

    private fun updateCommunityNotes(key: String, transform: (CommunityNotesUiState) -> CommunityNotesUiState) {
        mutableState.update { current ->
            val notes = current.product.communityNotes
            current.copy(
                product = current.product.copy(
                    communityNotes = notes + (key to transform(notes[key] ?: CommunityNotesUiState())),
                )
            )
        }
    }

    fun openSearchDetail(itemId: String) {
        if (mutableState.value.product.search.item(withID = itemId) == null) return
        mutableState.update { current ->
            val closesAuthorSheet = current.product.sheet is ProductSheet.AuthorBooks
            current.copy(
                product = current.product.copy(
                    search = current.product.search.copy(detailItemId = itemId),
                    sheet = if (closesAuthorSheet) null else current.product.sheet,
                    sheetBackStack = if (closesAuthorSheet) {
                        emptyList()
                    } else {
                        current.product.sheetBackStack
                    },
                )
            )
        }
        openDetail(AppRoute.SearchBookDetail(itemId))
    }

    fun loadClub(clubId: String, force: Boolean = false) {
        val clubsState = mutableState.value.product.clubs
        if (clubId in clubsState.departedClubIds) return
        if (!force && (clubsState.snapshots.containsKey(clubId) || clubId in clubsState.loadingClubIds)) return
        val generation = (clubLoadGenerations[clubId] ?: 0L) + 1L
        clubLoadGenerations[clubId] = generation
        val capturedSessionGeneration = sessionGeneration
        mutableState.update { current ->
            current.copy(
                product = current.product.copy(
                    clubs = current.product.clubs.copy(
                        loadingClubIds = current.product.clubs.loadingClubIds + clubId,
                    )
                )
            )
        }
        viewModelScope.launch {
            sessionRunCatching { productRepository.getClubSnapshot(clubId) }
                .onSuccess { snapshot ->
                    mutableState.update { current ->
                        if (capturedSessionGeneration != sessionGeneration ||
                            clubLoadGenerations[clubId] != generation ||
                            clubId in current.product.clubs.departedClubIds
                        ) return@update current
                        val previousClub = current.product.clubs.snapshots[clubId]?.club
                        val isNewlyRestricted = snapshot.club.isRestricted &&
                            previousClub?.isRestricted != true
                        val settingsDraft = current.product.clubs.settingsDraft
                        val nextSettingsDraft = if (isNewlyRestricted && settingsDraft?.clubId == clubId) {
                            settingsDraft.copy(
                                name = "",
                                description = "",
                                nameWasEdited = false,
                                descriptionWasEdited = false,
                            )
                        } else {
                            settingsDraft
                        }
                        current.copy(
                            product = current.product.copy(
                                library = current.product.library.copy(
                                    clubs = upsertClub(current.product.library.clubs, snapshot.club)
                                ),
                                clubs = current.product.clubs.copy(
                                    snapshots = current.product.clubs.snapshots + (clubId to snapshot),
                                    loadingClubIds = current.product.clubs.loadingClubIds - clubId,
                                    detailErrors = current.product.clubs.detailErrors - clubId,
                                    acceptedMutationRefreshClubIds =
                                        current.product.clubs.acceptedMutationRefreshClubIds - clubId,
                                    settingsImageReferences = if (snapshot.club.isRestricted) {
                                        current.product.clubs.settingsImageReferences - clubId
                                    } else {
                                        current.product.clubs.settingsImageReferences
                                    },
                                    settingsDraft = nextSettingsDraft,
                                )
                            )
                        )
                    }
                    if (capturedSessionGeneration == sessionGeneration &&
                        clubLoadGenerations[clubId] == generation
                    ) {
                        loadPastReadReviews(clubId)
                    }
                }
                .onFailure { error ->
                    val code = ((error as? ApiCallException)?.failure as? ApiFailure.UnexpectedStatus)
                        ?.code
                        ?.rawValue
                    mutableState.update { current ->
                        if (capturedSessionGeneration != sessionGeneration ||
                            clubLoadGenerations[clubId] != generation
                        ) return@update current
                        if (code == "NOT_FOUND") return@update current
                        current.copy(
                            product = current.product.copy(
                                clubs = current.product.clubs.copy(
                                    loadingClubIds = current.product.clubs.loadingClubIds - clubId,
                                    detailErrors = current.product.clubs.detailErrors +
                                        (clubId to clubError(error, current.language, "clubLoadFailed")),
                                )
                            )
                        )
                    }
                    if (capturedSessionGeneration == sessionGeneration &&
                        clubLoadGenerations[clubId] == generation &&
                        code == "NOT_FOUND"
                    ) {
                        removeClubLocally(clubId)
                    }
                }
        }
    }

    fun loadPastReadReviews(clubId: String, force: Boolean = false) {
        val clubs = mutableState.value.product.clubs
        if (clubId in clubs.departedClubIds) return
        val currentState = clubs.pastReadReviewStates[clubId] ?: PastReadReviewsLoadState.Idle
        if (!force && (currentState == PastReadReviewsLoadState.Loaded ||
                currentState == PastReadReviewsLoadState.Loading ||
                currentState == PastReadReviewsLoadState.Refreshing)
        ) return
        val generation = (pastReadReviewLoadGenerations[clubId] ?: 0L) + 1L
        pastReadReviewLoadGenerations[clubId] = generation
        val capturedSessionGeneration = sessionGeneration
        val hasExistingReviews = clubs.pastReadReviews[clubId].orEmpty().isNotEmpty()
        updateClubsState { state ->
            state.copy(
                pastReadReviewStates = state.pastReadReviewStates + (
                    clubId to if (hasExistingReviews) {
                        PastReadReviewsLoadState.Refreshing
                    } else {
                        PastReadReviewsLoadState.Loading
                    }
                ),
            )
        }
        viewModelScope.launch {
            sessionRunCatching { productRepository.listPastReadReviews(clubId) }
                .onSuccess { reviews ->
                    updateClubsState { state ->
                        if (capturedSessionGeneration != sessionGeneration ||
                            pastReadReviewLoadGenerations[clubId] != generation ||
                            clubId in state.departedClubIds
                        ) state else state.copy(
                            pastReadReviews = state.pastReadReviews + (clubId to reviews),
                            pastReadReviewStates = state.pastReadReviewStates +
                                (clubId to PastReadReviewsLoadState.Loaded),
                            pastReadReviewErrors = state.pastReadReviewErrors - clubId,
                        )
                    }
                }
                .onFailure { error ->
                    val code = ((error as? ApiCallException)?.failure as? ApiFailure.UnexpectedStatus)
                        ?.code
                        ?.rawValue
                    if (code == "NOT_FOUND") {
                        if (capturedSessionGeneration == sessionGeneration &&
                            pastReadReviewLoadGenerations[clubId] == generation
                        ) {
                            removeClubLocally(clubId)
                        }
                        return@onFailure
                    }
                    updateClubsState { state ->
                        if (capturedSessionGeneration != sessionGeneration ||
                            pastReadReviewLoadGenerations[clubId] != generation ||
                            clubId in state.departedClubIds
                        ) state else state.copy(
                            pastReadReviewStates = state.pastReadReviewStates +
                                (clubId to PastReadReviewsLoadState.Failed),
                            pastReadReviewErrors = state.pastReadReviewErrors + (
                                clubId to clubError(error, mutableState.value.language, "clubLoadFailed")
                            ),
                        )
                    }
                }
        }
    }

    fun loadSharedReadingRounds(clubId: String, force: Boolean = false) {
        val clubs = mutableState.value.product.clubs
        if (clubId in clubs.departedClubIds) return
        if (!force && clubId in clubs.sharedReadingLoadingClubIds) return
        val generation = (sharedReadingLoadGenerations[clubId] ?: 0L) + 1L
        sharedReadingLoadGenerations[clubId] = generation
        val capturedSessionGeneration = sessionGeneration
        if (force) sharedReadingJobs[clubId]?.cancel()
        updateClubsState {
            it.copy(
                sharedReadingLoadingClubIds = it.sharedReadingLoadingClubIds + clubId,
                sharedReadingErrors = it.sharedReadingErrors - clubId,
            )
        }
        val job = viewModelScope.launch {
            sessionRunCatching {
                supervisorScope {
                    val rounds = async { productRepository.listSharedReadingRounds(clubId) }
                    val polls = async { productRepository.listSharedReadingPolls(clubId) }
                    rounds.await() to polls.await()
                }
            }
                .onSuccess { (rounds, polls) ->
                    updateClubsState { state ->
                        if (capturedSessionGeneration != sessionGeneration ||
                            sharedReadingLoadGenerations[clubId] != generation ||
                            clubId in state.departedClubIds
                        ) state else state.copy(
                            sharedReadingRounds = state.sharedReadingRounds + (clubId to rounds),
                            sharedReadingPolls = state.sharedReadingPolls + (clubId to polls),
                            sharedReadingLoadingClubIds = state.sharedReadingLoadingClubIds - clubId,
                        )
                    }
                }
                .onFailure { error ->
                    updateClubsState { state ->
                        if (capturedSessionGeneration != sessionGeneration ||
                            sharedReadingLoadGenerations[clubId] != generation ||
                            clubId in state.departedClubIds
                        ) state else state.copy(
                            sharedReadingLoadingClubIds = state.sharedReadingLoadingClubIds - clubId,
                            sharedReadingErrors = state.sharedReadingErrors +
                                (clubId to sharedReadingUpdateErrorMessage(
                                    error,
                                    mutableState.value.language,
                                    copy,
                                    copy.text("sharedReadingLoadFailed", mutableState.value.language),
                                )),
                        )
                    }
                }
        }
        sharedReadingJobs[clubId] = job
        job.invokeOnCompletion {
            if (sharedReadingJobs[clubId] === job) sharedReadingJobs.remove(clubId)
        }
    }

    fun createSharedReadingRound(clubId: String, clubBookId: String, startsAt: String?, durationDays: Int?) {
        if (mutableState.value.product.clubs.isMutating) return
        val intent = sharedReadingRoundCreateIntent(clubId, clubBookId, startsAt, durationDays)
        val mutationId = mutationIdOrNull(intent) ?: return
        updateClubsState {
            it.copy(isMutating = true, sharedReadingErrors = it.sharedReadingErrors - clubId)
        }
        viewModelScope.launch {
            sessionRunCatching {
                productRepository.createSharedReadingRound(
                    clubId,
                    clubBookId,
                    startsAt,
                    durationDays,
                    mutationId,
                )
            }
                .onSuccess { round ->
                    mutationIntents.complete(intent)
                    mutableState.update { current ->
                        current.copy(
                            product = current.product.copy(
                                clubs = current.product.clubs.copy(
                                    isMutating = false,
                                    sharedReadingRounds = current.product.clubs.sharedReadingRounds +
                                        (clubId to listOf(round) + current.product.clubs.sharedReadingRounds[clubId]
                                            .orEmpty().filterNot { old -> old.id == round.id }),
                                    sharedReadingPolls = current.product.clubs.sharedReadingPolls +
                                        (clubId to current.product.clubs.sharedReadingPolls[clubId]
                                            .orEmpty().filterNot { poll -> poll.state == "open" }),
                                ),
                                toast = copy.text("sharedReadingBookSelected", current.language),
                            ),
                        )
                    }
                    loadProduct(force = true)
                }
                .onFailure { error ->
                    mutationIntents.fail(intent, error)
                    updateClubsState {
                        it.copy(
                            isMutating = false,
                            sharedReadingErrors = it.sharedReadingErrors +
                                (clubId to sharedReadingUpdateErrorMessage(
                                error,
                                mutableState.value.language,
                                copy,
                                copy.text("sharedReadingSelectFailed", mutableState.value.language),
                            )),
                        )
                    }
                }
        }
    }

    fun createSharedReadingPoll(clubId: String, clubBookIds: List<String>) {
        if (clubBookIds.size !in 2..4 || clubBookIds.distinct().size != clubBookIds.size) return
        if (mutableState.value.product.clubs.isMutating) return
        val intent = sharedReadingPollCreateIntent(clubId, clubBookIds)
        val mutationId = mutationIdOrNull(intent) ?: return
        updateClubsState {
            it.copy(isMutating = true, sharedReadingErrors = it.sharedReadingErrors - clubId)
        }
        viewModelScope.launch {
            sessionRunCatching { productRepository.createSharedReadingPoll(clubId, clubBookIds, mutationId) }
                .onSuccess { poll ->
                    mutationIntents.complete(intent)
                    mutableState.update { current ->
                        val retained = current.product.clubs.sharedReadingPolls[clubId]
                            .orEmpty().filterNot { it.id == poll.id || it.state == "open" }
                        current.copy(
                            product = current.product.copy(
                                clubs = current.product.clubs.copy(
                                    isMutating = false,
                                    sharedReadingPolls = current.product.clubs.sharedReadingPolls +
                                        (clubId to listOf(poll) + retained),
                                ),
                                toast = copy.text("sharedReadingPollStarted", current.language),
                            )
                        )
                    }
                }
                .onFailure { error ->
                    mutationIntents.fail(intent, error)
                    updateClubsState { state ->
                        state.copy(
                            isMutating = false,
                            sharedReadingErrors = state.sharedReadingErrors +
                                (clubId to sharedReadingUpdateErrorMessage(
                                error,
                                mutableState.value.language,
                                copy,
                                copy.text("sharedReadingPollCreateFailed", mutableState.value.language),
                            )),
                        )
                    }
                }
        }
    }

    fun castSharedReadingPollVote(clubId: String, pollId: String, clubBookId: String) {
        if (mutableState.value.product.clubs.isMutating) return
        val intent = sharedReadingPollVoteIntent(clubId, pollId, clubBookId)
        val mutationId = mutationIdOrNull(intent) ?: return
        updateClubsState {
            it.copy(isMutating = true, sharedReadingErrors = it.sharedReadingErrors - clubId)
        }
        viewModelScope.launch {
            sessionRunCatching {
                productRepository.castSharedReadingPollVote(clubId, pollId, clubBookId, mutationId)
            }.onSuccess { poll ->
                mutationIntents.complete(intent)
                mutableState.update { current ->
                    val polls = current.product.clubs.sharedReadingPolls[clubId].orEmpty()
                    current.copy(
                        product = current.product.copy(
                            clubs = current.product.clubs.copy(
                                isMutating = false,
                                sharedReadingPolls = current.product.clubs.sharedReadingPolls +
                                    (clubId to polls.map { if (it.id == poll.id) poll else it }
                                        .let { rows -> if (rows.none { it.id == poll.id }) listOf(poll) + rows else rows }),
                            ),
                            toast = copy.text("sharedReadingVoteSaved", current.language),
                        )
                    )
                }
            }.onFailure { error ->
                mutationIntents.fail(intent, error)
                updateClubsState { state ->
                    state.copy(
                        isMutating = false,
                        sharedReadingErrors = state.sharedReadingErrors +
                            (clubId to sharedReadingUpdateErrorMessage(
                            error,
                            mutableState.value.language,
                            copy,
                            copy.text("sharedReadingPollVoteFailed", mutableState.value.language),
                        )),
                    )
                }
            }
        }
    }

    fun cancelSharedReadingPoll(clubId: String, pollId: String) {
        if (mutableState.value.product.clubs.isMutating) return
        val intent = sharedReadingPollCancelIntent(clubId, pollId)
        val mutationId = mutationIdOrNull(intent) ?: return
        updateClubsState {
            it.copy(isMutating = true, sharedReadingErrors = it.sharedReadingErrors - clubId)
        }
        viewModelScope.launch {
            sessionRunCatching { productRepository.cancelSharedReadingPoll(clubId, pollId, mutationId) }
                .onSuccess {
                    mutationIntents.complete(intent)
                    mutableState.update { current ->
                        current.copy(
                            product = current.product.copy(
                                clubs = current.product.clubs.copy(
                                    isMutating = false,
                                    sharedReadingPolls = current.product.clubs.sharedReadingPolls +
                                        (clubId to current.product.clubs.sharedReadingPolls[clubId]
                                            .orEmpty().filterNot { it.id == pollId }),
                                ),
                                toast = copy.text("sharedReadingPollCanceled", current.language),
                            )
                        )
                    }
                }
                .onFailure { error ->
                    mutationIntents.fail(intent, error)
                    updateClubsState { state ->
                        state.copy(
                            isMutating = false,
                            sharedReadingErrors = state.sharedReadingErrors +
                                (clubId to sharedReadingUpdateErrorMessage(
                                error,
                                mutableState.value.language,
                                copy,
                                copy.text("sharedReadingPollCancelFailed", mutableState.value.language),
                            )),
                        )
                    }
                }
        }
    }

    fun patchSharedReadingRound(clubId: String, roundId: String, startsAt: String, durationDays: Int) {
        if (mutableState.value.product.clubs.isMutating) return
        val intent = sharedReadingRoundUpdateIntent(clubId, roundId, startsAt, durationDays)
        val mutationId = mutationIdOrNull(intent) ?: return
        updateClubsState {
            it.copy(isMutating = true, sharedReadingErrors = it.sharedReadingErrors - clubId)
        }
        viewModelScope.launch {
            sessionRunCatching {
                productRepository.patchSharedReadingRound(
                    clubId = clubId,
                    roundId = roundId,
                    startsAt = startsAt,
                    durationDays = durationDays,
                    mutationId = mutationId,
                )
            }.onSuccess { round ->
                mutationIntents.complete(intent)
                updateClubsState {
                    it.copy(
                        isMutating = false,
                        sharedReadingRounds = it.sharedReadingRounds +
                            (clubId to it.sharedReadingRounds[clubId].orEmpty().map { old ->
                                if (old.id == round.id) round else old
                            }),
                    )
                }
            }.onFailure { error ->
                mutationIntents.fail(intent, error)
                updateClubsState {
                    it.copy(
                        isMutating = false,
                        sharedReadingErrors = it.sharedReadingErrors +
                            (clubId to sharedReadingUpdateErrorMessage(
                                error,
                                mutableState.value.language,
                                copy,
                                copy.text("sharedReadingUpdateFailed", mutableState.value.language),
                            )),
                    )
                }
            }
        }
    }

    fun sharedReadingRoundAction(clubId: String, roundId: String, action: String, days: Int?) {
        if (mutableState.value.product.clubs.isMutating) return
        val intent = sharedReadingRoundActionIntent(clubId, roundId, action, days)
        val mutationId = mutationIdOrNull(intent) ?: return
        updateClubsState {
            it.copy(isMutating = true, sharedReadingErrors = it.sharedReadingErrors - clubId)
        }
        viewModelScope.launch {
            sessionRunCatching {
                when (action) {
                    "cancel" -> {
                        productRepository.cancelSharedReadingRound(clubId, roundId, mutationId)
                        null
                    }
                    "extend" -> productRepository.extendSharedReadingRound(
                        clubId,
                        roundId,
                        requireNotNull(days),
                        mutationId,
                    )
                    "start" -> productRepository.startSharedReadingRound(clubId, roundId, mutationId)
                    "finalize" -> productRepository.finalizeSharedReadingRound(clubId, roundId, mutationId)
                    else -> error("Unsupported Shared Reading action")
                }
            }.onSuccess { result ->
                mutationIntents.complete(intent)
                updateClubsState { state -> state.copy(isMutating = false) }
                if (action == "finalize" && result is SharedReadingRound) {
                    markClubBookPastRead(clubId, result.clubBookId, result.finalizedAt ?: result.deadlineAt)
                }
                loadSharedReadingRounds(clubId)
                if (action in setOf("start", "finalize")) {
                    loadProduct(force = true)
                }
            }.onFailure { error ->
                mutationIntents.fail(intent, error)
                updateClubsState {
                    it.copy(
                        isMutating = false,
                        sharedReadingErrors = it.sharedReadingErrors +
                            (clubId to sharedReadingUpdateErrorMessage(
                                error,
                                mutableState.value.language,
                                copy,
                                copy.text("sharedReadingUpdateFailed", mutableState.value.language),
                            )),
                    )
                }
            }
        }
    }

    private fun markClubBookPastRead(clubId: String, clubBookId: String, pastReadAt: String?) {
        mutableState.update { current ->
            val snapshot = current.product.clubs.snapshots[clubId] ?: return@update current
            val book = snapshot.books.firstOrNull { it.id == clubBookId } ?: return@update current
            current.copy(
                product = current.product.copy(
                    clubs = current.product.clubs.copy(
                        snapshots = current.product.clubs.snapshots + (
                            clubId to snapshot.copy(
                                books = snapshot.books.map {
                                    if (it.id == book.id) it.copy(
                                        state = "past_read",
                                        pastReadAt = pastReadAt,
                                        shelfGraceEndsAt = null,
                                    ) else it
                                },
                            )
                        ),
                    ),
                ),
            )
        }
    }

    fun selectPendingClubReading(clubId: String, readingId: String, selection: String, readingRecordId: String?) {
        if (mutableState.value.product.clubs.isMutating) return
        val intent = clubReadingCreateIntent(clubId, readingId, selection, readingRecordId)
        val mutationId = mutationIdOrNull(intent) ?: return
        updateClubsState {
            it.copy(isMutating = true, sharedReadingErrors = it.sharedReadingErrors - clubId)
        }
        viewModelScope.launch {
            sessionRunCatching {
                productRepository.selectPendingClubReading(
                    clubId,
                    readingId,
                    selection,
                    readingRecordId,
                    mutationId,
                )
            }.onSuccess { updated ->
                mutationIntents.complete(intent)
                updateClubsState { state -> state.copy(isMutating = false) }
                // The selection response is authoritative immediately. Install it in
                // every cached projection before starting the forced refresh so the
                // selected reader can continue while those requests run.
                installReturnedClubReading(clubId, readingId, updated)
                loadSharedReadingRounds(clubId, force = true)
                loadClub(clubId, force = true)
                loadProduct(force = true)
            }.onFailure { error ->
                mutationIntents.fail(intent, error)
                updateClubsState {
                    it.copy(
                        isMutating = false,
                        sharedReadingErrors = it.sharedReadingErrors +
                            (clubId to sharedReadingUpdateErrorMessage(
                                error,
                                mutableState.value.language,
                                copy,
                                copy.text("sharedReadingUpdateFailed", mutableState.value.language),
                            )),
                    )
                }
            }
        }
    }

    /**
     * Applies the complete response from `selectPendingClubReading` to cached Club
     * projections before the detail, round, and library refreshes begin.
     */
    private fun installReturnedClubReading(
        clubId: String,
        expectedReadingId: String,
        updated: ClubReading,
    ) {
        if (updated.id != expectedReadingId) return
        mutableState.update { current ->
            val snapshot = current.product.clubs.snapshots[clubId]
            if (snapshot == null) return@update current

            val existing = snapshot.readings.firstOrNull { it.id == expectedReadingId }
            if (existing != null &&
                (existing.clubMembershipId != updated.clubMembershipId ||
                    existing.clubBookId != updated.clubBookId)
            ) {
                // A response for a different identity must never overwrite the cached
                // row that owns this ClubReading id.
                return@update current
            }

            val readings = snapshot.readings.toMutableList()
            val index = readings.indexOfFirst { it.id == expectedReadingId }
            if (index >= 0) readings[index] = updated else readings += updated

            val rounds = current.product.clubs.sharedReadingRounds.mapValues { (_, values) ->
                values.map { round ->
                    if (round.readings.any { it.id == expectedReadingId }) {
                        round.copy(readings = round.readings.map { reading ->
                            if (reading.id == expectedReadingId) updated else reading
                        })
                    } else {
                        round
                    }
                }
            }

            current.copy(
                product = current.product.copy(
                    clubs = current.product.clubs.copy(
                        snapshots = current.product.clubs.snapshots + (
                            clubId to snapshot.copy(readings = readings)
                        ),
                        sharedReadingRounds = rounds,
                    )
                )
            )
        }
    }

    fun activateClubReading(clubId: String, readingId: String) {
        if (mutableState.value.product.clubs.isMutating) return
        val intent = clubReadingCreateIntent(clubId, readingId, "activate", null)
        val mutationId = mutationIdOrNull(intent) ?: return
        updateClubsState { it.copy(isMutating = true) }
        viewModelScope.launch {
            sessionRunCatching { productRepository.activateClubReading(clubId, readingId, mutationId) }
                .onSuccess {
                    mutationIntents.complete(intent)
                    mutableState.update { current ->
                        current.copy(
                            product = current.product.copy(
                                clubs = current.product.clubs.copy(isMutating = false),
                                toast = copy.text("clubReadingResumed", current.language),
                            )
                        )
                    }
                    loadProduct(force = true)
                }
                .onFailure { error ->
                    mutationIntents.fail(intent, error)
                    mutableState.update { current ->
                        current.copy(
                            product = current.product.copy(
                                clubs = current.product.clubs.copy(isMutating = false),
                                toast = copy.apiErrorMessage(
                                    code = ((error as? ApiCallException)?.failure as? ApiFailure.UnexpectedStatus)
                                        ?.code
                                        ?.rawValue,
                                    language = current.language,
                                    fallback = copy.text("clubReadingResumeFailed", current.language),
                                ),
                            )
                        )
                    }
                }
        }
    }

    private fun refreshClubAfterAcceptedMutation(clubId: String) {
        updateClubsState {
            it.copy(
                acceptedMutationRefreshClubIds = it.acceptedMutationRefreshClubIds + clubId,
                detailErrors = it.detailErrors - clubId,
            )
        }
        loadClub(clubId, force = true)
    }

    fun updateCreateClubName(value: String) = updateClubsState { it.copy(createName = value, createError = null) }
    fun updateCreateClubDescription(value: String) = updateClubsState {
        it.copy(createDescription = value, createError = null)
    }
    fun setCreateClubAllowsReadingImport(value: Boolean) = updateClubsState {
        it.copy(createAllowsReadingImport = value)
    }

    fun setCreateClubReadingRules(readingMode: String, durationDays: Int, lateJoinPolicy: String) =
        updateClubsState {
            it.copy(
                createReadingMode = readingMode,
                createSharedReadingDurationDays = durationDays,
                createLateJoinPolicy = lateJoinPolicy,
            )
        }

    fun selectCreateClubImage(data: ByteArray) = prepareClubImage(null, data)

    fun removeCreateClubImage() = updateClubsState {
        it.copy(createImageReference = null, imageErrors = it.imageErrors - CREATE_CLUB_IMAGE_KEY)
    }

    fun selectClubSettingsImage(clubId: String, data: ByteArray) = prepareClubImage(clubId, data)

    fun removeClubSettingsImage(clubId: String) = updateClubsState {
        it.copy(
            settingsImageReferences = it.settingsImageReferences + (clubId to null),
            imageErrors = it.imageErrors - clubId,
        )
    }

    /** Updates the one active Club settings draft without tying it to a sheet subtree. */
    fun updateClubSettingsDraft(draft: ClubSettingsDraft) {
        mutableState.update { current ->
            val activeDraft = current.product.clubs.settingsDraft
            if (activeDraft?.clubId != draft.clubId) return@update current
            current.copy(
                product = current.product.copy(
                    clubs = current.product.clubs.copy(settingsDraft = draft),
                ),
            )
        }
    }

    fun createClub() {
        val clubs = mutableState.value.product.clubs
        if (clubs.isCreating) return
        val name = clubs.createName.trim()
        if (name.isEmpty()) {
            updateClubsState { it.copy(createError = copy.text("enterName", mutableState.value.language)) }
            return
        }
        val intent = clubCreateIntent()
        val mutationId = mutationIdOrNull(intent) ?: return
        updateClubsState { it.copy(isCreating = true, createError = null) }
        viewModelScope.launch {
            sessionRunCatching {
                val club = productRepository.createClub(
                    name = name,
                    description = clubs.createDescription.trim().ifBlank { null },
                    image = clubs.createImageReference,
                    readingMode = clubs.createReadingMode,
                    sharedReadingDurationDays = clubs.createSharedReadingDurationDays,
                    lateJoinPolicy = clubs.createLateJoinPolicy,
                    allowsReadingImport = clubs.createAllowsReadingImport,
                    mutationId = mutationId,
                )
                club
            }.onSuccess { club ->
                mutationIntents.complete(intent)
                clubRemovalGenerations.remove(club.id)
                mutableState.update { current ->
                    current.copy(
                        selectedTab = AppTab.Clubs,
                        detailRoute = AppRoute.Club(club.id),
                        detailBackStack = emptyList(),
                        product = current.product.copy(
                            library = current.product.library.copy(
                                clubs = upsertClub(current.product.library.clubs, club, front = true)
                            ),
                            clubs = current.product.clubs.copy(
                                isCreating = false,
                                createName = "",
                                createDescription = "",
                                createImageReference = null,
                                createAllowsReadingImport = true,
                                createReadingMode = "shared_reading",
                                createSharedReadingDurationDays = 30,
                                createLateJoinPolicy = "join_current",
                                imageErrors = current.product.clubs.imageErrors - CREATE_CLUB_IMAGE_KEY,
                                createError = null,
                                departedClubIds = current.product.clubs.departedClubIds - club.id,
                            ),
                            toast = copy.text("savedToast", current.language),
                        )
                    )
                }
                loadClub(club.id, force = true)
            }.onFailure { error ->
                mutationIntents.fail(intent, error)
                updateClubsState {
                    it.copy(
                        isCreating = false,
                        createError = clubError(error, mutableState.value.language, "clubCreateFailed"),
                    )
                }
            }
        }
    }

    fun updateInvitationToken(value: String) = updateClubsState {
        it.copy(invitationToken = value, invitationError = null)
    }

    fun acceptInvitation(tokenOverride: String? = null) {
        val currentState = mutableState.value
        val token = (tokenOverride ?: currentState.product.clubs.invitationToken).trim()
        if (currentState.product.clubs.isAcceptingInvitation) return
        if (!InvitationTokenPolicy.isValid(token)) {
            updateClubsState { it.copy(invitationError = copy.text("clubEnterFailed", mutableState.value.language)) }
            return
        }
        if (isClubLimitReachedForFreeTier(currentState.product.library.clubs.size)) {
            showSheet(ProductSheet.ClubLimit)
            return
        }
        val intent = invitationAcceptIntent(token)
        val mutationId = beginInvitationMutation(
            mutationId = { mutationIdOrNull(intent) },
            setBusy = { updateClubsState { it.copy(isAcceptingInvitation = true, invitationError = null) } },
        ) ?: return
        viewModelScope.launch {
            sessionRunCatching { productRepository.acceptInvitation(token, mutationId) }
                .onSuccess { club ->
                    if (mutableState.value.product.clubs.invitationToken != token) {
                        mutationIntents.abandon(intent)
                        updateClubsState { it.copy(isAcceptingInvitation = false) }
                        return@onSuccess
                    }
                    mutationIntents.complete(intent)
                    invitationAuthenticationHandoffs.remove(token)
                    clubRemovalGenerations.remove(club.id)
                    mutableState.update { current ->
                        val feedbackToken = current.product.clubs.acceptedFeedbackToken + 1L
                        val clubName = club.visibleName
                            ?: copy.text("clubRestrictedFallback", current.language)
                        current.copy(
                            selectedTab = AppTab.Clubs,
                            detailRoute = AppRoute.Club(club.id),
                            detailBackStack = emptyList(),
                            product = current.product.copy(
                                library = current.product.library.copy(
                                    clubs = upsertClub(current.product.library.clubs, club, front = true)
                                ),
                                clubs = current.product.clubs.copy(
                                    invitationToken = "",
                                    invitationIsInbound = false,
                                    isAcceptingInvitation = false,
                                    invitationError = null,
                                    departedClubIds = current.product.clubs.departedClubIds - club.id,
                                    acceptedFeedbackClubId = club.id,
                                    acceptedFeedbackToken = feedbackToken,
                                ),
                                sheet = null,
                                sheetBackStack = emptyList(),
                                toast = copy.text(
                                    "clubJoinedToast",
                                    current.language,
                                    parameters = mapOf("clubName" to clubName),
                                ),
                            )
                        )
                    }
                    // Joining triggers backend-owned past-read imports. Refresh the
                    // personal product as well as the club detail so imported books
                    // and pending confirmations are visible immediately.
                    loadProduct(force = true)
                    loadClub(club.id, force = true)
                }
                .onFailure { error ->
                    if (mutableState.value.product.clubs.invitationToken != token) {
                        mutationIntents.abandon(intent)
                        updateClubsState { it.copy(isAcceptingInvitation = false) }
                        return@onFailure
                    }
                    val status = ((error as? ApiCallException)?.failure as? ApiFailure.UnexpectedStatus)?.status
                    if (status == 401) {
                        if (!invitationAuthenticationHandoffs.add(token)) {
                            mutationIntents.complete(intent)
                            updateClubsState {
                                it.copy(
                                    isAcceptingInvitation = false,
                                    invitationError = copy.text("clubEnterFailed", mutableState.value.language),
                                )
                            }
                        } else {
                            pendingInvitationToken = token
                            updateClubsState { it.copy(isAcceptingInvitation = false) }
                            mutableState.update { current -> current.copy(session = SessionState.SignedOut) }
                        }
                    } else {
                        mutationIntents.fail(intent, error)
                        updateClubsState {
                            it.copy(
                                isAcceptingInvitation = false,
                                invitationError = clubError(error, mutableState.value.language, "clubEnterFailed"),
                            )
                        }
                        if (isUserClubLimitReached(error)) {
                            showSheet(ProductSheet.ClubLimit)
                        }
                    }
                }
        }
    }

    fun issueInvitation(clubId: String) {
        if (mutableState.value.product.clubs.isMutating) return
        val intent = invitationIssueIntent(clubId)
        val mutationId = beginInvitationMutation(
            mutationId = { mutationIdOrNull(intent) },
            setBusy = { setClubMutation(active = true) },
        ) ?: return
        viewModelScope.launch {
            sessionRunCatching { productRepository.createInvitation(clubId, mutationId) }
                .onSuccess { issued ->
                    mutationIntents.complete(intent)
                    mutableState.update { current ->
                        current.copy(
                            product = current.product.copy(
                                clubs = current.product.clubs.copy(
                                    isMutating = false,
                                    issuedInvitations = current.product.clubs.issuedInvitations + (clubId to issued),
                                    mutationMessage = null,
                                    mutationErrorCode = null,
                                )
                            )
                        )
                    }
                }
                .onFailure {
                    mutationIntents.fail(intent, it)
                    setClubFailure(it, "clubInviteFailed")
                }
        }
    }

    fun loadInvitations(clubId: String) {
        val generation = (invitationLoadGenerations[clubId] ?: 0L) + 1L
        invitationLoadGenerations[clubId] = generation
        val capturedSessionGeneration = sessionGeneration
        updateClubsState {
            it.copy(
                invitationLoadingClubIds = it.invitationLoadingClubIds + clubId,
                invitationNotices = it.invitationNotices - clubId,
            )
        }
        viewModelScope.launch {
            sessionRunCatching { productRepository.listInvitations(clubId) }
                .onSuccess { rows ->
                    val orderedRows = rows
                        .distinctBy(ClubInvitation::id)
                        .sortedWith(
                            compareByDescending<ClubInvitation> {
                                runCatching { Instant.parse(it.createdAt) }.getOrNull() ?: Instant.MIN
                            }.thenByDescending(ClubInvitation::id)
                        )
                    updateClubsState {
                        if (capturedSessionGeneration != sessionGeneration ||
                            invitationLoadGenerations[clubId] != generation
                        ) it else it.copy(
                            invitationRows = it.invitationRows + (clubId to orderedRows),
                            invitationLoadingClubIds = it.invitationLoadingClubIds - clubId,
                            invitationNotices = it.invitationNotices - clubId,
                        )
                    }
                }
                .onFailure { error ->
                    if (capturedSessionGeneration != sessionGeneration ||
                        invitationLoadGenerations[clubId] != generation
                    ) return@onFailure
                    val hasRows = mutableState.value.product.clubs.invitationRows[clubId] != null
                    updateClubsState {
                        it.copy(
                            invitationLoadingClubIds = it.invitationLoadingClubIds - clubId,
                            invitationNotices = it.invitationNotices + (
                                clubId to copy.apiErrorMessage(
                                    code = ((error as? ApiCallException)?.failure as? ApiFailure.UnexpectedStatus)
                                        ?.code
                                        ?.rawValue,
                                    language = mutableState.value.language,
                                    fallback = copy.text(
                                        if (hasRows) "clubInvitationsRefreshFailed" else "clubInvitationsInitialFailed",
                                        mutableState.value.language,
                                    ),
                                )
                            )
                        )
                    }
                }
        }
    }

    fun revokeInvitation(clubId: String, invitationId: String) {
        val row = mutableState.value.product.clubs.invitationRows[clubId]
            ?.firstOrNull { it.id == invitationId }
        if (row?.isOpen != true) return
        if (mutableState.value.product.clubs.isMutating) return
        val intent = invitationRevokeIntent(clubId, invitationId)
        val mutationId = beginInvitationMutation(
            mutationId = { mutationIdOrNull(intent) },
            setBusy = { setClubMutation(active = true) },
        ) ?: return
        viewModelScope.launch {
            sessionRunCatching { productRepository.revokeInvitation(clubId, invitationId, mutationId) }
                .onSuccess { returned ->
                    mutationIntents.complete(intent)
                    updateClubsState { state ->
                        state.copy(
                            isMutating = false,
                            invitationRows = state.invitationRows + (
                                clubId to state.invitationRows[clubId].orEmpty().map {
                                    if (it.id == returned.id) returned else it
                                }
                            ),
                            mutationMessage = null,
                            mutationErrorCode = null,
                        )
                    }
                    closeAllSheets()
                    showToast("clubInvitationRevokedToast")
                }
                .onFailure {
                    mutationIntents.fail(intent, it)
                    setClubFailure(it, "clubInvitationRevokeFailed")
                }
        }
    }

    /** Loads the book-wide owner PageReaction projection without requesting media bytes. */
    fun loadUserBookReactions(userBookId: String, force: Boolean = false) {
        if (mutableState.value.session !is SessionState.Authenticated) return
        val current = mutableState.value.reactions
        if (!force && userBookId in current.ownerLoadingIds) return
        if (!force && current.ownerRows.containsKey(userBookId)) return
        val generation = (userBookReactionLoadGenerations[userBookId] ?: 0L) + 1L
        userBookReactionLoadGenerations[userBookId] = generation
        val capturedSessionGeneration = sessionGeneration
        if (force) userBookReactionJobs[userBookId]?.cancel()
        mutableState.update { state ->
            state.copy(
                reactions = state.reactions.copy(
                    ownerLoadingIds = state.reactions.ownerLoadingIds + userBookId,
                    ownerErrors = state.reactions.ownerErrors - userBookId,
                )
            )
        }
        val job = viewModelScope.launch {
            sessionRunCatching { productRepository.listUserBookPageReactions(userBookId) }
                .onSuccess { rows ->
                    mutableState.update { state ->
                        if (capturedSessionGeneration != sessionGeneration ||
                            userBookReactionLoadGenerations[userBookId] != generation
                        ) return@update state
                        state.copy(
                            reactions = state.reactions.copy(
                                ownerRows = state.reactions.ownerRows + (userBookId to rows.distinctBy(APIUserBookPageReaction::reactionId)),
                                ownerLoadingIds = state.reactions.ownerLoadingIds - userBookId,
                                ownerErrors = state.reactions.ownerErrors - userBookId,
                            )
                        )
                    }
                }
                .onFailure { error ->
                    mutableState.update { state ->
                        if (capturedSessionGeneration != sessionGeneration ||
                            userBookReactionLoadGenerations[userBookId] != generation
                        ) return@update state
                        state.copy(
                            reactions = state.reactions.copy(
                                ownerLoadingIds = state.reactions.ownerLoadingIds - userBookId,
                                ownerErrors = state.reactions.ownerErrors + (
                                    userBookId to clubError(error, state.language, "reactionsLoadFailed")
                                ),
                            )
                        )
                    }
                }
        }
        userBookReactionJobs[userBookId] = job
        job.invokeOnCompletion {
            if (userBookReactionJobs[userBookId] === job) userBookReactionJobs.remove(userBookId)
        }
    }

    /** Loads the book-wide ClubBook PageReaction projection without requesting media bytes. */
    fun loadClubBookReactions(clubId: String, clubBookId: String, force: Boolean = false) {
        if (mutableState.value.session !is SessionState.Authenticated) return
        val key = "$clubId:$clubBookId"
        val current = mutableState.value.reactions
        if (!force && key in current.clubLoadingKeys) return
        if (!force && current.clubRows.containsKey(key)) return
        val generation = (clubBookReactionLoadGenerations[key] ?: 0L) + 1L
        clubBookReactionLoadGenerations[key] = generation
        val capturedSessionGeneration = sessionGeneration
        if (force) clubBookReactionJobs[key]?.cancel()
        mutableState.update { state ->
            state.copy(
                reactions = state.reactions.copy(
                    clubLoadingKeys = state.reactions.clubLoadingKeys + key,
                    clubErrors = state.reactions.clubErrors - key,
                )
            )
        }
        val job = viewModelScope.launch {
            sessionRunCatching { productRepository.listClubBookPageReactions(clubId, clubBookId) }
                .onSuccess { rows ->
                    mutableState.update { state ->
                        if (capturedSessionGeneration != sessionGeneration ||
                            clubBookReactionLoadGenerations[key] != generation
                        ) return@update state
                        state.copy(
                            reactions = state.reactions.copy(
                                clubRows = state.reactions.clubRows + (
                                    key to rows.distinctBy(APIClubBookPageReaction::reactionId)
                                ),
                                clubLoadingKeys = state.reactions.clubLoadingKeys - key,
                                clubErrors = state.reactions.clubErrors - key,
                            )
                        )
                    }
                }
                .onFailure { error ->
                    mutableState.update { state ->
                        if (capturedSessionGeneration != sessionGeneration ||
                            clubBookReactionLoadGenerations[key] != generation
                        ) return@update state
                        state.copy(
                            reactions = state.reactions.copy(
                                clubLoadingKeys = state.reactions.clubLoadingKeys - key,
                                clubErrors = state.reactions.clubErrors + (
                                    key to clubError(error, state.language, "reactionsLoadFailed")
                                ),
                            )
                        )
                    }
                }
        }
        clubBookReactionJobs[key] = job
        job.invokeOnCompletion {
            if (clubBookReactionJobs[key] === job) clubBookReactionJobs.remove(key)
        }
    }

    /**
     * Invalidates every cached Club projection after an owner mutation. The public Club DTO does
     * not carry the owner's audience, so keeping any cached row past an accepted delete or Hide
     * would make a later Club-tab visit able to resurrect private content. Rows stay visible while
     * the authoritative refresh is pending; a known reaction ID is removed immediately.
     */
    private fun invalidateCachedClubPageReactionFeeds(reactionId: String? = null) {
        val cachedKeys = (
            clubBookReactionLoadGenerations.keys +
                clubBookReactionJobs.keys +
                mutableState.value.reactions.clubRows.keys
            ).toSet()
        if (cachedKeys.isEmpty()) return

        cachedKeys.forEach { key ->
            clubBookReactionJobs[key]?.cancel()
            clubBookReactionLoadGenerations[key] = (clubBookReactionLoadGenerations[key] ?: 0L) + 1L
        }
        mutableState.update { state ->
            val filteredRows = if (reactionId == null) {
                state.reactions.clubRows
            } else {
                state.reactions.clubRows.mapValues { (_, rows) ->
                    rows.filterNot { it.reactionId == reactionId }
                }
            }
            state.copy(reactions = state.reactions.copy(clubRows = filteredRows))
        }
        cachedKeys.forEach { key ->
            val separator = key.indexOf(':')
            if (separator > 0 && separator < key.lastIndex) {
                loadClubBookReactions(
                    clubId = key.substring(0, separator),
                    clubBookId = key.substring(separator + 1),
                    force = true,
                )
            }
        }
    }

    /** Loads protected PageReaction media using the immutable range start and current session. */
    suspend fun loadPageReactionMedia(request: PageReactionMediaRequest): ByteArray? {
        if (mutableState.value.session !is SessionState.Authenticated) return null
        if (!request.target.isOwner && !request.target.isClub) return null
        val capturedSessionGeneration = sessionGeneration
        val response = if (request.target.isOwner) {
            productRepository.getUserBookPageReactionMedia(
                userBookId = request.target.userBookId!!,
                bookPage = request.bookPage,
                reactionId = request.reactionId,
            )
        } else {
            productRepository.getClubBookPageReactionMedia(
                clubId = request.target.clubId!!,
                clubBookId = request.target.clubBookId!!,
                bookPage = request.bookPage,
                reactionId = request.reactionId,
            )
        }
        if (capturedSessionGeneration != sessionGeneration) return null
        return response.bytes.takeIf { it.isNotEmpty() && it.size <= PAGE_REACTION_MAX_MEDIA_BYTES }
    }

    /** Publishes exactly one PageReaction, preserving the range and content union. */
    fun savePageReaction(request: PageReactionCreateRequest) {
        val current = mutableState.value
        if (current.session !is SessionState.Authenticated) return
        if (!request.target.isOwner && !request.target.isClub) return
        if (request.target.isOwner && request.target.userBookId in current.product.library.mutatingIds) return
        val ownerEntry = request.target.userBookId?.let { id ->
            current.product.library.entries.firstOrNull { it.id == id }
        }
        val ownerReactionFeedLoaded = request.target.userBookId?.let { id ->
            id in current.reactions.ownerRows &&
                id !in current.reactions.ownerLoadingIds &&
                id !in current.reactions.ownerErrors
        } == true
        val hasExistingOwnerReaction = ownerEntry?.noteAnnotations.orEmpty().any { it.reaction != null } ||
            request.target.userBookId?.let { id -> current.reactions.ownerRows[id].orEmpty().isNotEmpty() } == true
        val alreadyCelebrated = request.target.userBookId?.let { id ->
            id in current.reactions.firstReactionCelebratedUserBookIds
        } == true
        val celebrateFirstReaction = shouldCelebrateFirstReaction(
            hasPersonalBook = request.target.isOwner,
            ownerAnnotationsLoaded = ownerEntry?.userBook?.annotations != null,
            ownerPageReactionsLoaded = ownerReactionFeedLoaded,
            hasExistingReaction = hasExistingOwnerReaction,
            alreadyCelebrated = alreadyCelebrated,
        )
        val pageCount = ownerEntry?.pageCount ?: request.target.clubBookId?.let { clubBookId ->
            request.target.clubId?.let { clubId ->
                current.product.clubs.snapshots[clubId]?.books?.firstOrNull { it.id == clubBookId }?.book?.pageCount
            }
        } ?: 0
        if (!validPageReactionRange(request.bookPage, request.bookPageEnd, pageCount)) {
            request.target.userBookId?.let { id ->
                setLibraryError(id, copy.text("reactionsSaveFailed", current.language))
                showToast("reactionsSaveFailed")
            }
            return
        }
        val normalizedClubBookIds = request.clubBookIds.distinct().sorted()
        if (request.visibility == PageReactionVisibility.Club && normalizedClubBookIds.isEmpty()) return
        if (request.visibility != PageReactionVisibility.Club && normalizedClubBookIds.isNotEmpty()) return
        val intent = pageReactionCreateIntent(
            target = request.target.key,
            bookPage = request.bookPage,
            bookPageEnd = request.bookPageEnd,
            content = request.content,
            visibility = request.visibility.wireValue,
            clubBookIds = normalizedClubBookIds,
        )
        val mutationId = mutationIdOrNull(intent) ?: return
        setPageReactionMutation(request.target.key, active = true)
        request.target.userBookId?.let { setLibraryMutation(it, true) }
        viewModelScope.launch {
            sessionRunCatching {
                if (request.target.isOwner) {
                    productRepository.createUserBookPageReaction(
                        userBookId = request.target.userBookId!!,
                        bookPage = request.bookPage,
                        bookPageEnd = request.bookPageEnd,
                        content = request.content,
                        visibility = request.visibility,
                        clubBookIds = normalizedClubBookIds,
                        mutationId = mutationId,
                    ).let { PageReactionCreateResult.Owner(it) }
                } else {
                    productRepository.createClubBookPageReaction(
                        clubId = request.target.clubId!!,
                        clubBookId = request.target.clubBookId!!,
                        bookPage = request.bookPage,
                        bookPageEnd = request.bookPageEnd,
                        content = request.content,
                        visibility = request.visibility,
                        clubBookIds = normalizedClubBookIds,
                        mutationId = mutationId,
                    ).let { PageReactionCreateResult.Club(it) }
                }
            }.onSuccess { created ->
                mutationIntents.complete(intent)
                setPageReactionMutation(request.target.key, active = false)
                when (created) {
                    is PageReactionCreateResult.Owner -> {
                        val id = request.target.userBookId!!
                        mutableState.update { state ->
                            state.copy(
                                reactions = state.reactions.copy(
                                    ownerRows = state.reactions.ownerRows + (
                                        id to (state.reactions.ownerRows[id].orEmpty()
                                            .filterNot { it.reactionId == created.value.reactionId } + created.value)
                                    ),
                                    firstReactionCelebratedUserBookIds = if (celebrateFirstReaction) {
                                        state.reactions.firstReactionCelebratedUserBookIds + id
                                    } else {
                                        state.reactions.firstReactionCelebratedUserBookIds
                                    },
                                )
                            )
                        }
                        invalidateCachedClubPageReactionFeeds(created.value.reactionId)
                        loadUserBookReactions(id, force = true)
                        finishLibraryMutation(
                            id,
                            copy.text(
                                if (celebrateFirstReaction) "reactionsFirstSaved" else "reactionsSaved",
                                mutableState.value.language,
                            ),
                        )
                    }
                    is PageReactionCreateResult.Club -> {
                        loadClubBookReactions(request.target.clubId!!, request.target.clubBookId!!, force = true)
                        showToast("reactionsSaved")
                    }
                }
            }.onFailure { error ->
                mutationIntents.fail(intent, error)
                setPageReactionMutation(
                    request.target.key,
                    active = false,
                    error = copy.apiErrorMessage(
                        code = ((error as? ApiCallException)?.failure as? ApiFailure.UnexpectedStatus)?.code?.rawValue,
                        language = mutableState.value.language,
                        fallback = copy.text("reactionsSaveFailed", mutableState.value.language),
                    ),
                )
                request.target.userBookId?.let { id ->
                    setLibraryError(id, error, "reactionsSaveFailed")
                    showToast("reactionsSaveFailed")
                }
            }
        }
    }

    fun deletePageReaction(request: PageReactionMutationRequest) {
        val current = mutableState.value
        if (current.session !is SessionState.Authenticated) return
        val ownerId = request.target.userBookId
        if (ownerId != null && ownerId in current.product.library.mutatingIds) return
        val intent = pageReactionDeleteIntent(request.target.key, request.bookPage, request.reactionId)
        val mutationId = mutationIdOrNull(intent) ?: return
        setPageReactionMutation(request.target.key, active = true)
        ownerId?.let { setLibraryMutation(it, true) }
        viewModelScope.launch {
            sessionRunCatching {
                if (request.target.isOwner) {
                    productRepository.deleteUserBookPageReaction(
                        userBookId = request.target.userBookId!!,
                        bookPage = request.bookPage,
                        reactionId = request.reactionId,
                        mutationId = mutationId,
                    )
                } else {
                    productRepository.deleteClubBookPageReaction(
                        clubId = request.target.clubId!!,
                        clubBookId = request.target.clubBookId!!,
                        bookPage = request.bookPage,
                        reactionId = request.reactionId,
                        mutationId = mutationId,
                    )
                }
            }.onSuccess {
                mutationIntents.complete(intent)
                setPageReactionMutation(request.target.key, active = false)
                mutableState.update { state ->
                    state.copy(
                        reactions = if (request.target.isOwner) {
                            state.reactions.copy(
                                ownerRows = state.reactions.ownerRows + (
                                    ownerId!! to state.reactions.ownerRows[ownerId].orEmpty()
                                        .filterNot { it.reactionId == request.reactionId }
                                )
                            )
                        } else {
                            state.reactions.copy(
                                clubRows = state.reactions.clubRows + (
                                    request.target.key to state.reactions.clubRows[request.target.key].orEmpty()
                                        .filterNot { it.reactionId == request.reactionId }
                                )
                            )
                        }
                    )
                }
                if (request.target.isOwner) {
                    invalidateCachedClubPageReactionFeeds(request.reactionId)
                    loadUserBookReactions(request.target.userBookId!!, force = true)
                } else {
                    loadClubBookReactions(request.target.clubId!!, request.target.clubBookId!!, force = true)
                }
                ownerId?.let { finishLibraryMutation(it, copy.text("reactionsDeleted", mutableState.value.language)) }
                    ?: showToast("reactionsDeleted")
            }.onFailure { error ->
                mutationIntents.fail(intent, error)
                setPageReactionMutation(
                    request.target.key,
                    active = false,
                    error = copy.apiErrorMessage(
                        code = ((error as? ApiCallException)?.failure as? ApiFailure.UnexpectedStatus)?.code?.rawValue,
                        language = mutableState.value.language,
                        fallback = copy.text("reactionsDeleteFailed", mutableState.value.language),
                    ),
                )
                ownerId?.let {
                    setLibraryError(it, error, "reactionsDeleteFailed")
                    showToast("reactionsDeleteFailed")
                }
            }
        }
    }

    /**
     * Hides the viewer's reaction from one ClubBook. Club projections intentionally omit the
     * owner's audience IDs, so this resolves the matching personal UserBook and owner feed before
     * deriving the one audience update. Missing identity, owner data, or eligible targets fails
     * closed rather than guessing a destructive mutation.
     */
    fun hidePageReactionFromClub(request: PageReactionHideRequest) {
        val current = mutableState.value
        if (current.session !is SessionState.Authenticated || !request.target.isClub) return
        val clubId = request.target.clubId ?: return
        val clubBookId = request.target.clubBookId ?: return
        if (request.target.key in current.reactions.mutatingKeys) return

        val intentKey = request.target.key
        setPageReactionMutation(intentKey, active = true)
        var resolvedOwnerUserBookId: String? = null
        var resolvedIntent: MutationIntent? = null
        val capturedSessionGeneration = sessionGeneration
        viewModelScope.launch {
            sessionRunCatching {
                val initial = mutableState.value
                val snapshot = initial.product.clubs.snapshots[clubId] ?: productRepository
                    .getClubSnapshot(clubId)
                    .also { fetched ->
                        mutableState.update { state ->
                            if (capturedSessionGeneration != sessionGeneration) return@update state
                            state.copy(
                                product = state.product.copy(
                                    clubs = state.product.clubs.copy(
                                        snapshots = state.product.clubs.snapshots + (clubId to fetched),
                                    )
                                )
                            )
                        }
                    }
                val clubBook = snapshot.books.firstOrNull { it.id == clubBookId }
                    ?: error("PageReaction ClubBook is unavailable")
                var owner = initial.product.library.entries.firstOrNull {
                    catalogBooksMatch(it.book, clubBook.book)
                }?.userBook
                if (owner == null) {
                    owner = productRepository.listUserBooks().firstOrNull {
                        catalogBooksMatch(it.book, clubBook.book)
                    }
                }
                val ownerUserBook = owner ?: error("PageReaction owner UserBook is unavailable")
                resolvedOwnerUserBookId = ownerUserBook.id

                // Always fetch the owner projection for this destructive action. The Club row's
                // visibility is a public projection and cannot establish the real audience.
                val ownerRows = productRepository.listUserBookPageReactions(ownerUserBook.id)
                val ownedReaction = ownerRows.firstOrNull {
                    it.reactionId == request.reactionId && it.bookPage == request.bookPage
                } ?: error("PageReaction owner projection is unavailable")
                val audienceOptions = resolvePageReactionAudienceOptions(
                    book = ownerUserBook.book,
                    capturedSessionGeneration = capturedSessionGeneration,
                )
                val audience = pageReactionAudienceAfterHidingFromClub(
                    reaction = ownedReaction,
                    clubBookId = clubBookId,
                    eligibleClubBookIds = audienceOptions.map(ClubBookAudienceOption::clubBookId),
                ) ?: error("PageReaction audience cannot hide this ClubBook")
                val mutationIntent = pageReactionAudienceIntent(
                    target = PageReactionTarget(userBookId = ownerUserBook.id).key,
                    bookPage = ownedReaction.bookPage,
                    reactionId = ownedReaction.reactionId,
                    visibility = audience.first.wireValue,
                    clubBookIds = audience.second,
                )
                resolvedIntent = mutationIntent
                val mutationId = mutationIdOrNull(mutationIntent)
                    ?: error("PageReaction mutation needs reconciliation")
                setLibraryMutation(ownerUserBook.id, true)
                val resolution = PageReactionHideResolution(
                    ownerUserBookId = ownerUserBook.id,
                    ownerRows = ownerRows,
                    intent = mutationIntent,
                    mutationId = mutationId,
                    visibility = audience.first,
                    clubBookIds = audience.second,
                )
                if (capturedSessionGeneration != sessionGeneration) {
                    null
                } else {
                    val updated = productRepository.updateUserBookPageReactionAudience(
                        userBookId = resolution.ownerUserBookId,
                        bookPage = request.bookPage,
                        reactionId = request.reactionId,
                        visibility = resolution.visibility,
                        clubBookIds = resolution.clubBookIds,
                        mutationId = resolution.mutationId,
                    )
                    if (capturedSessionGeneration == sessionGeneration) resolution to updated else null
                }
            }.onSuccess { resolution ->
                val (hideResolution, updated) = resolution ?: return@onSuccess
                mutationIntents.complete(hideResolution.intent)
                resolvedIntent = null
                setPageReactionMutation(intentKey, active = false)
                mutableState.update { state ->
                    val currentOwnerRows = state.reactions.ownerRows[hideResolution.ownerUserBookId]
                    val ownerRows = (currentOwnerRows ?: hideResolution.ownerRows)
                        .filterNot { it.reactionId == updated.reactionId } + updated
                    state.copy(
                        reactions = state.reactions.copy(
                            ownerRows = state.reactions.ownerRows + (
                                hideResolution.ownerUserBookId to ownerRows
                            )
                        )
                    )
                }
                invalidateCachedClubPageReactionFeeds(updated.reactionId)
                loadUserBookReactions(hideResolution.ownerUserBookId, force = true)
                finishLibraryMutation(
                    hideResolution.ownerUserBookId,
                    copy.text("reactionsHidden", mutableState.value.language),
                )
            }.onFailure { error ->
                resolvedIntent?.let { mutationIntents.fail(it, error) }
                setPageReactionMutation(
                    intentKey,
                    active = false,
                    error = copy.apiErrorMessage(
                        code = ((error as? ApiCallException)?.failure as? ApiFailure.UnexpectedStatus)
                            ?.code?.rawValue,
                        language = mutableState.value.language,
                        fallback = copy.text("reactionsHideFailed", mutableState.value.language),
                    ),
                )
                resolvedOwnerUserBookId?.let { ownerId ->
                    setLibraryError(ownerId, error, "reactionsHideFailed")
                }
                showToast("reactionsHideFailed")
            }
        }
    }

    fun updatePageReactionAudience(request: PageReactionAudienceUpdateRequest) {
        val ownerId = request.target.userBookId
        val current = mutableState.value
        if (current.session !is SessionState.Authenticated || ownerId == null) return
        if (ownerId in current.product.library.mutatingIds) return
        val normalizedClubBookIds = request.clubBookIds.distinct().sorted()
        if (request.visibility == PageReactionVisibility.Club && normalizedClubBookIds.isEmpty()) return
        if (request.visibility != PageReactionVisibility.Club && normalizedClubBookIds.isNotEmpty()) return
        val intent = pageReactionAudienceIntent(
            target = request.target.key,
            bookPage = request.bookPage,
            reactionId = request.reactionId,
            visibility = request.visibility.wireValue,
            clubBookIds = normalizedClubBookIds,
        )
        val mutationId = mutationIdOrNull(intent) ?: return
        setPageReactionMutation(request.target.key, active = true)
        setLibraryMutation(ownerId, true)
        viewModelScope.launch {
            sessionRunCatching {
                productRepository.updateUserBookPageReactionAudience(
                    userBookId = ownerId,
                    bookPage = request.bookPage,
                    reactionId = request.reactionId,
                    visibility = request.visibility,
                    clubBookIds = normalizedClubBookIds,
                    mutationId = mutationId,
                )
            }.onSuccess { updated ->
                mutationIntents.complete(intent)
                setPageReactionMutation(request.target.key, active = false)
                mutableState.update { state ->
                    state.copy(
                        reactions = state.reactions.copy(
                            ownerRows = state.reactions.ownerRows + (
                                ownerId to (state.reactions.ownerRows[ownerId].orEmpty()
                                    .filterNot { it.reactionId == updated.reactionId } + updated)
                            )
                        )
                    )
                }
                invalidateCachedClubPageReactionFeeds(updated.reactionId)
                loadUserBookReactions(ownerId, force = true)
                finishLibraryMutation(ownerId, copy.text("reactionsPrivacySaved", mutableState.value.language))
            }.onFailure { error ->
                mutationIntents.fail(intent, error)
                setPageReactionMutation(
                    request.target.key,
                    active = false,
                    error = copy.apiErrorMessage(
                        code = ((error as? ApiCallException)?.failure as? ApiFailure.UnexpectedStatus)?.code?.rawValue,
                        language = mutableState.value.language,
                        fallback = copy.text("reactionsPrivacySaveFailed", mutableState.value.language),
                    ),
                )
                setLibraryError(ownerId, error, "reactionsPrivacySaveFailed")
                showToast("reactionsPrivacySaveFailed")
            }
        }
    }

    private data class PageReactionHideResolution(
        val ownerUserBookId: String,
        val ownerRows: List<APIUserBookPageReaction>,
        val intent: MutationIntent,
        val mutationId: String,
        val visibility: PageReactionVisibility,
        val clubBookIds: List<String>,
    )

    private suspend fun resolvePageReactionAudienceOptions(
        book: CatalogBook,
        capturedSessionGeneration: Long,
    ): List<ClubBookAudienceOption> {
        if (capturedSessionGeneration != sessionGeneration) return emptyList()
        val current = mutableState.value
        val summaries = current.product.clubs.summaries.values.toList()
        val cachedSnapshots = current.product.clubs.snapshots
        val fetchedSnapshots = mutableMapOf<String, com.bookclub.app.core.product.ClubSnapshot>()
        val found = mutableListOf<ClubBookAudienceOption>()
        for (summary in summaries) {
            val club = summary.club
            if (club.isRestricted || !club.isOpen || club.viewerMembership?.state != "active") continue
            val matchesSummary = summary.bookConnections.any { connection ->
                connection.bookId == book.id || (
                    connection.externalId?.isNotBlank() == true &&
                        connection.externalId == book.externalId
                    )
            }
            if (!matchesSummary) continue
            val snapshot = cachedSnapshots[club.id] ?: runCatching {
                productRepository.getClubSnapshot(club.id)
            }.getOrNull()?.also { fetchedSnapshots[club.id] = it } ?: continue
            val target = snapshot.books.firstOrNull { clubBook ->
                clubBook.state == "available" && catalogBooksMatch(clubBook.book, book)
            } ?: continue
            found += ClubBookAudienceOption(
                clubId = club.id,
                clubName = club.name,
                clubBookId = target.id,
                bookId = target.book.id,
            )
        }
        if (fetchedSnapshots.isNotEmpty()) {
            mutableState.update { state ->
                if (capturedSessionGeneration != sessionGeneration) return@update state
                state.copy(
                    product = state.product.copy(
                        clubs = state.product.clubs.copy(
                            snapshots = state.product.clubs.snapshots + fetchedSnapshots,
                        )
                    )
                )
            }
        }
        return found.distinctBy(ClubBookAudienceOption::clubBookId).sortedBy { it.clubName.lowercase() }
    }

    private fun catalogBooksMatch(first: CatalogBook, second: CatalogBook): Boolean =
        first.source.equals(second.source, ignoreCase = true) && (
            first.id == second.id || (
                !first.externalId.isNullOrBlank() && first.externalId == second.externalId
            )
        )

    private sealed interface PageReactionCreateResult {
        data class Owner(val value: APIUserBookPageReaction) : PageReactionCreateResult
        data class Club(val value: APIClubBookPageReaction) : PageReactionCreateResult
    }

    private fun validPageReactionRange(start: Int, end: Int?, pageCount: Int): Boolean {
        if (start <= 0 || (pageCount > 0 && start > pageCount)) return false
        return end == null || (end >= start && (pageCount <= 0 || end <= pageCount))
    }

    private fun setPageReactionMutation(key: String, active: Boolean, error: String? = null) {
        mutableState.update { state ->
            state.copy(
                reactions = state.reactions.copy(
                    mutatingKeys = if (active) state.reactions.mutatingKeys + key
                    else state.reactions.mutatingKeys - key,
                    mutationErrors = if (error == null) state.reactions.mutationErrors - key
                    else state.reactions.mutationErrors + (key to error),
                )
            )
        }
    }

    fun loadSharedClubBook(clubId: String, clubBookId: String, force: Boolean = false) {
        val key = "$clubId:$clubBookId"
        if (!force && key in mutableState.value.product.clubs.sharedLoadingKeys) return
        val generation = (sharedClubBookLoadGenerations[key] ?: 0L) + 1L
        sharedClubBookLoadGenerations[key] = generation
        val capturedSessionGeneration = sessionGeneration
        if (force) sharedClubBookJobs[key]?.cancel()
        updateClubsState {
            it.copy(
                sharedLoadingKeys = it.sharedLoadingKeys + key,
                sharedErrors = it.sharedErrors - key,
            )
        }
        val job = viewModelScope.launch {
            sessionRunCatching {
                productRepository.sharedClubBook(clubId, clubBookId)
            }
                .onSuccess { rows ->
                    updateClubsState {
                        if (capturedSessionGeneration != sessionGeneration ||
                            sharedClubBookLoadGenerations[key] != generation
                        ) it else it.copy(
                            sharedEntries = it.sharedEntries + (key to rows),
                            sharedLoadingKeys = it.sharedLoadingKeys - key,
                        )
                    }
                }
                .onFailure { error ->
                    updateClubsState {
                        if (capturedSessionGeneration != sessionGeneration ||
                            sharedClubBookLoadGenerations[key] != generation
                        ) it else it.copy(
                            sharedLoadingKeys = it.sharedLoadingKeys - key,
                            sharedErrors = it.sharedErrors +
                                (key to clubError(error, mutableState.value.language, "clubLoadFailed")),
                        )
                    }
                }
        }
        sharedClubBookJobs[key] = job
        job.invokeOnCompletion {
            if (sharedClubBookJobs[key] === job) sharedClubBookJobs.remove(key)
        }
    }

    fun createClubReading(
        clubId: String,
        clubBookId: String,
        selection: String,
        readingRecordId: String?,
    ) {
        if (mutableState.value.product.clubs.isMutating) return
        val intent = clubReadingCreateIntent(clubId, clubBookId, selection, readingRecordId)
        val mutationId = mutationIdOrNull(intent) ?: return
        setClubMutation(active = true)
        viewModelScope.launch {
            sessionRunCatching {
                if (selection == "start_new") {
                    val clubBook = mutableState.value.product.clubs.snapshots[clubId]
                        ?.books?.firstOrNull { it.id == clubBookId }
                    val alreadyOwned = clubBook?.let { target ->
                        mutableState.value.product.library.entries.any { entry ->
                            entry.book.source == target.book.source &&
                                (entry.book.id == target.book.id ||
                                    (!target.book.externalId.isNullOrBlank() &&
                                        target.book.externalId == entry.book.externalId))
                        }
                    } == true
                    val externalId = clubBook?.book?.externalId
                    if (!alreadyOwned && !externalId.isNullOrBlank()) {
                        val personalIntent = userBookAddIntent(externalId)
                        val personalMutationId = mutationIntents.idFor(personalIntent)
                        val personalResult = sessionRunCatching {
                            productRepository.addUserBook(
                                externalId = externalId,
                                mutationId = personalMutationId,
                            )
                        }
                        personalResult.onSuccess {
                            mutationIntents.complete(personalIntent)
                            insertUserBook(it)
                            refreshClubProjectionsAfterLibraryMutation(it.id)
                        }.onFailure { error -> mutationIntents.fail(personalIntent, error) }
                    }
                }
                productRepository.createClubReading(
                    clubId,
                    clubBookId,
                    selection,
                    readingRecordId,
                    mutationId,
                )
            }.onSuccess {
                mutationIntents.complete(intent)
                closeAllSheets()
                setClubMutation(active = false)
                showToast("clubReadingStartedToast")
                productHasLoaded = false
                loadProduct(force = true)
                loadClub(clubId, force = true)
            }.onFailure {
                mutationIntents.fail(intent, it)
                setClubFailure(it, "clubReadingSetupFailed")
            }
        }
    }

    fun withdrawClubReading(clubId: String, readingId: String) {
        if (mutableState.value.product.clubs.isMutating) return
        val intent = clubReadingWithdrawalIntent(clubId, readingId)
        val mutationId = mutationIdOrNull(intent) ?: return
        setClubMutation(active = true)
        viewModelScope.launch {
            sessionRunCatching { productRepository.withdrawClubReading(clubId, readingId, mutationId) }
                .onSuccess {
                    mutationIntents.complete(intent)
                    setClubMutation(active = false)
                    closeAllSheets()
                    showToast("clubRemoveReadingSuccess")
                    refreshClubAfterAcceptedMutation(clubId)
                }
                .onFailure {
                    mutationIntents.fail(intent, it)
                    setClubFailure(it, "clubRemoveReadingUnknown")
                }
        }
    }

    fun changeMembership(clubId: String, membershipId: String, action: MembershipMutation) {
        if (mutableState.value.product.clubs.isMutating) return
        val intent = membershipMutationIntent(clubId, membershipId, action.name)
        val mutationId = mutationIdOrNull(intent) ?: return
        setClubMutation(active = true)
        viewModelScope.launch {
            sessionRunCatching { productRepository.changeMembership(clubId, membershipId, action, mutationId) }
                .onSuccess { membership ->
                    mutationIntents.complete(intent)
                    publishMembershipChange(clubId, membership.id, membership)
                    setClubMutation(active = false)
                    closeAllSheets()
                    showToast(
                        when (action) {
                            MembershipMutation.Promote -> "clubMemberPromotedToast"
                            MembershipMutation.Demote -> "clubMemberDemotedToast"
                            MembershipMutation.Block -> "clubMemberBlockedToast"
                            MembershipMutation.Unblock -> "clubMemberUnblockedToast"
                        }
                    )
                }
                .onFailure {
                    mutationIntents.fail(intent, it)
                    setClubFailure(it, "clubMemberActionFailed")
                }
        }
    }

    fun removeMembership(clubId: String, membershipId: String) {
        if (mutableState.value.product.clubs.isMutating) return
        val intent = membershipMutationIntent(clubId, membershipId, "remove")
        val mutationId = mutationIdOrNull(intent) ?: return
        setClubMutation(active = true)
        viewModelScope.launch {
            sessionRunCatching { productRepository.removeMembership(clubId, membershipId, mutationId) }
                .onSuccess {
                    mutationIntents.complete(intent)
                    publishMembershipChange(clubId, membershipId, updated = null)
                    mutableState.update { current ->
                        current.copy(
                            product = current.product.copy(
                                clubs = current.product.clubs.copy(isMutating = false),
                                sheet = null,
                                sheetBackStack = emptyList(),
                                toast = copy.text("clubMemberRemovedToast", current.language),
                            )
                        )
                    }
                }
                .onFailure {
                    mutationIntents.fail(intent, it)
                    setClubFailure(it, "clubMemberActionFailed")
                }
        }
    }

    fun updateClubSettings(
        clubId: String,
        name: String?,
        description: String?,
        image: String?,
        allowsReadingImport: Boolean?,
        readingMode: String = "free_choice",
        sharedReadingDurationDays: Int = 30,
        lateJoinPolicy: String = "wait_for_next",
        includeName: Boolean = true,
        includeDescription: Boolean = true,
        includeImage: Boolean = true,
    ) {
        if (includeName && name?.trim().isNullOrEmpty()) {
            setClubFailure(null, "clubSettingsFailed")
            return
        }
        if (mutableState.value.product.clubs.isMutating) return
        val intent = clubUpdateIntent(
            clubId,
            listOf(
                name?.trim(), description?.trim(), image, allowsReadingImport,
                readingMode, sharedReadingDurationDays.toString(), lateJoinPolicy,
                includeName.toString(), includeDescription.toString(), includeImage.toString(),
            ).joinToString("\u0000"),
        )
        val mutationId = mutationIdOrNull(intent) ?: return
        setClubMutation(active = true)
        viewModelScope.launch {
            sessionRunCatching {
                productRepository.updateClub(
                    id = clubId,
                    name = name?.trim()?.takeIf { includeName },
                    description = description?.trim()?.ifBlank { null },
                    image = image,
                    includeDescription = includeDescription,
                    includeImage = includeImage,
                    allowsReadingImport = allowsReadingImport,
                    readingMode = readingMode,
                    sharedReadingDurationDays = sharedReadingDurationDays,
                    lateJoinPolicy = lateJoinPolicy,
                    mutationId = mutationId,
                )
            }.onSuccess { club ->
                mutationIntents.complete(intent)
                installClubProjection(club)
                updateClubsState {
                    it.copy(
                        settingsDraft = null,
                        settingsImageReferences = it.settingsImageReferences - clubId,
                        imageErrors = it.imageErrors - clubId,
                    )
                }
                setClubMutation(active = false)
                closeAllSheets()
                showToast("clubSettingsSaved")
                loadClub(clubId, force = true)
            }.onFailure {
                mutationIntents.fail(intent, it)
                setClubFailure(it, "clubSettingsFailed")
            }
        }
    }

    fun closeOrReopenClub(clubId: String, reopen: Boolean) {
        if (mutableState.value.product.clubs.isMutating) return
        val intent = clubLifecycleIntent(clubId, reopen)
        val mutationId = mutationIdOrNull(intent) ?: return
        setClubMutation(active = true)
        viewModelScope.launch {
            sessionRunCatching {
                if (reopen) productRepository.reopenClub(clubId, mutationId)
                else productRepository.closeClub(clubId, mutationId)
            }.onSuccess { club ->
                mutationIntents.complete(intent)
                // The accepted mutation projection wins before any refresh.
                installClubProjection(club)
                setClubMutation(active = false)
                closeAllSheets()
                showToast(if (reopen) "clubReopenSuccess" else "clubCloseSuccess")
                refreshClubAfterAcceptedMutation(clubId)
            }.onFailure {
                mutationIntents.fail(intent, it)
                setClubFailure(it, if (reopen) "clubLifecycleFailed" else "clubLifecycleFailed")
            }
        }
    }

    fun leaveClub(clubId: String) {
        val club = mutableState.value.product.clubs.snapshots[clubId]?.club
            ?: mutableState.value.product.library.clubs.firstOrNull { it.id == clubId }
        if (club?.viewerMembership?.role == "owner") {
            closeAllSheets()
            openDetail(AppRoute.ClubOwnershipTransfer(clubId))
            return
        }
        if (mutableState.value.product.clubs.isMutating) return
        val intent = clubLeaveIntent(clubId)
        val mutationId = mutationIdOrNull(intent) ?: return
        setClubMutation(active = true)
        viewModelScope.launch {
            sessionRunCatching { productRepository.leaveClub(clubId, mutationId) }
                .onSuccess {
                    mutationIntents.complete(intent)
                    removeClubLocally(clubId)
                    productHasLoaded = false
                    loadProduct(force = true)
                    showToast("clubLeaveSuccess")
                }
                .onFailure { error ->
                    val code = ((error as? ApiCallException)?.failure as? ApiFailure.UnexpectedStatus)?.code?.rawValue
                    if (code in setOf("CLUB_OWNERSHIP_TRANSFER_REQUIRED", "OWNERSHIP_TRANSFER_REQUIRED")) {
                        mutationIntents.complete(intent)
                        setClubMutation(active = false)
                        closeAllSheets()
                        openDetail(AppRoute.ClubOwnershipTransfer(clubId))
                    } else {
                        mutationIntents.fail(intent, error)
                        setClubFailure(error, "clubLeaveUnknownFailure")
                    }
                }
        }
    }

    fun deleteClub(clubId: String) {
        if (mutableState.value.product.clubs.isMutating) return
        val intent = clubDeleteIntent(clubId)
        val mutationId = mutationIdOrNull(intent) ?: return
        setClubMutation(active = true)
        viewModelScope.launch {
            sessionRunCatching { productRepository.deleteClub(clubId, mutationId) }
                .onSuccess {
                    mutationIntents.complete(intent)
                    removeClubLocally(clubId)
                    showToast("clubDeleteAction")
                }
                .onFailure {
                    mutationIntents.fail(intent, it)
                    setClubFailure(it, "clubDeleteFailed")
                }
        }
    }

    fun addClubBook(clubId: String, searchBookId: String) {
        val clubs = mutableState.value.product.clubs
        if (clubs.bookPickerAddingId != null) return
        if (clubs.snapshots[clubId]?.bookPolicy?.isAtCapacity == true) {
            updateClubsState {
                it.copy(
                    bookPickerAddingId = null,
                    bookPickerError = copy.text("clubBookFull", mutableState.value.language),
                )
            }
            return
        }
        val item = mutableState.value.product.clubs.bookPickerResults.firstOrNull { it.id == searchBookId }
        val externalId = item?.externalId ?: return
        val intent = clubBookCreateIntent(clubId, externalId)
        val mutationId = mutationIdOrNull(intent) ?: return
        val mutationGeneration = ++bookPickerMutationGeneration
        bookPickerMutationIntent = intent
        updateClubsState {
            it.copy(
                bookPickerAddingId = searchBookId,
                bookPickerError = null,
                mutationMessage = null,
                mutationFailed = false,
                mutationErrorCode = null,
            )
        }
        viewModelScope.launch {
            sessionRunCatching { productRepository.createClubBook(clubId, externalId, mutationId) }
                .onSuccess { clubBook ->
                    if (mutationGeneration != bookPickerMutationGeneration ||
                        bookPickerMutationIntent != intent
                    ) return@onSuccess
                    mutationIntents.complete(intent)
                    bookPickerMutationIntent = null
                    replaceClubBook(
                        clubId,
                        clubBook,
                        availableBookDelta = if (clubBook.state == "available") 1 else 0,
                    )
                    closeAllSheets()
                    showToast("clubBookAddedToast")
                }
                .onFailure { error ->
                    if (mutationGeneration != bookPickerMutationGeneration ||
                        bookPickerMutationIntent != intent
                    ) return@onFailure
                    mutationIntents.fail(intent, error)
                    bookPickerMutationIntent = null
                    val code = ((error as? ApiCallException)?.failure as? ApiFailure.UnexpectedStatus)
                        ?.code
                        ?.rawValue
                    val message = copy.apiErrorMessage(
                        code = code,
                        language = mutableState.value.language,
                        fallback = copy.text("clubBookAddFailed", mutableState.value.language),
                    )
                    updateClubsState { clubs ->
                        clubs.copy(
                            bookPickerAddingId = null,
                            bookPickerError = message,
                        )
                    }
                    if (code == "CLUB_BOOK_LIMIT_REACHED") loadClub(clubId, force = true)
                }
        }
    }

    fun addPastReadClubBook(clubId: String, searchBookId: String) {
        addPastReadClubBookWithDraft(clubId, searchBookId, PastReadImportDraft())
    }

    fun addPastReadClubBookWithDraft(
        clubId: String,
        searchBookId: String,
        draft: PastReadImportDraft,
    ) {
        val clubs = mutableState.value.product.clubs
        if (clubs.bookPickerAddingId != null) return
        val item = clubs.bookPickerResults.firstOrNull { it.id == searchBookId }
        val externalId = item?.externalId ?: return
        val intent = pastReadCreateIntent(clubId, externalId, draft)
        val mutationId = mutationIdOrNull(intent) ?: return
        val mutationGeneration = ++bookPickerMutationGeneration
        bookPickerMutationIntent = intent
        updateClubsState {
            it.copy(
                bookPickerAddingId = searchBookId,
                bookPickerError = null,
                mutationMessage = null,
                mutationFailed = false,
                mutationErrorCode = null,
            )
        }
        viewModelScope.launch {
            sessionRunCatching {
                productRepository.createPastReadClubBook(
                    clubId = clubId,
                    externalId = externalId,
                    mutationId = mutationId,
                    memberCompletionSelection = draft.memberCompletionSelection,
                    notReadMembershipIds = draft.notReadMembershipIds,
                    readOn = draft.readOn,
                    rereadMembershipIds = draft.rereadMembershipIds,
                )
            }
                .onSuccess { clubBook ->
                    if (mutationGeneration != bookPickerMutationGeneration || bookPickerMutationIntent != intent) return@onSuccess
                    if (clubBook.clubId != clubId || clubBook.state != "past_read") {
                        mutationIntents.fail(intent, IllegalStateException("createPastReadClubBook response mismatch"))
                        bookPickerMutationIntent = null
                        updateClubsState { current ->
                            current.copy(
                                bookPickerAddingId = null,
                                bookPickerError = copy.text("clubBookAddFailed", mutableState.value.language),
                            )
                        }
                        return@onSuccess
                    }
                    mutationIntents.complete(intent)
                    bookPickerMutationIntent = null
                    replaceClubBook(clubId, clubBook, availableBookDelta = 0)
                    updateClubsState {
                        it.copy(
                            bookPickerAddingId = null,
                            bookPickerError = null,
                        )
                    }
                    // Keep the past-read picker available for consecutive imports.
                    showToast("clubBookFinishedToast")
                }
                .onFailure { error ->
                    if (mutationGeneration != bookPickerMutationGeneration || bookPickerMutationIntent != intent) return@onFailure
                    mutationIntents.fail(intent, error)
                    bookPickerMutationIntent = null
                    val code = ((error as? ApiCallException)?.failure as? ApiFailure.UnexpectedStatus)?.code?.rawValue
                    updateClubsState { current ->
                        current.copy(
                            bookPickerAddingId = null,
                            bookPickerError = copy.apiErrorMessage(
                                code = code,
                                language = mutableState.value.language,
                                fallback = copy.text("clubBookAddFailed", mutableState.value.language),
                            ),
                        )
                    }
                }
        }
    }

    fun resolvePastReadReview(clubId: String, clubBookId: String, outcome: String) {
        val clubs = mutableState.value.product.clubs
        val key = pastReadReviewKey(clubId, clubBookId)
        if (key in clubs.pastReadReviewMutatingKeys || clubs.isMutating) return
        val intent = pastReadReviewIntent(clubId, clubBookId, outcome)
        val mutationId = mutationIdOrNull(intent) ?: return
        updateClubsState { state ->
            state.copy(
                isMutating = true,
                pastReadReviewMutatingKeys = state.pastReadReviewMutatingKeys + key,
                pastReadReviewErrors = state.pastReadReviewErrors - clubId,
            )
        }
        val capturedSessionGeneration = sessionGeneration
        viewModelScope.launch {
            sessionRunCatching {
                productRepository.resolvePastReadReview(clubId, clubBookId, outcome, mutationId)
            }
                .onSuccess { resolved ->
                    if (capturedSessionGeneration != sessionGeneration) return@onSuccess
                    mutationIntents.complete(intent)
                    updateClubsState { state ->
                        val currentReviews = state.pastReadReviews[clubId].orEmpty()
                        state.copy(
                            isMutating = false,
                            pastReadReviews = state.pastReadReviews + (
                                clubId to currentReviews.map { review ->
                                    if (review.clubBookId == clubBookId) resolved else review
                                }
                            ),
                            pastReadReviewMutatingKeys = state.pastReadReviewMutatingKeys - key,
                            pastReadReviewErrors = state.pastReadReviewErrors - clubId,
                        )
                    }
                    loadPastReadReviews(clubId, force = true)
                    loadProduct(force = true)
                    loadBadges(force = true)
                }
                .onFailure { error ->
                    if (capturedSessionGeneration != sessionGeneration) return@onFailure
                    mutationIntents.fail(intent, error)
                    updateClubsState { state ->
                        state.copy(
                            isMutating = false,
                            pastReadReviewMutatingKeys = state.pastReadReviewMutatingKeys - key,
                            pastReadReviewErrors = state.pastReadReviewErrors + (
                                clubId to clubError(error, mutableState.value.language, "clubBookAddFailed")
                            ),
                        )
                    }
                }
        }
    }

    fun confirmPastReadImport(clubId: String, readingRecordId: String) {
        val key = pastReadReviewKey(clubId, readingRecordId)
        val clubs = mutableState.value.product.clubs
        if (key in clubs.pastReadReviewMutatingKeys || clubs.isMutating) return
        val intent = confirmPastReadImportIntent(clubId, readingRecordId)
        val mutationId = mutationIdOrNull(intent) ?: return
        updateClubsState { state ->
            state.copy(
                isMutating = true,
                pastReadReviewMutatingKeys = state.pastReadReviewMutatingKeys + key,
                pastReadReviewErrors = state.pastReadReviewErrors - clubId,
            )
        }
        val capturedSessionGeneration = sessionGeneration
        viewModelScope.launch {
            sessionRunCatching {
                productRepository.confirmImportedReadingRecord(readingRecordId, mutationId)
            }
                .onSuccess {
                    if (capturedSessionGeneration != sessionGeneration) return@onSuccess
                    mutationIntents.complete(intent)
                    updateClubsState { state ->
                        state.copy(
                            isMutating = false,
                            pastReadReviewMutatingKeys = state.pastReadReviewMutatingKeys - key,
                            pastReadReviewErrors = state.pastReadReviewErrors - clubId,
                        )
                    }
                    loadPastReadReviews(clubId, force = true)
                    loadProduct(force = true)
                    loadBadges(force = true)
                }
                .onFailure { error ->
                    if (capturedSessionGeneration != sessionGeneration) return@onFailure
                    mutationIntents.fail(intent, error)
                    updateClubsState { state ->
                        state.copy(
                            isMutating = false,
                            pastReadReviewMutatingKeys = state.pastReadReviewMutatingKeys - key,
                            pastReadReviewErrors = state.pastReadReviewErrors + (
                                clubId to clubError(error, mutableState.value.language, "clubBookAddFailed")
                            ),
                        )
                    }
                }
        }
    }

    fun confirmImportedReadingRecord(readingRecordId: String) {
        val key = pastReadReviewKey("personal", readingRecordId)
        val clubs = mutableState.value.product.clubs
        if (key in clubs.pastReadReviewMutatingKeys || clubs.isMutating) return
        val intent = MutationIntent.safe("reading.confirmImport", readingRecordId)
        val mutationId = mutationIdOrNull(intent) ?: return
        updateClubsState { state ->
            state.copy(
                isMutating = true,
                pastReadReviewMutatingKeys = state.pastReadReviewMutatingKeys + key,
            )
        }
        val capturedSessionGeneration = sessionGeneration
        viewModelScope.launch {
            sessionRunCatching {
                productRepository.confirmImportedReadingRecord(readingRecordId, mutationId)
            }
                .onSuccess {
                    if (capturedSessionGeneration != sessionGeneration) return@onSuccess
                    mutationIntents.complete(intent)
                    updateClubsState { state ->
                        state.copy(
                            isMutating = false,
                            pastReadReviewMutatingKeys = state.pastReadReviewMutatingKeys - key,
                        )
                    }
                    loadProduct(force = true)
                    loadBadges(force = true)
                }
                .onFailure { error ->
                    if (capturedSessionGeneration != sessionGeneration) return@onFailure
                    mutationIntents.fail(intent, error)
                    updateClubsState { state ->
                        state.copy(
                            isMutating = false,
                            pastReadReviewMutatingKeys = state.pastReadReviewMutatingKeys - key,
                            mutationMessage = clubError(
                                error,
                                mutableState.value.language,
                                "clubBookAddFailed",
                            ),
                            mutationFailed = true,
                        )
                    }
                }
        }
    }

    fun updateClubBookSearchTerm(value: String) {
        updateClubsState { it.copy(bookPickerTerm = value, bookPickerError = null) }
    }

    fun submitClubBookSearch() {
        val query = mutableState.value.product.clubs.bookPickerTerm.trim()
        if (query.length < 2) return

        when (val decision = clubBookSearchGate.begin(query)) {
            ClubBookSearchRequestDecision.InFlight -> return
            is ClubBookSearchRequestDecision.Cached -> {
                clubBookSearchJob?.cancel()
                clubBookSearchJob = null
                clubBookSearchGeneration += 1L
                updateClubsState {
                    it.copy(
                        bookPickerResults = decision.items,
                        bookPickerIsSearching = false,
                        bookPickerHasSearched = true,
                        bookPickerError = null,
                    )
                }
                return
            }
            ClubBookSearchRequestDecision.Start -> Unit
        }

        clubBookSearchJob?.cancel()
        clubBookSearchGeneration += 1L
        val generation = clubBookSearchGeneration
        updateClubsState {
            it.copy(
                bookPickerIsSearching = true,
                bookPickerHasSearched = true,
                bookPickerError = null,
            )
        }
        clubBookSearchJob = viewModelScope.launch {
            sessionRunCatching { productRepository.searchBooks(query, 1) }
                .onSuccess { page ->
                    if (generation != clubBookSearchGeneration ||
                        !clubBookSearchGate.complete(query, page.items)
                    ) return@onSuccess
                    updateClubsState {
                        it.copy(
                            bookPickerResults = page.items,
                            bookPickerIsSearching = false,
                            bookPickerError = null,
                        )
                    }
                }
                .onFailure {
                    if (generation != clubBookSearchGeneration ||
                        !clubBookSearchGate.fail(query)
                    ) return@onFailure
                    updateClubsState { clubs ->
                        clubs.copy(
                            bookPickerResults = emptyList(),
                            bookPickerIsSearching = false,
                            bookPickerError = copy.text("clubBookSearchFailed", mutableState.value.language),
                        )
                    }
                }
        }
    }

    fun mutateClubBook(
        clubId: String,
        clubBookId: String,
        mutation: ClubBookMutation,
    ) {
        if (mutableState.value.product.clubs.isMutating) return
        val action = if (mutation == ClubBookMutation.Archive) "archive" else "unarchive"
        val intent = clubBookMutationIntent(clubId, clubBookId, action)
        val mutationId = mutationIdOrNull(intent) ?: return
        setClubMutation(active = true)
        viewModelScope.launch {
            sessionRunCatching { productRepository.mutateClubBook(clubId, clubBookId, mutation, mutationId) }
                .onSuccess { returned ->
                    mutationIntents.complete(intent)
                    replaceClubBook(clubId, returned)
                    setClubMutation(active = false)
                    closeAllSheets()
                    showToast(
                        if (mutation == ClubBookMutation.Archive) "clubBookArchivedToast"
                        else "clubBookUnarchivedToast"
                    )
                    refreshClubAfterAcceptedMutation(clubId)
                }
                .onFailure {
                    mutationIntents.fail(intent, it)
                    setClubFailure(it, "clubBookManagementFailure")
                }
        }
    }

    fun finishClubBook(clubId: String, clubBookId: String) {
        if (mutableState.value.product.clubs.isMutating) return
        val snapshot = mutableState.value.product.clubs.snapshots[clubId] ?: return
        if (!canManageClubBooks(snapshot) ||
            snapshot.club.readingMode == "shared_reading" ||
            snapshot.books.firstOrNull { it.id == clubBookId }?.state != "available"
        ) return
        val intent = clubBookMutationIntent(clubId, clubBookId, "finish")
        val mutationId = mutationIdOrNull(intent) ?: return
        setClubMutation(active = true)
        viewModelScope.launch {
            sessionRunCatching { productRepository.finishClubBook(clubId, clubBookId, mutationId) }
                .onSuccess { returned ->
                    if (returned.id != clubBookId || returned.clubId != clubId || returned.state != "past_read") {
                        mutationIntents.fail(intent, IllegalStateException("finishClubBook response mismatch"))
                        setClubFailure(IllegalStateException("finishClubBook response mismatch"), "clubBookManagementFailure")
                        return@onSuccess
                    }
                    mutationIntents.complete(intent)
                    replaceClubBook(clubId, returned)
                    setClubMutation(active = false)
                    closeAllSheets()
                    showToast("clubBookFinishedToast")
                    refreshClubAfterAcceptedMutation(clubId)
                }
                .onFailure {
                    mutationIntents.fail(intent, it)
                    setClubFailure(it, "clubBookManagementFailure")
                }
        }
    }

    private fun canManageClubBooks(snapshot: ClubSnapshot): Boolean {
        val viewer = snapshot.club.viewerMembership ?: return false
        if (snapshot.club.state != "open" || viewer.state != "active" || viewer.role !in setOf("owner", "admin")) {
            return false
        }
        val roster = snapshot.memberships.singleOrNull { it.id == viewer.id } ?: return false
        return roster.state == "active" && roster.role == viewer.role
    }

    fun extendClubBookGrace(clubId: String, clubBookId: String) {
        if (mutableState.value.product.clubs.isMutating) return
        val snapshot = mutableState.value.product.clubs.snapshots[clubId] ?: return
        if (!canManageClubBooks(snapshot) ||
            snapshot.club.readingMode == "shared_reading" ||
            snapshot.books.firstOrNull { it.id == clubBookId }?.state != "available"
        ) return
        val intent = clubBookMutationIntent(clubId, clubBookId, "grace")
        val mutationId = mutationIdOrNull(intent) ?: return
        setClubMutation(active = true)
        viewModelScope.launch {
            sessionRunCatching { productRepository.extendClubBookGrace(clubId, clubBookId, mutationId) }
                .onSuccess { returned ->
                    if (returned.id != clubBookId || returned.clubId != clubId || returned.state != "available") {
                        mutationIntents.fail(intent, IllegalStateException("extendClubBookGrace response mismatch"))
                        setClubFailure(IllegalStateException("extendClubBookGrace response mismatch"), "clubBookManagementFailure")
                        return@onSuccess
                    }
                    mutationIntents.complete(intent)
                    replaceClubBook(clubId, returned)
                    setClubMutation(active = false)
                    closeAllSheets()
                    showToast("clubBookGraceToast")
                    refreshClubAfterAcceptedMutation(clubId)
                }
                .onFailure {
                    mutationIntents.fail(intent, it)
                    setClubFailure(it, "clubBookManagementFailure")
                }
        }
    }

    fun deleteClubBook(
        clubId: String,
        clubBookId: String,
    ) {
        if (mutableState.value.product.clubs.isMutating) return
        val intent = clubBookMutationIntent(clubId, clubBookId, "delete")
        val mutationId = mutationIdOrNull(intent) ?: return
        setClubMutation(active = true)
        viewModelScope.launch {
            sessionRunCatching { productRepository.deleteClubBook(clubId, clubBookId, mutationId) }
                .onSuccess {
                    mutationIntents.complete(intent)
                    mutableState.update { current ->
                        val snapshot = current.product.clubs.snapshots[clubId]
                        current.copy(
                            detailRoute = AppRoute.Club(clubId),
                            detailBackStack = emptyList(),
                            product = current.product.copy(
                                clubs = current.product.clubs.copy(
                                    isMutating = false,
                                    snapshots = if (snapshot == null) current.product.clubs.snapshots else
                                        current.product.clubs.snapshots + (
                                            clubId to snapshot.copy(
                                                books = snapshot.books.filterNot { it.id == clubBookId }
                                            )
                                        ),
                                ),
                                sheet = null,
                                sheetBackStack = emptyList(),
                                toast = copy.text("clubBookDeletedToast", current.language),
                            )
                        )
                    }
                }
                .onFailure { error ->
                    mutationIntents.fail(intent, error)
                    val code = ((error as? ApiCallException)?.failure as? ApiFailure.UnexpectedStatus)?.code?.rawValue
                    setClubFailure(
                        error,
                        if (code == "CLUB_BOOK_IN_USE") "clubBookInUseBody" else "clubBookManagementFailure",
                    )
                }
        }
    }

    fun previewOwnershipTransfer(clubId: String, candidateId: String) {
        updateClubsState {
            it.copy(
                selectedTransferCandidate = candidateId,
                transferPreviews = it.transferPreviews - clubId,
                mutationMessage = null,
                mutationErrorCode = null,
            )
        }
        viewModelScope.launch {
            sessionRunCatching { productRepository.previewOwnershipTransfer(clubId, candidateId) }
                .onSuccess { preview ->
                    updateClubsState { current ->
                        if (current.selectedTransferCandidate != candidateId) current
                        else current.copy(transferPreviews = current.transferPreviews + (clubId to preview))
                    }
                }
                .onFailure { error ->
                    if (mutableState.value.product.clubs.selectedTransferCandidate == candidateId) {
                        setClubFailure(error, "clubTransferFailure")
                    }
                }
        }
    }

    fun transferOwnership(
        clubId: String,
        candidateId: String,
    ) {
        val preview = mutableState.value.product.clubs.transferPreviews[clubId]
        if (preview?.eligible != true || preview.candidateMembershipId != candidateId ||
            mutableState.value.product.clubs.selectedTransferCandidate != candidateId
        ) return
        if (mutableState.value.product.clubs.isMutating) return
        val intent = clubTransferIntent(clubId, candidateId)
        val mutationId = mutationIdOrNull(intent) ?: return
        setClubMutation(active = true)
        viewModelScope.launch {
            sessionRunCatching { productRepository.transferOwnership(clubId, candidateId, mutationId) }
                .onSuccess { result ->
                    mutationIntents.complete(intent)
                    installClubProjection(result.club)
                    replaceMembership(clubId, result.newOwnerMembership)
                    replaceMembership(clubId, result.previousOwnerMembership)
                    setClubMutation(active = false)
                    closeAllSheets()
                    showToast("clubTransferSuccess")
                    refreshClubAfterAcceptedMutation(clubId)
                }
                .onFailure { error ->
                    mutationIntents.fail(intent, error)
                    setClubFailure(error, "clubTransferFailure")
                    dismissTransferConfirmationAfterFailure(clubId, candidateId)
                }
        }
    }

    private fun dismissTransferConfirmationAfterFailure(clubId: String, candidateId: String) {
        mutableState.update { current ->
            val sheet = current.product.sheet
            if (sheet !is ProductSheet.TransferConfirmation ||
                sheet.clubId != clubId || sheet.candidateMembershipId != candidateId
            ) {
                return@update current
            }
            val previous = current.product.sheetBackStack.lastOrNull()
            current.copy(
                product = current.product.copy(
                    sheet = previous,
                    sheetBackStack = if (previous == null) emptyList()
                    else current.product.sheetBackStack.dropLast(1),
                )
            )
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

    fun signOut() {
        if (mutableState.value.form.isSubmitting) return
        pendingInvitationToken = null
        queuedInvitationToken = null
        pendingPush = null
        invitationAuthenticationHandoffs.clear()
        pendingCompletionCorrections.clear()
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

    /** Refreshes notification permission and the daily FID registration on foreground. */
    fun onAppResume(notificationPermissionGranted: Boolean) {
        mutableState.update { current ->
            current.copy(product = current.product.copy(account = current.product.account.copy(
                notificationsPermissionGranted = notificationPermissionGranted,
                notificationsAvailable = pushTokenSynchronizer?.isConfigured == true,
            )))
        }
        synchronizePush(notificationPermissionGranted)
        refreshStreakIfIdle()
    }

    /** Foreground / Home re-entry refresh (iOS Home `.task`); skipped while a load is in flight. */
    internal fun refreshStreakIfIdle() {
        val authenticated = mutableState.value.session is SessionState.Authenticated
        // Foreground boundary: every cached month may be stale after time away, even when a request is
        // already active (its epoch predates this, so its result is not stored as fresh). The visible
        // month stays on screen (state.days) and re-enters the cache only when a successful response
        // refreshes that same month, so a failure or a month rollover never leaves stale entries.
        if (authenticated) streakMonthCache.invalidate()
        if (shouldRefreshStreakOnEntry(authenticated, streakLoadJob?.isActive == true)) loadStreak()
    }

    fun enableNotifications(notificationPermissionGranted: Boolean) {
        val accountID = (mutableState.value.session as? SessionState.Authenticated)?.user?.id ?: return
        if (mutableState.value.form.isSubmitting ||
            mutableState.value.product.account.isUpdatingEngagementSettings
        ) return
        val capturedSessionGeneration = sessionGeneration
        updateAccountState {
            it.copy(
                notificationError = null,
                notificationsPermissionGranted = notificationPermissionGranted,
                isUpdatingEngagementSettings = true,
            )
        }
        viewModelScope.launch {
            val sessionBinding = pushSessionBinding(accountID, capturedSessionGeneration)
            val synchronizer = pushTokenSynchronizer
            if (!isCurrentPushSession(accountID, capturedSessionGeneration)) return@launch
            if (notificationPermissionGranted && synchronizer != null) {
                val initialized = try {
                    productRepository.updateEngagementSettings(
                        timeZone = TimeZone.getDefault().id,
                    )
                } catch (error: CancellationException) {
                    throw error
                } catch (_: Throwable) {
                    if (isCurrentPushSession(accountID, capturedSessionGeneration)) {
                        updateAccountState {
                            it.copy(
                                isUpdatingEngagementSettings = false,
                                notificationError = copy.text("notificationsUpdateFailed", itLanguage()),
                            )
                        }
                    }
                    return@launch
                }
                if (!isCurrentPushSession(accountID, capturedSessionGeneration)) return@launch
                updateAccountState { it.copy(engagementSettings = initialized) }
            }
            val result = synchronizer?.enable(
                accountID,
                notificationPermissionGranted,
                sessionBinding,
            )
                ?: PushTokenSyncResult.ConfigurationUnavailable
            if (!isCurrentPushSession(accountID, capturedSessionGeneration)) return@launch
            when (result) {
                PushTokenSyncResult.Registered -> updateAccountState {
                    it.copy(
                        isUpdatingEngagementSettings = false,
                        notificationsEnabled = true,
                        notificationError = null,
                    )
                }
                PushTokenSyncResult.PermissionRequired -> updateAccountState {
                    it.copy(
                        isUpdatingEngagementSettings = false,
                        notificationsEnabled = false,
                        notificationError = copy.text("notificationsPermissionRequired", itLanguage()),
                    )
                }
                PushTokenSyncResult.ConfigurationUnavailable -> updateAccountState {
                    it.copy(
                        isUpdatingEngagementSettings = false,
                        notificationsEnabled = true,
                        notificationError = copy.text("notificationsUnavailable", itLanguage()),
                    )
                }
                PushTokenSyncResult.RetryableFailure -> updateAccountState {
                    it.copy(
                        isUpdatingEngagementSettings = false,
                        notificationsEnabled = true,
                        notificationError = copy.text("notificationsRetry", itLanguage()),
                    )
                }
                PushTokenSyncResult.NothingToDo, PushTokenSyncResult.Removed -> updateAccountState {
                    it.copy(
                        isUpdatingEngagementSettings = false,
                        notificationsEnabled = true,
                        notificationError = null,
                    )
                }
            }
            loadEngagementSettings(force = true)
        }
    }

    fun disableNotifications() {
        val accountID = (mutableState.value.session as? SessionState.Authenticated)?.user?.id ?: return
        if (mutableState.value.form.isSubmitting ||
            mutableState.value.product.account.isUpdatingEngagementSettings
        ) return
        val capturedSessionGeneration = sessionGeneration
        updateAccountState {
            it.copy(
                isUpdatingEngagementSettings = true,
                notificationsEnabled = false,
                notificationError = null,
            )
        }
        viewModelScope.launch {
            val result = pushTokenSynchronizer?.disable(
                accountID,
                pushSessionBinding(accountID, capturedSessionGeneration),
            )
            if (!isCurrentPushSession(accountID, capturedSessionGeneration)) return@launch
            val failureCopyKey: String? = when (result) {
                PushTokenSyncResult.RetryableFailure -> "notificationsRetry"
                PushTokenSyncResult.ConfigurationUnavailable,
                PushTokenSyncResult.NothingToDo,
                PushTokenSyncResult.Registered,
                PushTokenSyncResult.Removed,
                PushTokenSyncResult.PermissionRequired,
                null -> null
            }
            updateAccountState {
                it.copy(
                    isUpdatingEngagementSettings = false,
                    notificationError = failureCopyKey?.let { key -> copy.text(key, itLanguage()) },
                )
            }
        }
    }

    fun setStreakReminder(enabled: Boolean) {
        if (!mutableState.value.product.account.notificationsEnabled) return
        val settings = mutableState.value.product.account.engagementSettings ?: return
        updateEngagementSettings(
            settings.copy(streakReminderEnabled = enabled),
        )
    }

    fun setNewClubBookNotifications(enabled: Boolean) {
        if (!mutableState.value.product.account.notificationsEnabled) return
        val settings = mutableState.value.product.account.engagementSettings ?: return
        updateEngagementSettings(
            settings.copy(newClubBookNotificationsEnabled = enabled),
        )
    }

    fun setMilestoneNotifications(enabled: Boolean) {
        if (!mutableState.value.product.account.notificationsEnabled) return
        val settings = mutableState.value.product.account.engagementSettings ?: return
        updateEngagementSettings(
            settings.copy(milestoneNotificationEnabled = enabled),
        )
    }

    fun setStreakReminderHour(hour: Int) {
        val settings = mutableState.value.product.account.engagementSettings ?: return
        updateEngagementSettings(settings.copy(streakReminderLocalHour = hour.coerceIn(0, 23)))
    }

    private fun synchronizePush(permissionGranted: Boolean) {
        val accountID = (mutableState.value.session as? SessionState.Authenticated)?.user?.id ?: return
        val capturedSessionGeneration = sessionGeneration
        val sessionBinding = pushSessionBinding(accountID, capturedSessionGeneration)
        updateAccountState { current ->
            current.copy(
                notificationsEnabled = pushTokenSynchronizer?.hasConsent(accountID) == true,
                notificationsPermissionGranted = permissionGranted,
                notificationsAvailable = pushTokenSynchronizer?.isConfigured == true,
            )
        }
        viewModelScope.launch {
            val result = pushTokenSynchronizer?.synchronize(
                accountID,
                permissionGranted,
                sessionBinding,
            )
                ?: PushTokenSyncResult.ConfigurationUnavailable
            if (!isCurrentPushSession(accountID, capturedSessionGeneration)) return@launch
            if (result == PushTokenSyncResult.PermissionRequired) {
                updateAccountState { it.copy(notificationsEnabled = false) }
            } else if (result == PushTokenSyncResult.RetryableFailure) {
                updateAccountState { it.copy(notificationError = copy.text("notificationsRetry", itLanguage())) }
            }
        }
    }

    private fun pushSessionBinding(accountID: String, generation: Long): PushSessionBinding =
        PushSessionBinding(accountId = accountID, generation = generation) {
            isCurrentPushSession(accountID, generation)
        }

    private fun isCurrentPushSession(accountID: String, generation: Long): Boolean {
        val authenticated = mutableState.value.session as? SessionState.Authenticated
        return authenticated?.user?.id == accountID && sessionGeneration == generation
    }

    private fun loadEngagementSettings(force: Boolean = false) {
        if (!force && mutableState.value.product.account.engagementSettings != null) return
        val accountID = (mutableState.value.session as? SessionState.Authenticated)?.user?.id ?: return
        val capturedSessionGeneration = sessionGeneration
        updateAccountState { it.copy(isLoadingEngagementSettings = true, notificationError = null) }
        viewModelScope.launch {
            if (!isCurrentPushSession(accountID, capturedSessionGeneration)) return@launch
            val result = sessionRunCatching { productRepository.getEngagementSettings() }
            if (!isCurrentPushSession(accountID, capturedSessionGeneration)) return@launch
            result
                .onSuccess { settings ->
                    changelogPresentationState = changelogPresentationState.observe(
                        accountId = accountID,
                        lastPresentedSequence = settings.lastPresentedChangelogSequence,
                    )
                    updateAccountState {
                        it.copy(
                            engagementSettings = settings,
                            isLoadingEngagementSettings = false,
                            isChangelogDialogPresented =
                                changelogPresentationState.isPresented,
                            changelogAcknowledgementError = null,
                        )
                    }
                }
                .onFailure {
                    updateAccountState {
                        it.copy(
                            isLoadingEngagementSettings = false,
                            notificationError = copy.text("notificationsLoadFailed", itLanguage()),
                        )
                    }
                }
        }
    }

    private fun updateEngagementSettings(settings: com.bookclub.app.core.product.EngagementSettings) {
        val accountID = (mutableState.value.session as? SessionState.Authenticated)?.user?.id ?: return
        val capturedSessionGeneration = sessionGeneration
        updateAccountState { it.copy(isUpdatingEngagementSettings = true, notificationError = null) }
        val timezone = TimeZone.getDefault().id
        viewModelScope.launch {
            if (!isCurrentPushSession(accountID, capturedSessionGeneration)) return@launch
            val result = sessionRunCatching {
                productRepository.updateEngagementSettings(
                    timeZone = timezone,
                    streakReminderEnabled = settings.streakReminderEnabled,
                    streakReminderLocalHour = settings.streakReminderLocalHour,
                    newClubBookNotificationsEnabled = settings.newClubBookNotificationsEnabled,
                    milestoneNotificationEnabled = settings.milestoneNotificationEnabled,
                )
            }
            if (!isCurrentPushSession(accountID, capturedSessionGeneration)) return@launch
            result
                .onSuccess { updated ->
                    updateAccountState { it.copy(engagementSettings = updated, isUpdatingEngagementSettings = false) }
                }
                .onFailure {
                    updateAccountState {
                        it.copy(
                            isUpdatingEngagementSettings = false,
                            notificationError = copy.text("notificationsUpdateFailed", itLanguage()),
                        )
                    }
                }
        }
    }

    /** Acknowledges the release only after the final modal action is tapped. */
    fun acknowledgeChangelog() {
        val accountID = (mutableState.value.session as? SessionState.Authenticated)?.user?.id ?: return
        val current = mutableState.value.product.account.engagementSettings
        if (current == null) return
        if (current.lastPresentedChangelogSequence >= ChangelogPresentation.CurrentSequence) {
            changelogPresentationState = changelogPresentationState.acknowledged()
            updateAccountState { it.copy(isChangelogDialogPresented = false) }
            return
        }
        if (mutableState.value.product.account.isChangelogAcknowledging) return
        val capturedSessionGeneration = sessionGeneration
        updateAccountState {
            it.copy(
                changelogAcknowledgementError = null,
                isChangelogAcknowledging = true,
            )
        }
        viewModelScope.launch {
            val result = sessionRunCatching {
                productRepository.updateEngagementSettings(
                    lastPresentedChangelogSequence = ChangelogPresentation.CurrentSequence,
                )
            }
            if (!isCurrentPushSession(accountID, capturedSessionGeneration)) return@launch
            result.onSuccess { saved ->
                changelogPresentationState = changelogPresentationState.acknowledged()
                updateAccountState {
                    it.copy(
                        engagementSettings = saved,
                        isChangelogDialogPresented = false,
                        isChangelogAcknowledging = false,
                    )
                }
            }.onFailure {
                changelogPresentationState = changelogPresentationState.retry()
                updateAccountState {
                    it.copy(
                        isChangelogDialogPresented = true,
                        changelogAcknowledgementError = copy.text("changelogUpdateFailed", itLanguage()),
                        isChangelogAcknowledging = false,
                    )
                }
            }
        }
    }

    private fun itLanguage(): ProductLanguage = mutableState.value.language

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

    fun handleIntent(intent: Intent?) {
        val rawLink = intent?.dataString
        if (rawLink != null) {
            when (val link = AppLinkParser(com.bookclub.app.BuildConfig.APP_LINK_BASE_URL).parse(rawLink)) {
                is DeepLinkDestination.VerifyEmail -> confirmEmail(link.token)
                is DeepLinkDestination.PasswordReset -> openPasswordReset(link.token)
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

    private fun openPasswordReset(token: String) {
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

    private fun applyAuthResult(
        result: AuthResult,
        signedOutRoute: AppRoute = AppRoute.AccountLanding,
        signedOutForm: AuthFormState = AuthFormState(),
    ) {
        if (result is AuthResult.Authenticated || result is AuthResult.SignedOut) {
            sessionGeneration += 1L
            streakMonthCache.invalidate()
            changelogPresentationState = ChangelogPresentationState()
            pastReadReviewLoadGenerations.clear()
            communityNotesGenerations.clear()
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
                    product = ProductUiState(
                        badges = BadgesUiState(state = BadgesLoadState.SessionLost),
                    ),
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
            resendCooldownJob?.cancel()
            resendCooldownJob = null
            badgesRefreshRequestedAfterCurrent = false
            badgesAwardTracker.clear()
            badgeSeenAcknowledgementJobs.values.forEach(Job::cancel)
            badgeSeenAcknowledgementJobs.clear()
            pendingBadgeSeenMutationIds.clear()
            confirmedBadgeSeenAt.clear()
            badgeAwardDismissalInFlight = false
            badgeAwardDismissalBatchIds.clear()
            productHasLoaded = false
            productLoadGeneration += 1L
            badgesLoadGeneration += 1L
            searchGeneration += 1L
            authorSearchGeneration += 1L
            clubBookSearchGeneration += 1L
            clubRemovalGenerations.clear()
            clubLoadGenerations.clear()
            invitationLoadGenerations.clear()
            sharedReadingLoadGenerations.clear()
            sharedClubBookLoadGenerations.clear()
            userBookReactionLoadGenerations.clear()
            clubBookReactionLoadGenerations.clear()
            queuedInvitationToken = null
            invitationAuthenticationHandoffs.clear()
            pendingCompletionCorrections.clear()
            mutationIntents.clear()
            productLoadJob?.cancel()
            badgesLoadJob?.cancel()
            streakLoadJob?.cancel()
            searchJob?.cancel()
            authorSearchJob?.cancel()
            clubBookSearchJob?.cancel()
            sharedReadingJobs.values.toList().forEach(Job::cancel)
            sharedReadingJobs.clear()
            sharedClubBookJobs.values.toList().forEach(Job::cancel)
            sharedClubBookJobs.clear()
            userBookReactionJobs.values.toList().forEach(Job::cancel)
            userBookReactionJobs.clear()
            clubBookReactionJobs.values.toList().forEach(Job::cancel)
            clubBookReactionJobs.clear()
            clubBookSearchGate.cancel()
        }
    }

    private fun openInvitation(token: String) {
        val beforePresentation = mutableState.value
        val currentSheet = beforePresentation.product.sheet
        if (currentSheet != null && currentSheet != ProductSheet.EnterClub) {
            queuedInvitationToken = token
            return
        }
        val previousToken = beforePresentation.product.clubs.invitationToken
        if (previousToken == token && currentSheet == ProductSheet.EnterClub) return
        if (previousToken.isNotBlank() && previousToken != token) {
            mutationIntents.abandon(invitationAcceptIntent(previousToken))
            invitationAuthenticationHandoffs.remove(previousToken)
        }
        mutableState.update { current ->
            current.copy(
                selectedTab = AppTab.Clubs,
                detailRoute = null,
                detailBackStack = emptyList(),
                product = current.product.copy(
                    clubs = current.product.clubs.copy(
                        invitationToken = token,
                        invitationIsInbound = true,
                        invitationIntentId = current.product.clubs.invitationIntentId + 1L,
                        invitationError = null,
                    ),
                    sheet = ProductSheet.EnterClub,
                    sheetBackStack = emptyList(),
                ),
            )
        }
    }

    private fun presentQueuedInvitationIfPossible() {
        if (mutableState.value.product.sheet != null) return
        val token = queuedInvitationToken ?: return
        queuedInvitationToken = null
        openInvitation(token)
    }

    private fun openPush(destination: PushDestination) {
        when (destination) {
            PushDestination.Home -> {
                discardSettingsReturn()
                mutableState.update { current ->
                current.copy(
                    selectedTab = AppTab.Home,
                    detailRoute = null,
                    detailBackStack = emptyList(),
                )
                }
            }
            is PushDestination.Club -> openDetail(AppRoute.Club(destination.clubId))
            is PushDestination.ClubBook -> openDetail(
                AppRoute.ClubBook(destination.clubId, destination.clubBookId)
            )
            is PushDestination.UserBook -> {
                mutableState.update { it.copy(selectedTab = AppTab.Library) }
                openDetail(AppRoute.PersonalBook(destination.userBookId))
            }
        }
    }

    private fun updateAccountState(transform: (AccountUiState) -> AccountUiState) {
        mutableState.update { current ->
            current.copy(
                product = current.product.copy(account = transform(current.product.account))
            )
        }
    }

    private fun installAuthenticatedUser(user: AuthUser) {
        mutableState.update { current -> current.copy(session = SessionState.Authenticated(user)) }
    }

    private fun joinLibrary(
        userBooks: List<UserBook>,
        records: List<ReadingRecord>,
    ): List<LibraryEntry> {
        val grouped = records.groupBy(ReadingRecord::userBookId)
        return userBooks.map { userBook ->
            val history = grouped[userBook.id].orEmpty().sortedByDescending(ReadingRecord::updatedAt)
            LibraryEntry(userBook, history.firstOrNull(), history)
        }.sortedWith(compareByDescending<LibraryEntry> { it.lastActivity })
    }

    private fun setLibraryMutation(id: String, active: Boolean) {
        mutableState.update { current ->
            val library = current.product.library
            current.copy(
                product = current.product.copy(
                    library = library.copy(
                        mutatingIds = if (active) library.mutatingIds + id else library.mutatingIds - id,
                        operationErrors = library.operationErrors - id,
                        pendingCompletionCorrectionIds = pendingCompletionCorrectionBookIds(),
                    )
                )
            )
        }
    }

    private fun setLibraryError(id: String, error: Throwable, fallbackKey: String) {
        val language = mutableState.value.language
        val code = ((error as? ApiCallException)?.failure as? ApiFailure.UnexpectedStatus)
            ?.code
            ?.rawValue
        setLibraryError(
            id = id,
            message = copy.apiErrorMessage(
                code = code,
                language = language,
                fallback = copy.text(fallbackKey, language),
            ),
        )
    }

    private fun setLibraryError(id: String, message: String) {
        mutableState.update { current ->
            val library = current.product.library
            current.copy(
                product = current.product.copy(
                    library = library.copy(
                        mutatingIds = library.mutatingIds - id,
                        operationErrors = library.operationErrors + (id to message),
                        reviewConflictIds = library.reviewConflictIds - id,
                        pendingCompletionCorrectionIds = pendingCompletionCorrectionBookIds(),
                    )
                )
            )
        }
    }

    private fun finishLibraryMutation(id: String, toast: String?) {
        mutableState.update { current ->
            val library = current.product.library
            current.copy(
                product = current.product.copy(
                    library = library.copy(
                        mutatingIds = library.mutatingIds - id,
                        operationErrors = library.operationErrors - id,
                        reviewConflictIds = library.reviewConflictIds - id,
                        pendingCompletionCorrectionIds = pendingCompletionCorrectionBookIds(),
                    ),
                    toast = toast ?: current.product.toast,
                )
            )
        }
        refreshClubProjectionsAfterLibraryMutation(id)
    }

    /**
     * Personal book responses update the shelf immediately. The same accepted response must
     * then converge any Club surface that is already carrying this book, including the
     * shared-reading round projection. Each loader keeps its own generation fence, so a
     * failed follow-up GET cannot undo the confirmed local mutation.
     */
    private fun refreshClubProjectionsAfterLibraryMutation(userBookId: String) {
        val current = mutableState.value
        val entry = current.product.library.entries.firstOrNull { it.id == userBookId } ?: return
        val matches: (CatalogBook) -> Boolean = { book ->
            (book.source == entry.book.source && book.id == entry.book.id) ||
                (book.source == entry.book.source &&
                    !book.externalId.isNullOrBlank() &&
                    book.externalId == entry.book.externalId)
        }
        val snapshotClubIds = current.product.clubs.snapshots
            .filterValues { snapshot -> snapshot.books.any { matches(it.book) } }
            .keys
        val summaryClubIds = current.product.clubs.summaries
            .filterValues { summary ->
                summary.bookConnections.any { connection ->
                    connection.bookId == entry.book.id ||
                        (!connection.externalId.isNullOrBlank() &&
                            connection.externalId == entry.book.externalId)
                }
            }
            .keys
        val clubIds = snapshotClubIds + summaryClubIds
        val sharedBookKeys = current.product.clubs.sharedEntries.keys.filter { key ->
            val separator = key.indexOf(':')
            separator > 0 && key.substring(0, separator) in clubIds
        }
        clubIds.forEach { clubId ->
            loadClub(clubId, force = true)
            if (current.product.clubs.snapshots[clubId]?.club?.readingMode == "shared_reading") {
                loadSharedReadingRounds(clubId, force = true)
            }
        }
        sharedBookKeys.forEach { key ->
            val separator = key.indexOf(':')
            if (separator > 0 && separator < key.lastIndex) {
                loadSharedClubBook(
                    clubId = key.substring(0, separator),
                    clubBookId = key.substring(separator + 1),
                    force = true,
                )
            }
        }
        // Supersede every in-flight product load after an accepted response. A stale
        // load may not replace the confirmed personal projection just because it did not
        // happen to include a Club connection in its pre-mutation snapshot.
        loadProduct(force = true)
    }

    private fun syncPendingCompletionCorrectionState() {
        val pending = pendingCompletionCorrectionBookIds()
        mutableState.update { current ->
            current.copy(
                product = current.product.copy(
                    library = current.product.library.copy(pendingCompletionCorrectionIds = pending),
                )
            )
        }
    }

    private fun pendingCompletionCorrectionBookIds(): Set<String> {
        val intents = mutationIntents.allIntents()
        return intents.asSequence()
            .filter {
                it.operation == "reading.correction.create" &&
                    !it.payload.isNullOrBlank()
            }
            .groupBy { it.target }
            .mapNotNull { (bookID, replacements) ->
                val replacement = replacements.lastOrNull() ?: return@mapNotNull null
                if (replacement.phase !in setOf(
                        MutationPhase.Pending,
                        MutationPhase.Retryable,
                        MutationPhase.Expired,
                    )
                ) return@mapNotNull null
                val deletion = intents.asReversed().firstOrNull {
                    it.operation == "reading.correction.delete" &&
                        it.target == replacement.payload && it.payload == bookID
                }
                if (deletion?.phase !in setOf(
                        MutationPhase.Pending,
                        MutationPhase.Retryable,
                        MutationPhase.Completed,
                        MutationPhase.Expired,
                    )
                ) return@mapNotNull null
                bookID
            }
            .toSet()
    }

    private fun applyUserBook(userBook: UserBook) {
        mutableState.update { current ->
            val entries = current.product.library.entries.map { entry ->
                if (entry.id == userBook.id) {
                    entry.copy(
                        userBook = userBook.copy(
                            annotations = userBook.annotations ?: entry.userBook.annotations,
                            notes = userBook.notes ?: entry.userBook.notes,
                        ),
                        notesLoadFailed = false,
                    )
                } else entry
            }
            current.copy(
                product = current.product.copy(
                    library = current.product.library.copy(entries = entries)
                )
            )
        }
    }

    private fun preserveHydratedNotes(
        fresh: List<LibraryEntry>,
        previous: List<LibraryEntry>,
    ): List<LibraryEntry> = fresh.map { entry ->
        val old = previous.firstOrNull { it.id == entry.id }
        if (entry.userBook.annotations == null && old?.notesLoaded == true
        ) {
            entry.copy(userBook = entry.userBook.copy(
                notes = old.userBook.notes,
                annotations = old.userBook.annotations,
            ))
        } else {
            entry
        }
    }

    private fun applyAnnotation(userBookId: String, annotation: UserBookAnnotation) {
        mutableState.update { current ->
            val entries = current.product.library.entries.map { entry ->
                if (entry.id != userBookId) return@map entry
                // A successful PATCH/POST response is authoritative. Replace the optimistic
                // row by ID so an updated reaction/audience cannot be shadowed by the stale
                // cached copy that was already in the list.
                val annotations = (entry.userBook.annotations.orEmpty()
                    .filterNot { it.annotationId == annotation.annotationId } + annotation)
                    .sortedByDescending(UserBookAnnotation::createdAt)
                entry.copy(userBook = entry.userBook.copy(
                    annotations = annotations,
                    notes = annotations.noteTexts(),
                ))
            }
            current.copy(product = current.product.copy(library = current.product.library.copy(entries = entries)))
        }
    }

    private fun removeAnnotation(userBookId: String, annotationId: String) {
        mutableState.update { current ->
            val entries = current.product.library.entries.map { entry ->
                if (entry.id != userBookId) return@map entry
                val annotations = entry.userBook.annotations.orEmpty()
                    .filterNot { it.annotationId == annotationId }
                entry.copy(userBook = entry.userBook.copy(
                    annotations = annotations,
                    notes = annotations.noteTexts(),
                ))
            }
            current.copy(product = current.product.copy(library = current.product.library.copy(entries = entries)))
        }
    }

    private fun insertUserBook(userBook: UserBook) {
        mutableState.update { current ->
            val existing = current.product.library.entries.firstOrNull { it.id == userBook.id }
            val entry = existing?.copy(userBook = userBook)
                ?: LibraryEntry(userBook, currentRecord = null, history = emptyList())
            current.copy(
                product = current.product.copy(
                    library = current.product.library.copy(
                        entries = listOf(entry) + current.product.library.entries.filterNot { it.id == userBook.id }
                    )
                )
            )
        }
    }

    private fun applyReadingRecord(
        record: ReadingRecord,
        removeRecordId: String? = null,
        refreshStreak: Boolean = true,
    ) {
        // Every reading-advancing success path funnels through here; refresh the Home streak
        // explicitly rather than relying only on the ApiClient mutation hook. The day drawer
        // opts out because its progress request already refreshes through the hook.
        if (refreshStreak) loadStreak()
        mutableState.update { current ->
            val updated = current.product.library.entries.map { entry ->
                if (entry.id != record.userBookId) return@map entry
                val history = (entry.history.filterNot {
                    it.id == record.id || it.id == removeRecordId
                } + record).sortedByDescending(ReadingRecord::updatedAt)
                entry.copy(currentRecord = record, history = history)
            }
            val promoted = updated.firstOrNull { it.id == record.userBookId }
            val ordered = if (promoted == null) updated else listOf(promoted) + updated.filterNot { it.id == promoted.id }
            current.copy(
                product = current.product.copy(
                    library = current.product.library.copy(entries = ordered)
                )
            )
        }
    }

    private fun removeReadingRecordLocally(userBookId: String, recordId: String) {
        loadStreak()
        mutableState.update { current ->
            val entries = current.product.library.entries.map { entry ->
                if (entry.id != userBookId) return@map entry
                val history = entry.history.filterNot { it.id == recordId }
                entry.copy(
                    currentRecord = if (entry.currentRecord?.id == recordId) {
                        history.maxByOrNull(ReadingRecord::updatedAt)
                    } else {
                        entry.currentRecord
                    },
                    history = history,
                )
            }
            current.copy(
                product = current.product.copy(
                    library = current.product.library.copy(entries = entries)
                )
            )
        }
    }

    private suspend fun runSearch(query: String, generation: Long) {
        mutableState.update { current ->
            current.copy(
                product = current.product.copy(
                    search = current.product.search.copy(isSearching = true, errorMessage = null)
                )
            )
        }
        sessionRunCatching { productRepository.searchBooks(query, 1) }
            .onSuccess { page ->
                if (generation != searchGeneration) return@onSuccess
                mutableState.update { current ->
                    current.copy(
                        product = current.product.copy(
                            search = current.product.search.copy(
                                submittedTerm = query,
                                results = page.items,
                                page = page.page,
                                hasNextPage = page.hasNextPage,
                                isSearching = false,
                                errorMessage = null,
                            )
                        )
                    )
                }
            }
            .onFailure { error ->
                if (generation != searchGeneration) return@onFailure
                updateSearchFailure(error, loadingMore = false, submittedTerm = query)
            }
    }

    private suspend fun runAuthorSearch(query: String, generation: Long) {
        sessionRunCatching { productRepository.searchBooks(query, 1) }
            .onSuccess { page ->
                if (generation != authorSearchGeneration) return@onSuccess
                mutableState.update { current ->
                    val active = current.product.search.authorBooks
                    if (active.author != query) return@update current
                    current.copy(
                        product = current.product.copy(
                            search = current.product.search.copy(
                                authorBooks = active.copy(
                                    results = page.items,
                                    page = page.page,
                                    hasNextPage = page.hasNextPage,
                                    isSearching = false,
                                    errorMessage = null,
                                )
                            )
                        )
                    )
                }
            }.onFailure { error ->
                if (generation != authorSearchGeneration) return@onFailure
                mutableState.update { current ->
                    val active = current.product.search.authorBooks
                    if (active.author != query) return@update current
                    current.copy(
                        product = current.product.copy(
                            search = current.product.search.copy(
                                authorBooks = active.copy(
                                    results = emptyList(),
                                    hasNextPage = false,
                                    isSearching = false,
                                    errorMessage = searchError(error, current.language),
                                )
                            )
                        )
                    )
                }
            }
    }

    private fun updateSearchFailure(
        error: Throwable,
        loadingMore: Boolean,
        submittedTerm: String? = null,
    ) {
        mutableState.update { current ->
            current.copy(
                product = current.product.copy(
                    search = current.product.search.copy(
                        submittedTerm = submittedTerm ?: current.product.search.submittedTerm,
                        results = if (loadingMore) current.product.search.results else emptyList(),
                        hasNextPage = if (loadingMore) current.product.search.hasNextPage else false,
                        isSearching = false,
                        isLoadingMore = false,
                        errorMessage = searchError(error, current.language),
                    )
                )
            )
        }
    }

    private fun searchError(error: Throwable, language: ProductLanguage, add: Boolean = false): String {
        val code = ((error as? ApiCallException)?.failure as? ApiFailure.UnexpectedStatus)?.code?.rawValue
        return when (code) {
            "BAD_GATEWAY" -> copy.text("searchProviderDown", language)
            "PAGE_COUNT_EXCEEDED" -> copy.text("apiErrorPageCountExceeded", language)
            "UNPROCESSABLE_ENTITY" -> copy.text("searchNoPageCount", language)
            else -> copy.apiErrorMessage(
                code = code,
                language = language,
                fallback = copy.text(if (add) "searchAddFailed" else "searchFailed", language),
            )
        }
    }

    private fun isSearchBookOwned(item: SearchBook): Boolean = mutableState.value.product.library.entries.any { entry ->
        item.source == entry.book.source &&
            (item.bookId?.let { it == entry.book.id } == true ||
                (!item.externalId.isNullOrBlank() && item.externalId == entry.book.externalId))
    }

    private fun updateClubsState(transform: (ClubsUiState) -> ClubsUiState) {
        mutableState.update { current ->
            current.copy(
                product = current.product.copy(clubs = transform(current.product.clubs))
            )
        }
    }

    private fun prepareClubImage(clubId: String?, data: ByteArray) {
        val key = clubId ?: CREATE_CLUB_IMAGE_KEY
        updateClubsState { it.copy(imageErrors = it.imageErrors - key) }
        viewModelScope.launch {
            sessionRunCatching {
                withContext(Dispatchers.Default) { profileImages.clubImageReference(data) }
            }.onSuccess { reference ->
                updateClubsState {
                    if (clubId == null) {
                        it.copy(createImageReference = reference, imageErrors = it.imageErrors - key)
                    } else {
                        it.copy(
                            settingsImageReferences = it.settingsImageReferences + (clubId to reference),
                            imageErrors = it.imageErrors - key,
                        )
                    }
                }
            }.onFailure { error ->
                val messageKey = if ((error as? ProfileImageException)?.message == "tooLarge") {
                    "clubImageTooLarge"
                } else {
                    "clubImageFailed"
                }
                updateClubsState {
                    it.copy(imageErrors = it.imageErrors + (key to copy.text(messageKey, mutableState.value.language)))
                }
            }
        }
    }

    private fun setClubMutation(active: Boolean) {
        updateClubsState {
            it.copy(
                isMutating = active,
                mutationMessage = if (active) null else it.mutationMessage,
                mutationFailed = false,
                mutationErrorCode = null,
            )
        }
    }

    private fun setClubFailure(error: Throwable?, fallbackKey: String) {
        val code = ((error as? ApiCallException)?.failure as? ApiFailure.UnexpectedStatus)?.code?.rawValue
        updateClubsState {
            it.copy(
                isMutating = false,
                mutationMessage = clubError(error, mutableState.value.language, fallbackKey),
                mutationFailed = true,
                mutationErrorCode = code,
            )
        }
    }

    private fun clubError(
        error: Throwable?,
        language: ProductLanguage,
        fallbackKey: String,
    ): String {
        val code = ((error as? ApiCallException)?.failure as? ApiFailure.UnexpectedStatus)
            ?.code
            ?.rawValue
        return copy.apiErrorMessage(
            code = code,
            language = language,
            fallback = copy.text(fallbackKey, language),
        )
    }

    private fun showToast(key: String) {
        mutableState.update { current ->
            current.copy(product = current.product.copy(toast = copy.text(key, current.language)))
        }
    }

    private fun upsertClub(clubs: List<Club>, club: Club, front: Boolean = false): List<Club> {
        val rest = clubs.filterNot { it.id == club.id }
        if (front) return listOf(club) + rest
        val originalIndex = clubs.indexOfFirst { it.id == club.id }
        if (originalIndex < 0) return rest + club
        return rest.toMutableList().also { it.add(originalIndex.coerceAtMost(it.size), club) }
    }

    private fun installClubProjection(club: Club) {
        mutableState.update { current ->
            val snapshot = current.product.clubs.snapshots[club.id]
            current.copy(
                product = current.product.copy(
                    library = current.product.library.copy(
                        clubs = upsertClub(current.product.library.clubs, club)
                    ),
                    clubs = current.product.clubs.copy(
                        snapshots = if (snapshot == null) current.product.clubs.snapshots else
                            current.product.clubs.snapshots + (club.id to snapshot.copy(club = club)),
                        settingsImageReferences = if (club.isRestricted) {
                            current.product.clubs.settingsImageReferences - club.id
                        } else {
                            current.product.clubs.settingsImageReferences
                        }
                    )
                )
            )
        }
    }

    private fun removeClubLocally(clubId: String) {
        if (settingsReturnClubId == clubId) settingsReturnClubId = null
        clubRemovalGenerations[clubId] = productLoadGeneration
        clubLoadGenerations[clubId] = (clubLoadGenerations[clubId] ?: 0L) + 1L
        invitationLoadGenerations[clubId] = (invitationLoadGenerations[clubId] ?: 0L) + 1L
        mutableState.update { current ->
            val retainedPath = (current.detailBackStack + listOfNotNull(current.detailRoute))
                .filterNot { it.clubIdOrNull() == clubId }
            val retainedRoute = retainedPath.lastOrNull()
            current.copy(
                detailRoute = retainedRoute,
                detailBackStack = if (retainedRoute == null) emptyList() else retainedPath.dropLast(1),
                product = current.product.copy(
                    library = current.product.library.copy(
                        clubs = current.product.library.clubs.filterNot { it.id == clubId }
                    ),
                    clubs = current.product.clubs.copy(
                        isMutating = false,
                        loadingClubIds = current.product.clubs.loadingClubIds - clubId,
                        detailErrors = current.product.clubs.detailErrors - clubId,
                        snapshots = current.product.clubs.snapshots - clubId,
                        invitationRows = current.product.clubs.invitationRows - clubId,
                        issuedInvitations = current.product.clubs.issuedInvitations - clubId,
                        sharedReadingRounds = current.product.clubs.sharedReadingRounds - clubId,
                        sharedReadingPolls = current.product.clubs.sharedReadingPolls - clubId,
                        sharedReadingLoadingClubIds =
                            current.product.clubs.sharedReadingLoadingClubIds - clubId,
                        sharedReadingErrors = current.product.clubs.sharedReadingErrors - clubId,
                        transferPreviews = current.product.clubs.transferPreviews - clubId,
                        departedClubIds = current.product.clubs.departedClubIds + clubId,
                        settingsDraft = current.product.clubs.settingsDraft?.takeIf { it.clubId != clubId },
                        settingsImageReferences = current.product.clubs.settingsImageReferences - clubId,
                        imageErrors = current.product.clubs.imageErrors - clubId,
                        mutationMessage = null,
                        mutationErrorCode = null,
                    ),
                    sheet = null,
                    sheetBackStack = emptyList(),
                )
            )
        }
    }

    /**
     * Publishes an accepted member action to the shared Club snapshot, so every screen that reads
     * it agrees whether or not a later refresh succeeds. A null [updated] means the member was
     * removed. The roster is retired from any Club load already in flight: that response was
     * requested before this action and would put the old roster back.
     */
    private fun publishMembershipChange(clubId: String, membershipId: String, updated: ClubMembership?) {
        clubLoadGenerations[clubId] = (clubLoadGenerations[clubId] ?: 0L) + 1L
        mutableState.update { current ->
            current.copy(
                product = current.product.copy(
                    clubs = current.product.clubs.applyingMembershipChange(clubId, membershipId, updated),
                )
            )
        }
    }

    private fun replaceMembership(clubId: String, membership: ClubMembership) =
        publishMembershipChange(clubId, membership.id, membership)

    private fun replaceClubBook(
        clubId: String,
        clubBook: ClubBook,
        availableBookDelta: Int = 0,
    ) {
        mutableState.update { current ->
            val snapshot = current.product.clubs.snapshots[clubId] ?: return@update current
            val wasAlreadyPresent = snapshot.books.any { it.id == clubBook.id }
            val books = snapshot.books.map {
                if (it.id == clubBook.id) clubBook else it
            }.let { rows -> if (rows.none { it.id == clubBook.id }) rows + clubBook else rows }
            val bookPolicy = snapshot.bookPolicy?.let { policy ->
                val available = policy.availableClubBooks
                if (available == null || availableBookDelta == 0 || wasAlreadyPresent) {
                    policy
                } else {
                    val nextAvailable = (available + availableBookDelta).coerceAtLeast(0)
                    policy.copy(
                        availableClubBooks = policy.maxAvailableClubBooks
                            ?.let(nextAvailable::coerceAtMost)
                            ?: nextAvailable
                    )
                }
            }
            current.copy(
                product = current.product.copy(
                    clubs = current.product.clubs.copy(
                        snapshots = current.product.clubs.snapshots +
                            (clubId to snapshot.copy(books = books, bookPolicy = bookPolicy))
                    )
                )
            )
        }
    }

    private fun authMessage(failure: AuthFailure, language: ProductLanguage): String = when (failure) {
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

    private companion object {
        const val CREATE_CLUB_IMAGE_KEY = "__create__"
        const val PAGE_REACTION_MAX_MEDIA_BYTES = 1_000_000
        const val COMMUNITY_NOTES_PAGE_SIZE = COMMUNITY_NOTES_SHEET_PAGE_SIZE
    }

    class Factory(
        private val repository: AuthRepository,
        private val productRepository: ProductRepository,
        private val copy: ProductCopy,
        private val preferences: AppPreferences,
        private val appIconManager: AppIconManager,
        private val profileImages: ProfileImageStore,
        private val mutationIntents: MutationIntentStore,
        private val pushTokenSynchronizer: PushTokenSynchronizer? = null,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            require(modelClass.isAssignableFrom(SessionViewModel::class.java))
            return SessionViewModel(
                repository,
                productRepository,
                copy,
                preferences,
                appIconManager,
                profileImages,
                mutationIntents,
                pushTokenSynchronizer,
            ) as T
        }
    }
}

private fun popDetail(state: BookclubUiState): BookclubUiState {
    val previous = state.detailBackStack.lastOrNull()
    return state.copy(
        detailRoute = previous,
        detailBackStack = if (previous == null) emptyList() else state.detailBackStack.dropLast(1),
    )
}

/** Applies a calendar fetch: a failure keeps same-month marks, empties a new month, and flags it. */
internal fun StreakUiState.withCalendarResult(
    stats: com.bookclub.app.core.product.ReadingStats?,
    previousMonth: java.time.LocalDate?,
    visibleMonth: java.time.LocalDate,
    paged: Boolean,
    calendar: Map<String, com.bookclub.app.core.product.ReadingCalendarDay>?,
    statsFetched: Boolean = true,
): StreakUiState = copy(
    stats = stats ?: this.stats,
    visibleMonth = visibleMonth,
    paged = paged,
    days = calendar ?: if (visibleMonth != previousMonth) emptyMap() else days,
    monthFailed = calendar == null,
    statsFailed = if (statsFetched) stats == null else statsFailed,
    isLoadingCalendar = false,
)


/** Applies only the stats half of a refresh whose calendar no longer matches the month on screen. */
internal fun StreakUiState.withStatsOnlyResult(
    stats: com.bookclub.app.core.product.ReadingStats?,
    statsFetched: Boolean,
): StreakUiState {
    val newStats = stats ?: this.stats
    return copy(
        stats = newStats,
        paged = visibleMonth != streakMonthStart(newStats?.asOfDate),
        statsFailed = if (statsFetched) stats == null else statsFailed,
        isLoadingCalendar = false,
    )
}

/**
 * Mirrors iOS StreakStore: an unpaged calendar follows the profile month (so it crosses a month
 * boundary and aligns on first load); a deliberately paged month is never snapped back.
 * Returns the month to show and whether the reader is paged away from the current month.
 */
internal fun resolveStreakMonth(
    explicit: java.time.LocalDate?,
    previous: StreakUiState,
    currentMonth: java.time.LocalDate,
): Pair<java.time.LocalDate, Boolean> {
    val kept = previous.visibleMonth
    return when {
        explicit != null -> explicit to (explicit != currentMonth)
        kept == null || !previous.paged -> currentMonth to false
        else -> kept to (kept != currentMonth)
    }
}

internal fun shouldRefreshStreakOnEntry(authenticated: Boolean, loadInFlight: Boolean): Boolean =
    authenticated && !loadInFlight

internal val OperationId.affectsStreak: Boolean
    get() = method != com.bookclub.app.core.network.HttpMethod.GET &&
        (pathTemplate.startsWith("/v1/user-books") || pathTemplate.startsWith("/v1/reading-records") ||
            // Club past reads (and their review resolution) create completed personal records.
            (pathTemplate.startsWith("/v1/clubs/") &&
                (pathTemplate.endsWith("/past-reads") || pathTemplate.contains("/past-read-reviews"))))

private fun streakMonthStart(asOfDate: String?): java.time.LocalDate =
    (asOfDate?.let { runCatching { java.time.LocalDate.parse(it) }.getOrNull() } ?: java.time.LocalDate.now())
        .withDayOfMonth(1)

private val OperationId.affectsBadges: Boolean
    get() = method != com.bookclub.app.core.network.HttpMethod.GET &&
        (pathTemplate.startsWith("/v1/user-books") ||
            pathTemplate.startsWith("/v1/reading-records") ||
            pathTemplate.startsWith("/v1/clubs") ||
            pathTemplate.startsWith("/v1/club-invitations"))

private fun badgeSeenIntent(id: String): MutationIntent =
    MutationIntent.safe("badge.seen", id)

private fun pastReadCreateIntent(
    clubId: String,
    externalId: String,
    draft: PastReadImportDraft,
): MutationIntent = MutationIntent.safe(
    operation = "club.book.pastRead",
    target = clubId,
    payload = listOf(
        externalId,
        draft.memberCompletionSelection,
        draft.notReadMembershipIds.distinct().sorted().joinToString(","),
        draft.readOn?.let { "${it.wireValue}:${it.precision.wireValue}" }.orEmpty(),
        draft.rereadMembershipIds.distinct().sorted().joinToString(","),
    ).joinToString("|"),
)

private fun pastReadReviewIntent(clubId: String, clubBookId: String, outcome: String): MutationIntent =
    MutationIntent.safe("club.pastReadReview.resolve", pastReadReviewKey(clubId, clubBookId), outcome)

private fun confirmPastReadImportIntent(clubId: String, readingRecordId: String): MutationIntent =
    MutationIntent.safe("club.pastReadReview.confirmImport", pastReadReviewKey(clubId, readingRecordId))

private fun pastReadReviewKey(clubId: String, itemId: String): String = "$clubId:$itemId"

private fun AppRoute.clubIdOrNull(): String? = when (this) {
    is AppRoute.Club -> clubId
    is AppRoute.SharedReading -> clubId
    is AppRoute.ClubBook -> clubId
    is AppRoute.ClubMembers -> clubId
    is AppRoute.ClubInvitations -> clubId
    is AppRoute.ClubOwnershipTransfer -> clubId
    is AppRoute.Reactions -> route.clubId
    else -> null
}

private fun BookclubUiState.isShowingUserBook(userBookId: String): Boolean = when (val route = detailRoute) {
    is AppRoute.PersonalBook -> route.userBookId == userBookId
    is AppRoute.Reactions -> route.route.userBookId == userBookId
    is AppRoute.BookDetails -> route.userBookId == userBookId
    else -> false
}

internal sealed interface ClubBookSearchRequestDecision {
    data object Start : ClubBookSearchRequestDecision
    data object InFlight : ClubBookSearchRequestDecision
    data class Cached(val items: List<SearchBook>) : ClubBookSearchRequestDecision
}

/**
 * Community ratings change whenever any reader rates, so a cached answer is only
 * reusable briefly; after that the term is searched again.
 */
internal class ClubBookSearchRequestGate(
    private val nowMillis: () -> Long = System::currentTimeMillis,
    private val lifetimeMillis: Long = CACHE_LIFETIME_MILLIS,
) {
    private class CachedResults(val items: List<SearchBook>, val storedAtMillis: Long)

    private val cache = mutableMapOf<String, CachedResults>()
    private var inFlightQuery: String? = null

    fun begin(query: String): ClubBookSearchRequestDecision {
        if (inFlightQuery == query) return ClubBookSearchRequestDecision.InFlight

        val cached = cache[query]
        if (cached != null) {
            if (nowMillis() - cached.storedAtMillis < lifetimeMillis) {
                inFlightQuery = null
                return ClubBookSearchRequestDecision.Cached(cached.items)
            }
            cache.remove(query)
        }

        inFlightQuery = query
        return ClubBookSearchRequestDecision.Start
    }

    fun complete(query: String, items: List<SearchBook>): Boolean {
        if (inFlightQuery != query) return false
        cache[query] = CachedResults(items, nowMillis())
        inFlightQuery = null
        return true
    }

    fun fail(query: String): Boolean {
        if (inFlightQuery != query) return false
        inFlightQuery = null
        return true
    }

    fun cancel() {
        inFlightQuery = null
    }

    companion object {
        const val CACHE_LIFETIME_MILLIS = 60_000L
    }
}

private fun ClubsUiState.resetBookPicker(): ClubsUiState = copy(
    bookPickerTerm = "",
    bookPickerResults = emptyList(),
    bookPickerIsSearching = false,
    bookPickerHasSearched = false,
    bookPickerAddingId = null,
    bookPickerError = null,
)

private fun Club.toSettingsDraft(): ClubSettingsDraft = ClubSettingsDraft(
    clubId = id,
    name = visibleName.orEmpty(),
    description = visibleDescription.orEmpty(),
    nameWasEdited = false,
    descriptionWasEdited = false,
    allowsReadingImport = allowsReadingImport,
    readingMode = readingMode,
    sharedReadingDurationDays = sharedReadingDurationDays,
    lateJoinPolicy = lateJoinPolicy,
)

private fun SearchUiState.item(withID: String): SearchBook? =
    results.firstOrNull { it.id == withID }
        ?: authorBooks.results.firstOrNull { it.id == withID }

/** Maps stable Club API codes to product copy keys; unrelated failures stay generic. */
internal fun clubErrorKey(error: Throwable?, fallbackKey: String): String {
    val code = ((error as? ApiCallException)?.failure as? ApiFailure.UnexpectedStatus)
        ?.code
        ?.rawValue
    return when (code) {
        "CLUB_CAPACITY_REACHED" -> "clubEnterFailed"
        "USER_CLUB_LIMIT_REACHED" -> "clubLimitReachedNotice"
        "INVITATION_ALREADY_ACCEPTED" -> "clubInvitationAlreadyAcceptedNotice"
        "INVITATION_EXPIRED" -> "clubInvitationExpiredNotice"
        "INVITATION_REVOKED" -> "clubInvitationAlreadyRevokedNotice"
        "CLUB_CLOSED" -> "clubClosedNotice"
        "CLUB_BOOK_LIMIT_REACHED" -> "clubBookCapacity"
        "CLUB_BOOK_IN_USE" -> "clubBookInUseBody"
        "MEMBERSHIP_NOT_FOUND", "MEMBERSHIP_NOT_ACTIVE" -> "clubMemberActionFailed"
        "FORBIDDEN" -> "clubLifecycleAccessChanged"
        else -> fallbackKey
    }
}

internal fun isUserClubLimitReached(error: Throwable?): Boolean {
    val code = ((error as? ApiCallException)?.failure as? ApiFailure.UnexpectedStatus)
        ?.code
        ?.rawValue
    return code == "USER_CLUB_LIMIT_REACHED"
}

internal fun clubBookAddErrorKey(error: Throwable): String {
    val code = ((error as? ApiCallException)?.failure as? ApiFailure.UnexpectedStatus)
        ?.code
        ?.rawValue
    return if (code == "CLUB_BOOK_LIMIT_REACHED") "clubBookFull" else "clubBookAddFailed"
}

/** Uses localized code copy for a round transition; server text stays diagnostic. */
internal fun sharedReadingUpdateErrorMessage(
    error: Throwable,
    language: ProductLanguage,
    copy: ProductCopy,
    fallback: String,
): String {
    val code = ((error as? ApiCallException)?.failure as? ApiFailure.UnexpectedStatus)
        ?.code
        ?.rawValue
    return copy.apiErrorMessage(code, language, fallback)
}
