package com.bookclub.app.feature.clubs.state

import com.bookclub.app.app.*
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.product.ProductRepository
import com.bookclub.app.core.product.changelog.*
import com.bookclub.app.core.product.clubs.*
import com.bookclub.app.core.product.library.*
import com.bookclub.app.core.product.reactions.*
import com.bookclub.app.core.product.safety.*
import com.bookclub.app.core.product.userbook.*
import com.bookclub.app.core.settings.ProfileImageException
import com.bookclub.app.core.settings.ProfileImageStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.bookclub.app.feature.clubs.state.ClubLoadHost
import com.bookclub.app.feature.clubs.state.ClubsProjectionWriter

/** Create-Club and Club-settings drafts, image preparation and Club creation. */
internal class ClubDraftsController(
    store: SessionStore,
    private val productRepository: ProductRepository,
    private val copy: ProductCopy,
    private val profileImages: ProfileImageStore,
    private val mutationIntents: MutationIntentStore,
    private val projection: ClubsProjectionWriter,
    helpers: SessionHelpers,
    host: ClubLoadHost,
) : SessionHelpers by helpers, ClubLoadHost by host {
    private val mutableState = store.mutableState
    private val viewModelScope = store.scope
    private var sessionGeneration: Long by store::sessionGeneration

    fun updateCreateClubName(value: String) = projection.updateClubsState { it.copy(createName = value, createError = null) }

    fun updateCreateClubDescription(value: String) = projection.updateClubsState {
        it.copy(createDescription = value, createError = null)
    }

    fun setCreateClubAllowsReadingImport(value: Boolean) = projection.updateClubsState {
        it.copy(createAllowsReadingImport = value)
    }

    fun setCreateClubReadingRules(readingMode: String, durationDays: Int, lateJoinPolicy: String) =
        projection.updateClubsState {
            it.copy(
                createReadingMode = readingMode,
                createSharedReadingDurationDays = durationDays,
                createLateJoinPolicy = lateJoinPolicy,
            )
        }

    fun selectCreateClubImage(data: ByteArray) = prepareClubImage(null, data)

    fun removeCreateClubImage() = projection.updateClubsState {
        it.copy(createImageReference = null, imageErrors = it.imageErrors - CREATE_CLUB_IMAGE_KEY)
    }

    fun selectClubSettingsImage(clubId: String, data: ByteArray) = prepareClubImage(clubId, data)

    fun removeClubSettingsImage(clubId: String) = projection.updateClubsState {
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
            projection.updateClubsState { it.copy(createError = copy.text("enterName", mutableState.value.language)) }
            return
        }
        val intent = clubCreateIntent()
        val mutationId = mutationIdOrNull(intent) ?: return
        projection.updateClubsState { it.copy(isCreating = true, createError = null) }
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
                projection.clubRemovalGenerations.remove(club.id)
                mutableState.update { current ->
                    current.copy(
                        selectedTab = AppTab.Clubs,
                        detailRoute = AppRoute.Club(club.id),
                        detailBackStack = emptyList(),
                        product = current.product.copy(
                            library = current.product.library.copy(
                                clubs = projection.upsertClub(current.product.library.clubs, club, front = true)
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
                projection.updateClubsState {
                    it.copy(
                        isCreating = false,
                        createError = clubError(error, mutableState.value.language, "clubCreateFailed"),
                    )
                }
            }
        }
    }

    private fun prepareClubImage(clubId: String?, data: ByteArray) {
        val key = clubId ?: CREATE_CLUB_IMAGE_KEY
        projection.updateClubsState { it.copy(imageErrors = it.imageErrors - key) }
        viewModelScope.launch {
            sessionRunCatching {
                withContext(Dispatchers.Default) { profileImages.clubImageReference(data) }
            }.onSuccess { reference ->
                projection.updateClubsState {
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
                projection.updateClubsState {
                    it.copy(imageErrors = it.imageErrors + (key to copy.text(messageKey, mutableState.value.language)))
                }
            }
        }
    }

    private companion object {
        const val CREATE_CLUB_IMAGE_KEY = "__create__"
    }
}
