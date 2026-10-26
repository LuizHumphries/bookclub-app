package com.bookclub.app.feature.readinginsights.store

import com.bookclub.app.core.entitlements.models.EntitlementPerk
import com.bookclub.app.core.network.ApiCallException
import com.bookclub.app.core.network.ApiFailure
import com.bookclub.app.feature.readinginsights.models.AdvancedStatsSnapshot
import com.bookclub.app.feature.readinginsights.models.ReadingInsightsRange
import com.bookclub.app.feature.readinginsights.models.RetrospectivaSnapshot
import com.bookclub.app.feature.readinginsights.services.ReadingInsightsFetching
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import java.time.LocalDate

data class ReadingInsightsUiState(
    val stats: AdvancedStatsSnapshot? = null,
    val isLoadingStats: Boolean = false,
    val statsFailed: Boolean = false,
    val unlockedYears: List<Int> = emptyList(),
    val yearsLoaded: Boolean = false,
    val yearsFailed: Boolean = false,
    val retrospectiva: RetrospectivaSnapshot? = null,
    val selectedYear: Int? = null,
    val isLoadingRetrospectiva: Boolean = false,
    val retrospectivaErrorCode: String? = null,
)

/** Account-scoped Stats and explicitly selected Retrospectiva requests. */
internal class ReadingInsightsStore(
    private val service: ReadingInsightsFetching,
    private val session: () -> String?,
    private val today: () -> LocalDate,
    private val canOpenNewYears: () -> Boolean,
    private val prepareReadingTimeZone: suspend () -> Unit,
    private val onPerkRejected: suspend (EntitlementPerk) -> Unit,
) {
    private val mutableState = MutableStateFlow(ReadingInsightsUiState())
    val state: StateFlow<ReadingInsightsUiState> = mutableState
    private var statsGeneration = 0L
    private var yearsGeneration = 0L
    private var storyGeneration = 0L
    private var requestedRange: ReadingInsightsRange? = null

    val uiState: ReadingInsightsUiState get() = mutableState.value
    val canOpenRetrospectiva: Boolean get() = canOpenNewYears() || uiState.unlockedYears.isNotEmpty()
    val years: List<Int>
        get() {
            val current = today().year.coerceIn(2000, 2200)
            return if (canOpenNewYears()) {
                (uiState.unlockedYears + (2000..current)).distinct().sortedDescending()
            } else {
                uiState.unlockedYears
            }
        }

    suspend fun loadStats(range: ReadingInsightsRange? = null) {
        val scopeID = session() ?: return
        requestedRange = range
        statsGeneration += 1L
        val token = statsGeneration
        updateState { it.copy(isLoadingStats = true, statsFailed = false) }
        try {
            prepareReadingTimeZone()
            if (!isCurrent(scopeID, statsGeneration, token)) return
            val value = service.getAdvancedStats(range)
            if (!isCurrent(scopeID, statsGeneration, token)) return
            updateState { it.copy(stats = value) }
        } catch (error: CancellationException) {
            throw error
        } catch (error: Throwable) {
            if (!isCurrent(scopeID, statsGeneration, token)) return
            updateState { it.copy(statsFailed = true) }
            if (error.apiCode() == "PERK_REQUIRED") onPerkRejected(EntitlementPerk.AdvancedStats)
        } finally {
            if (isCurrent(scopeID, statsGeneration, token)) updateState { it.copy(isLoadingStats = false) }
        }
    }

    suspend fun refreshStats() = loadStats(requestedRange)

    suspend fun refreshUnlockedYears() {
        val scopeID = session() ?: return
        yearsGeneration += 1L
        val token = yearsGeneration
        try {
            val value = service.getUnlockedYears()
            if (!isCurrent(scopeID, yearsGeneration, token)) return
            updateState { it.copy(unlockedYears = value.years, yearsLoaded = true, yearsFailed = false) }
        } catch (error: CancellationException) {
            throw error
        } catch (_: Throwable) {
            if (isCurrent(scopeID, yearsGeneration, token)) updateState { it.copy(yearsFailed = true) }
        }
    }

    /** This GET deliberately opens only the selected year; other years are not prefetched. */
    suspend fun openRetrospectiva(year: Int? = null) {
        val scopeID = session() ?: return
        val current = uiState
        val chosen = year ?: current.selectedYear ?: current.unlockedYears.firstOrNull()
            ?: (today().year - 1).coerceIn(2000, 2200)
        if (chosen !in years) return
        storyGeneration += 1L
        val token = storyGeneration
        updateState {
            it.copy(
                selectedYear = chosen,
                isLoadingRetrospectiva = true,
                retrospectivaErrorCode = null,
                retrospectiva = it.retrospectiva?.takeIf { story -> story.year == chosen },
            )
        }
        try {
            prepareReadingTimeZone()
            if (!isCurrent(scopeID, storyGeneration, token)) return
            val value = service.getRetrospectiva(chosen)
            if (!isCurrent(scopeID, storyGeneration, token)) return
            updateState { it.copy(retrospectiva = value) }
            refreshUnlockedYears()
        } catch (error: CancellationException) {
            throw error
        } catch (error: Throwable) {
            if (!isCurrent(scopeID, storyGeneration, token)) return
            val code = error.apiCode() ?: "REQUEST_FAILED"
            updateState { it.copy(retrospectivaErrorCode = code) }
            if (code == "PERK_REQUIRED") {
                onPerkRejected(EntitlementPerk.Retrospectiva)
                refreshUnlockedYears()
            }
        } finally {
            if (isCurrent(scopeID, storyGeneration, token)) {
                updateState { it.copy(isLoadingRetrospectiva = false) }
            }
        }
    }

    fun clearForSessionLoss() {
        statsGeneration += 1L
        yearsGeneration += 1L
        storyGeneration += 1L
        requestedRange = null
        mutableState.value = ReadingInsightsUiState()
    }

    private fun isCurrent(scopeID: String, current: Long, token: Long): Boolean =
        session() == scopeID && current == token

    private fun updateState(transform: (ReadingInsightsUiState) -> ReadingInsightsUiState) {
        mutableState.update(transform)
    }

    private fun Throwable.apiCode(): String? =
        ((this as? ApiCallException)?.failure as? ApiFailure.UnexpectedStatus)?.code?.rawValue
}
