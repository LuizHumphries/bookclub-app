package com.bookclub.app.feature.clubs.lifecycle.leave.models

enum class ClubLeavePhase { Idle, Confirming, Leaving, ConvergingClubList, Refreshing, RetryableFailure, AccessChanged, OwnershipTransferRequired, DeterministicFailure, Succeeded }
sealed interface ClubLeaveFailure {
    data object Connectivity : ClubLeaveFailure
    data object ClubListConvergence : ClubLeaveFailure
    data object FullRefresh : ClubLeaveFailure
    data object Forbidden : ClubLeaveFailure
    data object MembershipNotActive : ClubLeaveFailure
    data object NotFound : ClubLeaveFailure
    data object ClubStillPresent : ClubLeaveFailure
    data object OwnershipRequired : ClubLeaveFailure
    data object IdempotencyKeyReused : ClubLeaveFailure
    data class Unknown(val code: String) : ClubLeaveFailure
}
enum class ClubLeaveRetryTarget { None, Mutation, ClubListConvergence, FullRefresh }
enum class ClubLeaveEvent { Accepted, Converged, AccessChanged, OwnershipTransferRequired, Failure, RefreshFailed }
sealed class ClubLeaveCoordinatorError : Exception() {
    data object MissingClubList : ClubLeaveCoordinatorError()
    data object MissingFullRefresh : ClubLeaveCoordinatorError()
}
