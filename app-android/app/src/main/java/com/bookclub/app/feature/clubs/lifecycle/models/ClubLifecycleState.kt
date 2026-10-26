package com.bookclub.app.feature.clubs.lifecycle.models

import com.bookclub.app.feature.clubs.models.ClubState

enum class ClubLifecycleOperation { Close, Reopen }
enum class ClubLifecyclePhase { Idle, ConfirmingClose, Closing, Reopening, Refreshing, RetryableFailure, DeterministicFailure, AccessChanged, NotFound }
sealed interface ClubLifecycleFailure {
    data object Connectivity : ClubLifecycleFailure
    data object Refresh : ClubLifecycleFailure
    data object Forbidden : ClubLifecycleFailure
    data object NotFound : ClubLifecycleFailure
    data object IdempotencyKeyReused : ClubLifecycleFailure
    data object Conflict : ClubLifecycleFailure
    data class Unknown(val code: String) : ClubLifecycleFailure
}
enum class ClubLifecycleRetryTarget { None, Mutation, AuthoritativeFetch, FullRefresh }
sealed interface ClubLifecycleEvent {
    data class ReturnedClubInstalled(val operation: ClubLifecycleOperation) : ClubLifecycleEvent
    data class MutationSucceeded(val operation: ClubLifecycleOperation) : ClubLifecycleEvent
    data object AccessChanged : ClubLifecycleEvent
    data object RefreshFailed : ClubLifecycleEvent
    data object NotFound : ClubLifecycleEvent
}
sealed class ClubLifecycleCoordinatorError : Exception() {
    data object MissingAuthoritativeFetch : ClubLifecycleCoordinatorError()
    data object MissingDetailRefresh : ClubLifecycleCoordinatorError()
    data object LibraryRefreshFailed : ClubLifecycleCoordinatorError()
    data class RefreshStateMismatch(val expected: ClubState, val actual: ClubState) : ClubLifecycleCoordinatorError()
}
