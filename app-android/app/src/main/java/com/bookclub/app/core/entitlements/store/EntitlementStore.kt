package com.bookclub.app.core.entitlements.store

import com.bookclub.app.core.entitlements.models.EntitlementCapabilities
import com.bookclub.app.core.entitlements.models.EntitlementPerk
import com.bookclub.app.core.entitlements.models.EntitlementPerks
import com.bookclub.app.core.entitlements.services.EntitlementFetching
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class EntitlementUiState(
    val snapshot: EntitlementCapabilities? = null,
    val isRefreshing: Boolean = false,
)

/** Session-owned effective entitlements and account/club limits. */
internal class EntitlementStore(
    private val service: EntitlementFetching,
    private val session: () -> String?,
    private val scope: CoroutineScope,
) {
    private val mutableState = kotlinx.coroutines.flow.MutableStateFlow(EntitlementUiState())
    val state: kotlinx.coroutines.flow.StateFlow<EntitlementUiState> = mutableState
    private var generation = 0L
    private var request: Job? = null

    val snapshot: EntitlementCapabilities?
        get() = mutableState.value.snapshot

    suspend fun refresh(force: Boolean = false) {
        val scopeID = session()
        if (scopeID == null) {
            clearForSessionLoss()
            return
        }
        if (!force) {
            request?.takeIf { it.isActive }?.let { it.join(); return }
        }
        generation += 1L
        val token = generation
        request?.cancel()
        setRefreshing(true)
        val job = scope.launch {
            try {
                val value = service.getCapabilities()
                if (isCurrent(scopeID, token)) {
                    mutableState.update { current -> current.copy(snapshot = value) }
                }
            } catch (error: CancellationException) {
                throw error
            } catch (_: Throwable) {
                // Keep the last same-session projection on refresh failure.
            } finally {
                if (isCurrent(scopeID, token)) {
                    setRefreshing(false)
                    request = null
                }
            }
        }
        request = job
        job.join()
    }

    /** PERK_REQUIRED is authoritative even if a subsequent refresh fails. */
    fun reject(perk: EntitlementPerk) {
        generation += 1L
        request?.cancel()
        request = null
        setRefreshing(false)
        val value = snapshot ?: return
        val previous = value.perks
        val perks = EntitlementPerks(
            advancedStats = if (perk == EntitlementPerk.AdvancedStats) false else previous.advancedStats,
            retrospectiva = if (perk == EntitlementPerk.Retrospectiva) false else previous.retrospectiva,
            libraryImport = if (perk == EntitlementPerk.LibraryImport) false else previous.libraryImport,
        )
        mutableState.update { current ->
            current.copy(snapshot = value.copy(perks = perks))
        }
    }

    /** Fence immediately at the accepted mutation boundary; the fresh read is scheduled next. */
    fun refreshAfterMutation() {
        val scopeID = session() ?: return
        generation += 1L
        request?.cancel()
        request = null
        setRefreshing(false)
        scope.launch {
            if (session() == scopeID) refresh(force = true)
        }
    }

    fun clearForSessionLoss() {
        generation += 1L
        request?.cancel()
        request = null
        mutableState.value = EntitlementUiState()
    }

    private fun setRefreshing(value: Boolean) {
        mutableState.update { it.copy(isRefreshing = value) }
    }

    private fun isCurrent(scopeID: String, requestToken: Long): Boolean =
        session() == scopeID && generation == requestToken
}
