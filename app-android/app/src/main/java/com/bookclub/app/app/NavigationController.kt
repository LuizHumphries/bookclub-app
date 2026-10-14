package com.bookclub.app.app

import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.product.ProductRepository
import com.bookclub.app.core.product.changelog.*
import com.bookclub.app.core.product.clubs.*
import com.bookclub.app.core.product.library.*
import com.bookclub.app.core.product.reactions.*
import com.bookclub.app.core.product.safety.*
import com.bookclub.app.core.product.userbook.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal class NavigationController(
    private val store: SessionStore,
    private val productRepository: ProductRepository,
    private val copy: ProductCopy,
    private val mutationIntents: MutationIntentStore,
    host: NavigationHost,
) : NavigationHost by host {
    private val mutableState = store.mutableState
    private val viewModelScope = store.scope
    private var sessionGeneration: Long by store::sessionGeneration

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
                    route.route.initialScope == com.bookclub.app.core.product.reactions.ReactionsScope.Club &&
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

    fun selectBadge(id: String) {
        mutableState.update { current ->
            val badges = current.product.badges
            if (badges.items.none { it.id == id }) current
            else current.copy(product = current.product.copy(badges = badges.copy(
                selectedId = if (badges.selectedId == id) null else id,
            )))
        }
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
    internal fun discardSettingsReturn() {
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

    internal fun closeAllSheets() {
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

    fun clearAcceptedClubFeedback() {
        mutableState.update { current ->
            current.copy(
                product = current.product.copy(
                    clubs = current.product.clubs.copy(acceptedFeedbackClubId = null),
                ),
            )
        }
    }

    /** Club whose settings form opened Invitations; only Back from that route reopens it. */
    internal var settingsReturnClubId: String? = null
}
