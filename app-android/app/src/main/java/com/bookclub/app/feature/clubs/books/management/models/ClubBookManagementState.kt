package com.bookclub.app.feature.clubs.books.management.models

enum class ClubBookManagementIntent { Archive, Unarchive, Delete }
enum class ClubBookManagementPhase { Idle, ConfirmingArchive, ConfirmingDelete, Archiving, Unarchiving, Deleting, Refreshing, RetryableFailure, DeterministicFailure, Succeeded }
sealed interface ClubBookManagementFailure {
    data object Connectivity : ClubBookManagementFailure
    data object Refresh : ClubBookManagementFailure
    data object InUse : ClubBookManagementFailure
    data object LimitReached : ClubBookManagementFailure
    data object NotAvailable : ClubBookManagementFailure
    data object NotFound : ClubBookManagementFailure
    data object ClubClosed : ClubBookManagementFailure
    data object MembershipNotActive : ClubBookManagementFailure
    data object Forbidden : ClubBookManagementFailure
    data object IdempotencyKeyReused : ClubBookManagementFailure
    data object ResponseMismatch : ClubBookManagementFailure
    data class Unknown(val code: String) : ClubBookManagementFailure
}
enum class ClubBookManagementRetryTarget { None, Mutation, Refresh }
enum class ClubBookManagementEvent { Archived, Unarchived, Deleted, InUse, RefreshFailed }
sealed class ClubBookManagementError : Exception() { data object ResponseIdentityMismatch : ClubBookManagementError() }
