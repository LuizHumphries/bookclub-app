package com.bookclub.app.feature.clubs.services

import com.bookclub.app.core.network.ApiClient
import com.bookclub.app.core.product.ProductRepository
import com.bookclub.app.feature.clubs.detail.models.ClubSnapshot
import com.bookclub.app.feature.clubs.models.APIClubBook
import com.bookclub.app.feature.clubs.models.APIClubMembership
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/** Club commands and authoritative detail cache, shared by the Club presentations. */
class ClubService(val client: ApiClient, internal val onAcceptedMutation: () -> Unit = {}) {
    val contractService = com.bookclub.app.feature.clubs.services.contract.ClubContractService(client)
    internal val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    internal val snapshots = mutableMapOf<String, ClubSnapshot>()
    internal val invalidatedSnapshotIDs = mutableSetOf<String>()
    internal val clubBookOverlays = mutableMapOf<String, APIClubBook>()
    internal val memberOverlays = mutableMapOf<String, APIClubMembership?>()
    internal val clubBookTombstones = mutableSetOf<String>()
    internal val clubBookMutationEpochs = mutableMapOf<String, Long>()
    internal val clubBookLoadGenerations = mutableMapOf<String, Long>()
    internal val clubBookOverlayEpochs = mutableMapOf<String, Long>()
    internal val clubBookTombstoneEpochs = mutableMapOf<String, Long>()
    internal val snapshotTasks = mutableMapOf<String, kotlinx.coroutines.Deferred<ClubSnapshot>>()
    internal val snapshotTaskGenerations = mutableMapOf<String, Long>()
    internal var nextSnapshotTaskGeneration = 0L
    internal val inFlight = mutableSetOf<String>()
    internal val settled = mutableMapOf<String, Long>()
    internal var activeAccepts = 0
    var maxConcurrentAccepts = 0; internal set
    internal var sessionGeneration = 0L

    /** The Android shell retains services across composition, unlike an iOS shell instance. */
    fun clearForSessionLoss() {
        sessionGeneration += 1
        snapshotTasks.values.forEach { it.cancel() }
        snapshotTasks.clear(); snapshotTaskGenerations.clear(); snapshots.clear()
        invalidatedSnapshotIDs.clear(); clubBookOverlays.clear(); memberOverlays.clear()
        clubBookTombstones.clear(); clubBookMutationEpochs.clear(); clubBookLoadGenerations.clear()
        clubBookOverlayEpochs.clear(); clubBookTombstoneEpochs.clear(); settled.clear(); inFlight.clear()
    }

    companion object { internal const val CommandCooldownNanos = 1_200_000_000L }
}
