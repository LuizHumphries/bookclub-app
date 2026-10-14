package com.bookclub.app.feature.clubs.state

import com.bookclub.app.app.*
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.network.ApiCallException
import com.bookclub.app.core.network.ApiFailure
import com.bookclub.app.core.product.ProductRepository
import com.bookclub.app.core.product.changelog.*
import com.bookclub.app.core.product.clubs.*
import com.bookclub.app.core.product.library.*
import com.bookclub.app.core.product.reactions.*
import com.bookclub.app.core.product.safety.*
import com.bookclub.app.core.product.userbook.*
import java.time.Instant
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import com.bookclub.app.feature.clubs.state.InvitationsHost

internal class InvitationsController(
    private val store: SessionStore,
    private val productRepository: ProductRepository,
    private val copy: ProductCopy,
    private val mutationIntents: MutationIntentStore,
    helpers: SessionHelpers,
    host: InvitationsHost,
) : SessionHelpers by helpers, InvitationsHost by host {
    private val mutableState = store.mutableState
    private val viewModelScope = store.scope
    private var sessionGeneration: Long by store::sessionGeneration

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
        if (isClubMembershipLimitReachedForFreeTier(currentState.product.library.clubs)) {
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

    internal val invitationLoadGenerations = mutableMapOf<String, Long>()
}
