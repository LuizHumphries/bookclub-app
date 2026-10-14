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
import kotlinx.coroutines.launch
import com.bookclub.app.feature.clubs.state.ClubLoadHost
import com.bookclub.app.feature.clubs.state.ClubsProjectionWriter

/** Club settings update, close or reopen, leave and delete. */
internal class ClubLifecycleController(
    store: SessionStore,
    private val productRepository: ProductRepository,
    private val copy: ProductCopy,
    private val mutationIntents: MutationIntentStore,
    private val projection: ClubsProjectionWriter,
    helpers: SessionHelpers,
    host: ClubLoadHost,
) : SessionHelpers by helpers, ClubLoadHost by host {
    private val mutableState = store.mutableState
    private val viewModelScope = store.scope
    private var sessionGeneration: Long by store::sessionGeneration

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
            projection.setClubFailure(null, "clubSettingsFailed")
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
        projection.setClubMutation(active = true)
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
                projection.installClubProjection(club)
                projection.updateClubsState {
                    it.copy(
                        settingsDraft = null,
                        settingsImageReferences = it.settingsImageReferences - clubId,
                        imageErrors = it.imageErrors - clubId,
                    )
                }
                projection.setClubMutation(active = false)
                closeAllSheets()
                showToast("clubSettingsSaved")
                loadClub(clubId, force = true)
            }.onFailure {
                mutationIntents.fail(intent, it)
                projection.setClubFailure(it, "clubSettingsFailed")
            }
        }
    }

    fun closeOrReopenClub(clubId: String, reopen: Boolean) {
        if (mutableState.value.product.clubs.isMutating) return
        val intent = clubLifecycleIntent(clubId, reopen)
        val mutationId = mutationIdOrNull(intent) ?: return
        projection.setClubMutation(active = true)
        viewModelScope.launch {
            sessionRunCatching {
                if (reopen) productRepository.reopenClub(clubId, mutationId)
                else productRepository.closeClub(clubId, mutationId)
            }.onSuccess { club ->
                mutationIntents.complete(intent)
                // The accepted mutation projection wins before any refresh.
                projection.installClubProjection(club)
                projection.setClubMutation(active = false)
                closeAllSheets()
                showToast(if (reopen) "clubReopenSuccess" else "clubCloseSuccess")
                refreshClubAfterAcceptedMutation(clubId)
            }.onFailure {
                mutationIntents.fail(intent, it)
                projection.setClubFailure(it, if (reopen) "clubLifecycleFailed" else "clubLifecycleFailed")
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
        projection.setClubMutation(active = true)
        viewModelScope.launch {
            sessionRunCatching { productRepository.leaveClub(clubId, mutationId) }
                .onSuccess {
                    mutationIntents.complete(intent)
                    projection.removeClubLocally(clubId)
                    productHasLoaded = false
                    loadProduct(force = true)
                    showToast("clubLeaveSuccess")
                }
                .onFailure { error ->
                    val code = ((error as? ApiCallException)?.failure as? ApiFailure.UnexpectedStatus)?.code?.rawValue
                    if (code in setOf("CLUB_OWNERSHIP_TRANSFER_REQUIRED", "OWNERSHIP_TRANSFER_REQUIRED")) {
                        mutationIntents.complete(intent)
                        projection.setClubMutation(active = false)
                        closeAllSheets()
                        openDetail(AppRoute.ClubOwnershipTransfer(clubId))
                    } else {
                        mutationIntents.fail(intent, error)
                        projection.setClubFailure(error, "clubLeaveUnknownFailure")
                    }
                }
        }
    }

    fun deleteClub(clubId: String) {
        if (mutableState.value.product.clubs.isMutating) return
        val intent = clubDeleteIntent(clubId)
        val mutationId = mutationIdOrNull(intent) ?: return
        projection.setClubMutation(active = true)
        viewModelScope.launch {
            sessionRunCatching { productRepository.deleteClub(clubId, mutationId) }
                .onSuccess {
                    mutationIntents.complete(intent)
                    projection.removeClubLocally(clubId)
                    showToast("clubDeleteAction")
                }
                .onFailure {
                    mutationIntents.fail(intent, it)
                    projection.setClubFailure(it, "clubDeleteFailed")
                }
        }
    }
}
