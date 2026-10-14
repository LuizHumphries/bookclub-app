package com.bookclub.app.feature.sharedreading.state

import com.bookclub.app.app.*
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.product.ProductRepository
import com.bookclub.app.core.product.changelog.*
import com.bookclub.app.core.product.clubs.*
import com.bookclub.app.core.product.library.*
import com.bookclub.app.core.product.reactions.*
import com.bookclub.app.core.product.safety.*
import com.bookclub.app.core.product.sharedreading.SharedReadingRound
import com.bookclub.app.core.product.userbook.*
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.supervisorScope

internal class SharedReadingController(
    private val store: SessionStore,
    private val productRepository: ProductRepository,
    private val copy: ProductCopy,
    private val mutationIntents: MutationIntentStore,
    helpers: SessionHelpers,
    host: SharedReadingHost,
) : SessionHelpers by helpers, SharedReadingHost by host {
    private val mutableState = store.mutableState
    private val viewModelScope = store.scope
    private var sessionGeneration: Long by store::sessionGeneration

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

    internal val sharedReadingLoadGenerations = mutableMapOf<String, Long>()

    internal val sharedReadingJobs = mutableMapOf<String, Job>()
}
