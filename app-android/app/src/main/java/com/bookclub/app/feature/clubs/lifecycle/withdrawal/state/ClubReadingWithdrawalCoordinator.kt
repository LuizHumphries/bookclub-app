package com.bookclub.app.feature.clubs.lifecycle.withdrawal.state

import androidx.compose.runtime.*
import com.bookclub.app.feature.clubs.detail.models.ClubSnapshot
import com.bookclub.app.feature.clubs.lifecycle.withdrawal.models.*
import com.bookclub.app.feature.clubs.models.APIClubReading
import java.util.UUID

/** A withdrawal changes only its matching ClubReading; no personal reading owner is present. */
class ClubReadingWithdrawalCoordinator(
    snapshot: ClubSnapshot,
    val clubBookID: String,
    withdraw: suspend (String, String, String) -> APIClubReading,
    refresh: suspend () -> ClubSnapshot,
    internal val installSnapshot: (ClubSnapshot) -> Unit = {},
    internal val reloadLibrary: suspend () -> Boolean = { true },
    internal val refreshShared: suspend () -> Boolean = { true },
    internal val announce: (ClubReadingWithdrawalEvent) -> Unit = {},
    idProvider: () -> String = { UUID.randomUUID().toString() },
) {
    internal val withdrawOperation = withdraw
    internal val refreshOperation = refresh
    internal val mutationIDProvider = idProvider
    internal var generation = 0L
    internal var targetReading: APIClubReading? = null
    internal var acceptedReading: APIClubReading? = null
    var snapshot by mutableStateOf(snapshot); internal set
    var phase by mutableStateOf(ClubReadingWithdrawalPhase.Idle); internal set
    var failure by mutableStateOf<ClubReadingWithdrawalFailure?>(null); internal set
    var retryTarget by mutableStateOf(ClubReadingWithdrawalRetryTarget.None); internal set
    var pendingClubID by mutableStateOf<String?>(null); internal set
    var pendingReadingID by mutableStateOf<String?>(null); internal set
    var pendingMutationID by mutableStateOf<String?>(null); internal set
    var lastMutationID by mutableStateOf<String?>(null); internal set
    var completionEvent by mutableStateOf<ClubReadingWithdrawalEvent?>(null); internal set
    val state get() = phase
    val mutationID get() = pendingMutationID
    val pendingClientMutationID get() = pendingMutationID
    val isWorking get() = phase == ClubReadingWithdrawalPhase.Withdrawing || phase == ClubReadingWithdrawalPhase.Refreshing
    val requiresExplicitResolution get() = isWorking || retryTarget == ClubReadingWithdrawalRetryTarget.Mutation
    val canDismiss get() = !requiresExplicitResolution
}
