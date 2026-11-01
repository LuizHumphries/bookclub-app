package com.bookclub.app.feature.readinggoal.store

import com.bookclub.app.feature.readinggoal.models.*
import com.bookclub.app.feature.readinggoal.services.ReadingGoalFetching
import com.bookclub.app.feature.streak.models.CalendarDay
import java.time.Instant
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive

/** StateFlow is the native observation adapter for Swift's session-owned observable fields. */
data class ReadingGoalUiState(
    val viewsByYear: Map<Int, ReadingGoalSnapshot> = emptyMap(),
    val failedYears: Set<Int> = emptySet(),
    val loadingYears: Set<Int> = emptySet(),
    val loadingMoreYears: Set<Int> = emptySet(),
    val isSaving: Boolean = false,
    val saveFailed: Boolean = false,
    val saveAtLimit: Boolean = false,
    val selectedYear: Int,
)

internal class ReadingGoalStore(
    private val service: ReadingGoalFetching,
    private val today: () -> CalendarDay = { CalendarDay(Instant.now()) },
    private val prepareReadingTimeZone: suspend () -> Unit = {},
) {
    private val mutableState = MutableStateFlow(ReadingGoalUiState(selectedYear = today().year))
    val uiState = mutableState.asStateFlow()
    val viewsByYear get() = uiState.value.viewsByYear
    val failedYears get() = uiState.value.failedYears
    val loadingYears get() = uiState.value.loadingYears
    val loadingMoreYears get() = uiState.value.loadingMoreYears
    val isSaving get() = uiState.value.isSaving
    val saveFailed get() = uiState.value.saveFailed
    var selectedYear: Int
        get() = uiState.value.selectedYear
        set(value) { mutableState.update { it.copy(selectedYear = value) } }
    private val generations = mutableMapOf<Int, Long>()
    private val loadGenerations = mutableMapOf<Int, Long>()
    private var sessionGeneration = 0L
    private var hasChosenYear = false

    val currentYear get() = today().year
    val years get() = (currentYear - yearsBack)..(currentYear + yearsAhead)
    val canShowPreviousYear get() = selectedYear > years.first
    val canShowNextYear get() = selectedYear < years.last
    fun isEditable(year: Int) = year in currentYear..(currentYear + yearsAhead)
    val currentView get() = viewsByYear[currentYear]
    val selectedView get() = viewsByYear[selectedYear]
    val isInitialLoading get() = currentView == null && currentYear !in failedYears
    val hasHomeLoadFailure get() = currentView == null && currentYear in failedYears
    val isSelectedLoading get() = selectedView == null && selectedYear !in failedYears
    val selectedFailed get() = selectedView == null && selectedYear in failedYears

    suspend fun loadIfNeeded() = loadCurrentYear(refresh = false)
    suspend fun refresh() = loadCurrentYear(refresh = true)
    private suspend fun loadCurrentYear(refresh: Boolean) {
        val sessionToken = sessionGeneration
        while (currentCoroutineContext().isActive) {
            val year = currentYear
            if (!hasChosenYear) selectedYear = year
            if (refresh || viewsByYear[year] == null) load(year)
            if (sessionGeneration != sessionToken) return
            // The account-local year can change while the request is in flight.
            if (currentYear != year) continue
            if (refresh && selectedYear != year) load(selectedYear)
            if (sessionGeneration != sessionToken || currentYear == year) return
        }
    }
    suspend fun select(year: Int) {
        if (year !in years) return
        hasChosenYear = true; selectedYear = year; load(year)
    }
    suspend fun showPreviousYear() { if (canShowPreviousYear) select(selectedYear - 1) }
    suspend fun showNextYear() { if (canShowNextYear) select(selectedYear + 1) }
    suspend fun retry() { load(selectedYear) }

    suspend fun load(year: Int) {
        val sessionToken = sessionGeneration
        val loadToken = (loadGenerations[year] ?: 0L) + 1L
        loadGenerations[year] = loadToken
        val token = (generations[year] ?: 0L) + 1L
        generations[year] = token
        mutableState.update { it.copy(loadingYears = it.loadingYears + year) }
        try {
            prepareReadingTimeZone()
            val view = service.getGoal(year, page = 1)
            if (sessionGeneration != sessionToken || generations[year] != token) return
            mutableState.update { it.copy(viewsByYear = it.viewsByYear + (year to view), failedYears = it.failedYears - year) }
        } catch (_: CancellationException) { return }
        catch (_: Throwable) {
            if (sessionGeneration != sessionToken || generations[year] != token) return
            mutableState.update { if (it.viewsByYear[year] == null) it.copy(failedYears = it.failedYears + year) else it }
        } finally {
            if (sessionGeneration == sessionToken && loadGenerations[year] == loadToken)
                mutableState.update { it.copy(loadingYears = it.loadingYears - year) }
        }
    }

    suspend fun save(targetBooks: Int, year: Int? = null, selectedBookIds: List<String>? = null): Boolean {
        val requestedYear = year ?: selectedYear
        if (!isEditable(requestedYear) || isSaving) return false
        val sessionToken = sessionGeneration
        mutableState.update { it.copy(isSaving = true, saveFailed = false, saveAtLimit = false) }
        try {
            val view = service.putGoal(requestedYear, targetBooks, selectedBookIds)
            if (sessionGeneration != sessionToken) return false
            generations[requestedYear] = (generations[requestedYear] ?: 0L) + 1L
            mutableState.update { it.copy(viewsByYear = it.viewsByYear + (requestedYear to view), failedYears = it.failedYears - requestedYear) }
            return true
        } catch (_: Throwable) {
            if (sessionGeneration != sessionToken) return false
            mutableState.update { it.copy(saveFailed = true) }
            return false
        } finally {
            if (sessionGeneration == sessionToken) mutableState.update { it.copy(isSaving = false) }
        }
    }
    fun clearSaveFailure() { mutableState.update { it.copy(saveFailed = false, saveAtLimit = false) } }

    suspend fun addBook(bookID: String, year: Int): Boolean {
        if (!isEditable(year) || isSaving) return false
        val sessionToken = sessionGeneration
        mutableState.update { it.copy(isSaving = true, saveFailed = false, saveAtLimit = false) }
        try {
            prepareReadingTimeZone()
            val latest = service.getGoal(year, page = 1)
            if (sessionGeneration != sessionToken) return false
            val books = latest.goalBooks ?: if (latest.hasGoal) {
                mutableState.update { it.copy(saveFailed = true) }
                return false
            } else emptyList()
            val ids = books.map { it.userBookId }.toMutableSet()
            if (bookID !in ids && ids.size >= 500) {
                mutableState.update { it.copy(saveFailed = true, saveAtLimit = true) }
                return false
            }
            val view = if (ids.add(bookID)) service.putGoal(year, ids.size, ids.sorted()) else latest
            if (sessionGeneration != sessionToken) return false
            generations[year] = (generations[year] ?: 0L) + 1L
            mutableState.update { it.copy(viewsByYear = it.viewsByYear + (year to view), failedYears = it.failedYears - year) }
            return true
        } catch (error: CancellationException) {
            throw error
        } catch (_: Throwable) {
            if (sessionGeneration == sessionToken) mutableState.update { it.copy(saveFailed = true) }
            return false
        } finally {
            if (sessionGeneration == sessionToken) mutableState.update { it.copy(isSaving = false) }
        }
    }

    suspend fun loadMore(year: Int, list: ReadingGoalList) {
        val view = viewsByYear[year] ?: return
        if (year in loadingMoreYears) return
        mutableState.update { it.copy(loadingMoreYears = it.loadingMoreYears + year) }
        val sessionToken = sessionGeneration
        val token = generations[year] ?: 0L
        try {
            val page = when (list) { ReadingGoalList.Finished -> view.finishedBooks.page; ReadingGoalList.Planned -> view.plannedBooks.page }
            val hasNext = when (list) { ReadingGoalList.Finished -> view.finishedBooks.hasNextPage; ReadingGoalList.Planned -> view.plannedBooks.hasNextPage }
            if (!hasNext) return
            val next = service.getGoal(year, page + 1)
            if (sessionGeneration != sessionToken || generations[year] != token) return
            mutableState.update { state ->
                val latest = state.viewsByYear[year] ?: return@update state
                val merged = when (list) {
                    ReadingGoalList.Finished -> latest.copy(finishedBooks = latest.finishedBooks.appendUnique(next.finishedBooks) { it.id })
                    ReadingGoalList.Planned -> latest.copy(plannedBooks = latest.plannedBooks.appendUnique(next.plannedBooks) { it.id })
                }
                state.copy(viewsByYear = state.viewsByYear + (year to merged))
            }
        } catch (_: Throwable) {
            // Retain rows and expose the same Show more control for explicit retry.
        } finally {
            if (sessionGeneration == sessionToken) mutableState.update { it.copy(loadingMoreYears = it.loadingMoreYears - year) }
        }
    }

    fun clearForSessionLoss() {
        sessionGeneration++
        generations.keys.toList().forEach { generations[it] = (generations[it] ?: 0L) + 1L }
        loadGenerations.clear(); hasChosenYear = false
        mutableState.value = ReadingGoalUiState(selectedYear = currentYear)
    }
    private fun <Item> ReadingGoalBookPage<Item>.appendUnique(next: ReadingGoalBookPage<Item>, id: (Item) -> String): ReadingGoalBookPage<Item> {
        val known = items.mapTo(mutableSetOf(), id)
        return copy(items = items + next.items.filter { id(it) !in known }, page = next.page, limit = next.limit, hasNextPage = next.hasNextPage)
    }
    companion object { const val yearsBack = 5; const val yearsAhead = 10 }
}

enum class ReadingGoalList { Finished, Planned }
