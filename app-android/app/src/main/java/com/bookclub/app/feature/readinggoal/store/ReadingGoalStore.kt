package com.bookclub.app.feature.readinggoal.store

import com.bookclub.app.app.SessionState
import com.bookclub.app.app.SessionStore
import com.bookclub.app.feature.readinggoal.services.ReadingGoalFetching
import com.bookclub.app.feature.readinggoal.models.ReadingGoalBookPage
import com.bookclub.app.feature.readinggoal.models.ReadingGoalFinishedBook
import com.bookclub.app.feature.readinggoal.models.ReadingGoalList
import com.bookclub.app.feature.readinggoal.models.ReadingGoalPlannedBook
import com.bookclub.app.feature.readinggoal.models.ReadingGoalSnapshot
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Observable state for the yearly snapshots, matching iOS ReadingGoalStore properties. */
data class ReadingGoalUiState(
    val viewsByYear: Map<Int, ReadingGoalSnapshot> = emptyMap(),
    val failedYears: Set<Int> = emptySet(),
    val loadingYears: Set<Int> = emptySet(),
    val loadingMoreYears: Set<Int> = emptySet(),
    val isSaving: Boolean = false,
    val saveFailed: Boolean = false,
    val selectedYear: Int = 0,
    val hasChosenYear: Boolean = false,
)

