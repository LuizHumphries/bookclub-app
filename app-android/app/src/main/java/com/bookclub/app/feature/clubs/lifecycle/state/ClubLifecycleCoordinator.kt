package com.bookclub.app.feature.clubs.lifecycle.state

import androidx.compose.runtime.*
import com.bookclub.app.feature.clubs.detail.models.ClubSnapshot
import com.bookclub.app.feature.clubs.lifecycle.models.*
import com.bookclub.app.feature.clubs.models.APIClub
import com.bookclub.app.feature.clubs.models.ClubState
import java.util.UUID

/** The caller owns the task; generations fence every superseded lifecycle intent. */
class ClubLifecycleCoordinator(
    club: APIClub?,
    close: suspend (String) -> APIClub,
    reopen: suspend (String) -> APIClub,
    fetch: suspend () -> APIClub = { throw ClubLifecycleCoordinatorError.MissingAuthoritativeFetch },
    refresh: suspend () -> APIClub? = { throw ClubLifecycleCoordinatorError.MissingDetailRefresh },
    internal val refreshProjection: (suspend () -> ClubSnapshot)? = null,
    internal val reloadLibrary: suspend () -> Unit = {},
    installReturnedClub: (APIClub) -> Unit = {},
    installRefreshedSnapshot: (ClubSnapshot) -> Unit = {},
    internal val forgetAndDismiss: () -> Unit = {},
    internal val announce: (ClubLifecycleEvent) -> Unit = {},
    internal val returnedClubInstalled: (ClubLifecycleOperation) -> Unit = {},
    idProvider: () -> String = { UUID.randomUUID().toString() },
) {
    internal val closeOperation = close
    internal val reopenOperation = reopen
    internal val fetchAuthoritativeClub = fetch
    internal val refreshDetail = refresh
    internal val installClub = installReturnedClub
    internal val installSnapshot = installRefreshedSnapshot
    internal val mutationIDProvider = idProvider
    internal var generation = 0L
    internal var desiredStateAfterMutation: ClubState? = null
    internal var reconciliation: Reconciliation? = null

    internal sealed interface Reconciliation {
        data class Conflict(val operation: ClubLifecycleOperation, val desiredState: ClubState) : Reconciliation
        data class AccessChanged(val operation: ClubLifecycleOperation) : Reconciliation
        data class NotFound(val operation: ClubLifecycleOperation) : Reconciliation
    }
    var club by mutableStateOf(club); internal set
    var phase by mutableStateOf(ClubLifecyclePhase.Idle); internal set
    var operation by mutableStateOf<ClubLifecycleOperation?>(null); internal set
    var failure by mutableStateOf<ClubLifecycleFailure?>(null); internal set
    var pendingMutationID by mutableStateOf<String?>(null); internal set
    var lastMutationID by mutableStateOf<String?>(null); internal set
    var retryTarget by mutableStateOf(ClubLifecycleRetryTarget.None); internal set
    val state get() = phase
    val currentClub get() = club
    val mutationID get() = pendingMutationID
    val pendingClientMutationID get() = pendingMutationID
    val isWorking get() = phase in setOf(ClubLifecyclePhase.Closing, ClubLifecyclePhase.Reopening, ClubLifecyclePhase.Refreshing)
    val canStartLifecycleMutation get() = retryTarget == ClubLifecycleRetryTarget.None && phase !in setOf(ClubLifecyclePhase.Closing, ClubLifecyclePhase.Reopening)
    val isMutationInFlight get() = phase == ClubLifecyclePhase.Closing || phase == ClubLifecyclePhase.Reopening
}
