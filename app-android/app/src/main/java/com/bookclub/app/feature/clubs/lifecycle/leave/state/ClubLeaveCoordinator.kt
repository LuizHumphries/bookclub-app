package com.bookclub.app.feature.clubs.lifecycle.leave.state

import androidx.compose.runtime.*
import com.bookclub.app.feature.clubs.detail.models.ClubSnapshot
import com.bookclub.app.feature.clubs.lifecycle.leave.models.*
import com.bookclub.app.feature.clubs.models.APIClub
import com.bookclub.app.feature.clubs.models.APIClubMembership
import java.util.UUID
import kotlinx.coroutines.CoroutineScope

/** One departure intent. The supplied session scope outlives the dismissed detail route. */
class ClubLeaveCoordinator(
    club: APIClub?,
    memberships: List<APIClubMembership> = emptyList(),
    leave: suspend (String, String) -> Unit,
    clubList: suspend () -> List<APIClub> = { throw ClubLeaveCoordinatorError.MissingClubList },
    fullRefresh: suspend () -> ClubSnapshot = { throw ClubLeaveCoordinatorError.MissingFullRefresh },
    internal val installSnapshot: (ClubSnapshot) -> Unit = {},
    internal val forgetSnapshot: () -> Unit = {},
    internal val removeClub: () -> Unit = {},
    internal val clearClubPresentation: () -> Unit = {},
    internal val dismissDetail: () -> Unit = {},
    internal val reloadClubs: suspend () -> Boolean = { false },
    internal val routeOwnershipTransfer: () -> Unit = {},
    internal val announce: (ClubLeaveEvent) -> Unit = {},
    idProvider: () -> String = { UUID.randomUUID().toString() },
    internal val scope: CoroutineScope,
) {
    internal val leaveOperation = leave
    internal val clubListOperation = clubList
    internal val fullRefreshOperation = fullRefresh
    internal val mutationIDProvider = idProvider
    internal var generation = 0L
    internal enum class RefreshOutcome { OwnershipRequired, Forbidden, MembershipNotActive, IdempotencyKeyReused, Unknown }
    internal var pendingRefreshOutcome = RefreshOutcome.Unknown
    var club by mutableStateOf(club); internal set
    var memberships by mutableStateOf(memberships); internal set
    var phase by mutableStateOf(ClubLeavePhase.Idle); internal set
    var failure by mutableStateOf<ClubLeaveFailure?>(null); internal set
    var retryTarget by mutableStateOf(ClubLeaveRetryTarget.None); internal set
    var pendingClubID by mutableStateOf<String?>(null); internal set
    var pendingMutationID by mutableStateOf<String?>(null); internal set
    var lastMutationID by mutableStateOf<String?>(null); internal set
    val state get() = phase
    val mutationID get() = pendingMutationID
    val pendingClientMutationID get() = pendingMutationID
    val isWorking get() = phase in setOf(ClubLeavePhase.Leaving, ClubLeavePhase.ConvergingClubList, ClubLeavePhase.Refreshing)
    val isBlockingClubMutations get() = isWorking || phase == ClubLeavePhase.Confirming
    val requiresExplicitResolution get() = isWorking || retryTarget == ClubLeaveRetryTarget.Mutation || retryTarget == ClubLeaveRetryTarget.ClubListConvergence
    val canDismiss get() = !requiresExplicitResolution
}
typealias ClubDepartureCoordinator = ClubLeaveCoordinator