/** Session-owned state and requests for Meta de leitura. */
internal class ReadingGoalStore(
    private val store: SessionStore,
    private val service: ReadingGoalFetching,
) {
    private val mutableState = store.mutableState
    private val viewModelScope = store.scope
    val uiState: StateFlow<ReadingGoalUiState> = mutableState
        .map { it.product.readingGoal }
        .stateIn(viewModelScope, SharingStarted.Eagerly, mutableState.value.product.readingGoal)
    private var sessionGeneration: Long by store::sessionGeneration
    private var sessionEpoch = 0L
    private val yearGenerations = mutableMapOf<Int, Long>()
    private val loadRequestTokens = mutableMapOf<Int, Long>()
    private val loadJobs = mutableMapOf<Int, Job>()

    val currentYear: Int get() = mutableState.value.product.streak.today.year
    val years: IntRange get() = (currentYear - YEARS_BACK)..(currentYear + YEARS_AHEAD)
    val selectedYear: Int get() = uiState.value.selectedYear.takeIf { it != 0 } ?: currentYear
    val selectedView: ReadingGoalSnapshot? get() = uiState.value.viewsByYear[selectedYear]
    val currentView: ReadingGoalSnapshot? get() = uiState.value.viewsByYear[currentYear]
    val selectedFailed: Boolean get() = selectedYear in uiState.value.failedYears
    val isInitialLoading: Boolean get() = currentView == null && currentYear !in uiState.value.failedYears
    val hasHomeLoadFailure: Boolean get() = currentView == null && currentYear in uiState.value.failedYears
    val isSaving: Boolean get() = uiState.value.isSaving
    val saveFailed: Boolean get() = uiState.value.saveFailed
    val loadingMoreYears: Set<Int> get() = uiState.value.loadingMoreYears
    val canShowPreviousYear: Boolean get() = selectedYear > years.first
    val canShowNextYear: Boolean get() = selectedYear < years.last

    fun isEditable(year: Int): Boolean = year in currentYear..(currentYear + YEARS_AHEAD)

    fun loadIfNeeded() {
        val goal = mutableState.value.product.readingGoal
        if (goal.viewsByYear[currentYear] == null && currentYear !in goal.failedYears && currentYear !in goal.loadingYears) {
            load(currentYear)
        }
    }

    /** Reloads the account year and the currently selected year, preserving a chosen year. */
    fun refresh() {
        val goal = mutableState.value.product.readingGoal
        if (!goal.hasChosenYear) setSelectedYear(currentYear, chosen = false)
        load(currentYear)
        val selected = mutableState.value.product.readingGoal.selectedYear
        if (selected != currentYear) load(selected)
    }

    fun refreshIfIdle(forceTimeZoneRefresh: Boolean = false) {
        if (!mutableState.value.product.readingGoal.hasChosenYear) setSelectedYear(currentYear, chosen = false)
        val goal = mutableState.value.product.readingGoal
        if (currentYear !in goal.loadingYears) load(currentYear, forceTimeZoneRefresh)
        val selected = mutableState.value.product.readingGoal.selectedYear
        if (selected != currentYear && selected !in goal.loadingYears) load(selected, forceTimeZoneRefresh)
    }

    fun select(year: Int) {
        if (year !in years) return
        setSelectedYear(year, chosen = true)
        load(year)
    }

    fun showPreviousYear() {
        val goal = mutableState.value.product.readingGoal
        if (goal.selectedYear > years.first) select(goal.selectedYear - 1)
    }

    fun showNextYear() {
        val goal = mutableState.value.product.readingGoal
        if (goal.selectedYear < years.last) select(goal.selectedYear + 1)
    }

    fun retry() = load(mutableState.value.product.readingGoal.selectedYear.takeIf { it != 0 } ?: currentYear)

    fun load(year: Int, forceTimeZoneRefresh: Boolean = false) {
        if (year !in years || mutableState.value.session !is SessionState.Authenticated) return
        val accountId = (mutableState.value.session as? SessionState.Authenticated)?.user?.id ?: return
        val capturedSession = sessionGeneration
        val capturedEpoch = sessionEpoch
        val token = (yearGenerations[year] ?: 0L) + 1L
        val requestToken = (loadRequestTokens[year] ?: 0L) + 1L
        yearGenerations[year] = token
        loadRequestTokens[year] = requestToken
        loadJobs.remove(year)?.cancel()
        mutableState.update { current ->
            current.copy(product = current.product.copy(
                readingGoal = current.product.readingGoal.copy(
                    loadingYears = current.product.readingGoal.loadingYears + year,
                ),
            ))
        }
        loadJobs[year] = viewModelScope.launch {
            try {
                store.synchronizeReadingTimeZone(accountId, capturedSession, forceRefresh = forceTimeZoneRefresh)
                if (!isCurrent(capturedSession, capturedEpoch, year, token)) return@launch
                val snapshot = service.getGoal(year, page = 1)
                if (!isCurrent(capturedSession, capturedEpoch, year, token)) return@launch
                mutableState.update { current ->
                    val goal = current.product.readingGoal
                    current.copy(product = current.product.copy(readingGoal = goal.copy(
                        viewsByYear = goal.viewsByYear + (year to snapshot),
                        failedYears = goal.failedYears - year,
                    )))
                }
            } catch (error: CancellationException) {
                throw error
            } catch (_: Throwable) {
                if (isSessionCurrent(capturedSession, capturedEpoch) && loadRequestTokens[year] == requestToken) {
                    mutableState.update { current ->
                        val goal = current.product.readingGoal
                        val failed = if (goal.viewsByYear[year] == null) goal.failedYears + year else goal.failedYears
                        current.copy(product = current.product.copy(readingGoal = goal.copy(failedYears = failed)))
                    }
                }
            } finally {
                if (isSessionCurrent(capturedSession, capturedEpoch) && loadRequestTokens[year] == requestToken) {
                    mutableState.update { current ->
                        current.copy(product = current.product.copy(readingGoal = current.product.readingGoal.copy(
                            loadingYears = current.product.readingGoal.loadingYears - year,
                        )))
                    }
                    loadJobs.remove(year)
                }
            }
        }
    }

    suspend fun save(targetBooks: Int, year: Int? = null): Boolean {
        val selectedYear = year ?: mutableState.value.product.readingGoal.selectedYear.takeIf { it != 0 } ?: currentYear
        if (!isEditable(selectedYear) || mutableState.value.product.readingGoal.isSaving) return false
        val accountId = (mutableState.value.session as? SessionState.Authenticated)?.user?.id ?: return false
        val capturedSession = sessionGeneration
        val capturedEpoch = sessionEpoch
        mutableState.update { current ->
            current.copy(product = current.product.copy(readingGoal = current.product.readingGoal.copy(
                isSaving = true,
                saveFailed = false,
            )))
        }
        try {
            store.synchronizeReadingTimeZone(accountId, capturedSession)
            if (!isCurrent(capturedSession, capturedEpoch)) return false
            val snapshot = service.putGoal(selectedYear, targetBooks)
            if (!isCurrent(capturedSession, capturedEpoch)) return false
            yearGenerations[selectedYear] = (yearGenerations[selectedYear] ?: 0L) + 1L
            mutableState.update { current ->
                val goal = current.product.readingGoal
                current.copy(product = current.product.copy(readingGoal = goal.copy(
                    viewsByYear = goal.viewsByYear + (selectedYear to snapshot),
                    failedYears = goal.failedYears - selectedYear,
                )))
            }
            return true
        } catch (error: CancellationException) {
            throw error
        } catch (_: Throwable) {
            if (!isCurrent(capturedSession, capturedEpoch)) return false
            mutableState.update { current ->
                current.copy(product = current.product.copy(readingGoal = current.product.readingGoal.copy(saveFailed = true)))
            }
            return false
        } finally {
            if (isCurrent(capturedSession, capturedEpoch)) {
                mutableState.update { current ->
                    current.copy(product = current.product.copy(readingGoal = current.product.readingGoal.copy(isSaving = false)))
                }
            }
        }
    }

    fun clearSaveFailure() {
        mutableState.update { current ->
            current.copy(product = current.product.copy(readingGoal = current.product.readingGoal.copy(saveFailed = false)))
        }
    }

    fun loadMore(year: Int, list: ReadingGoalList) {
        val goal = mutableState.value.product.readingGoal
        val snapshot = goal.viewsByYear[year] ?: return
        if (year in goal.loadingMoreYears || mutableState.value.session !is SessionState.Authenticated) return
        val accountId = (mutableState.value.session as? SessionState.Authenticated)?.user?.id ?: return
        val capturedSession = sessionGeneration
        val capturedEpoch = sessionEpoch
        val token = yearGenerations[year] ?: 0L
        val page = when (list) {
            ReadingGoalList.Finished -> snapshot.finishedBooks
            ReadingGoalList.Planned -> snapshot.plannedBooks
        }
        if (!page.hasNextPage) return
        mutableState.update { current ->
            current.copy(product = current.product.copy(readingGoal = current.product.readingGoal.copy(
                loadingMoreYears = current.product.readingGoal.loadingMoreYears + year,
            )))
        }
        viewModelScope.launch {
            try {
                store.synchronizeReadingTimeZone(accountId, capturedSession)
                if (!isCurrent(capturedSession, capturedEpoch, year, token)) return@launch
                val next = service.getGoal(year, page.page + 1)
                if (!isCurrent(capturedSession, capturedEpoch, year, token)) return@launch
                mutableState.update { current ->
                    val goalNow = current.product.readingGoal
                    val latest = goalNow.viewsByYear[year] ?: return@update current
                    val merged = when (list) {
                        ReadingGoalList.Finished -> latest.copy(finishedBooks = latest.finishedBooks.appendUnique(next.finishedBooks) { it.id })
                        ReadingGoalList.Planned -> latest.copy(plannedBooks = latest.plannedBooks.appendUnique(next.plannedBooks) { it.id })
                    }
                    current.copy(product = current.product.copy(readingGoal = goalNow.copy(viewsByYear = goalNow.viewsByYear + (year to merged))))
                }
            } catch (error: CancellationException) {
                throw error
            } catch (_: Throwable) {
                // Keep the current rows and allow Show more to be retried.
            } finally {
                // A refresh or save may supersede this page in the same session. Its rows are
                // stale, but the in-flight marker still belongs to this session's request.
                if (isSessionCurrent(capturedSession, capturedEpoch)) {
                    mutableState.update { current ->
                        current.copy(product = current.product.copy(readingGoal = current.product.readingGoal.copy(
                            loadingMoreYears = current.product.readingGoal.loadingMoreYears - year,
                        )))
                    }
                }
            }
        }
    }

    /** Invalidates every coroutine and the session-owned snapshot at sign-out/account change. */
    fun clearForSessionLoss() {
        sessionEpoch += 1L
        yearGenerations.keys.toList().forEach { yearGenerations[it] = (yearGenerations[it] ?: 0L) + 1L }
        loadJobs.values.forEach(Job::cancel)
        loadJobs.clear()
        yearGenerations.clear()
        loadRequestTokens.clear()
        mutableState.update { current ->
            current.copy(product = current.product.copy(readingGoal = ReadingGoalUiState()))
        }
    }

    private fun setSelectedYear(year: Int, chosen: Boolean) {
        mutableState.update { current ->
            current.copy(product = current.product.copy(readingGoal = current.product.readingGoal.copy(
                selectedYear = year,
                hasChosenYear = chosen || current.product.readingGoal.hasChosenYear,
            )))
        }
    }

    private fun isCurrent(session: Long, epoch: Long, year: Int? = null, token: Long? = null): Boolean =
        session == sessionGeneration && epoch == sessionEpoch &&
            (year == null || token == null || yearGenerations[year] == token)

    private fun isSessionCurrent(session: Long, epoch: Long): Boolean =
        session == sessionGeneration && epoch == sessionEpoch

    private fun <T> ReadingGoalBookPage<T>.appendUnique(next: ReadingGoalBookPage<T>, id: (T) -> String): ReadingGoalBookPage<T> {
        val known = items.mapTo(mutableSetOf(), id)
        return copy(
            items = items + next.items.filter { id(it) !in known },
            page = next.page,
            limit = next.limit,
            hasNextPage = next.hasNextPage,
        )
    }

    companion object {
        const val YEARS_BACK = 5
        const val YEARS_AHEAD = 10
    }
}
