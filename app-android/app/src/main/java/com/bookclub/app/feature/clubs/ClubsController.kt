package com.bookclub.app.feature.clubs

import com.bookclub.app.app.*
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.network.ApiCallException
import com.bookclub.app.core.network.ApiFailure
import com.bookclub.app.core.product.ProductRepository
import com.bookclub.app.core.product.catalog.CatalogBook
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
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal class ClubsController(
    private val store: SessionStore,
    private val productRepository: ProductRepository,
    private val copy: ProductCopy,
    private val profileImages: ProfileImageStore,
    private val mutationIntents: MutationIntentStore,
    helpers: SessionHelpers,
    host: ClubsHost,
) : SessionHelpers by helpers, ClubsHost by host {
    private val mutableState = store.mutableState
    private val viewModelScope = store.scope
    private var sessionGeneration: Long by store::sessionGeneration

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

    internal val clubRemovalGenerations = mutableMapOf<String, Long>()

    internal val clubLoadGenerations = mutableMapOf<String, Long>()

    internal val pastReadReviewLoadGenerations = mutableMapOf<String, Long>()

    internal val sharedClubBookLoadGenerations = mutableMapOf<String, Long>()

    internal val sharedClubBookJobs = mutableMapOf<String, Job>()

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

    internal fun updateClubsState(transform: (ClubsUiState) -> ClubsUiState) {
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

    internal fun setClubMutation(active: Boolean) {
        updateClubsState {
            it.copy(
                isMutating = active,
                mutationMessage = if (active) null else it.mutationMessage,
                mutationFailed = false,
                mutationErrorCode = null,
            )
        }
    }

    internal fun setClubFailure(error: Throwable?, fallbackKey: String) {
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

    internal fun upsertClub(clubs: List<Club>, club: Club, front: Boolean = false): List<Club> {
        val rest = clubs.filterNot { it.id == club.id }
        if (front) return listOf(club) + rest
        val originalIndex = clubs.indexOfFirst { it.id == club.id }
        if (originalIndex < 0) return rest + club
        return rest.toMutableList().also { it.add(originalIndex.coerceAtMost(it.size), club) }
    }

    internal fun installClubProjection(club: Club) {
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

    internal fun removeClubLocally(clubId: String) {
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
    internal fun publishMembershipChange(clubId: String, membershipId: String, updated: ClubMembership?) {
        clubLoadGenerations[clubId] = (clubLoadGenerations[clubId] ?: 0L) + 1L
        mutableState.update { current ->
            current.copy(
                product = current.product.copy(
                    clubs = current.product.clubs.applyingMembershipChange(clubId, membershipId, updated),
                )
            )
        }
    }

    internal fun replaceMembership(clubId: String, membership: ClubMembership) =
        publishMembershipChange(clubId, membership.id, membership)

    internal fun replaceClubBook(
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

    /**
     * Personal book responses update the shelf immediately. The same accepted response must
     * then converge any Club surface that is already carrying this book, including the
     * shared-reading round projection. Each loader keeps its own generation fence, so a
     * failed follow-up GET cannot undo the confirmed local mutation.
     */
    internal fun refreshClubProjectionsAfterLibraryMutation(userBookId: String) {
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

    private companion object {
        const val CREATE_CLUB_IMAGE_KEY = "__create__"
    }
}
