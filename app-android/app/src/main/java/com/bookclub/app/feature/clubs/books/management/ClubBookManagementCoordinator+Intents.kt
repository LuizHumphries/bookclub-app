package com.bookclub.app.feature.clubs.books.management

import com.bookclub.app.feature.clubs.books.management.models.*
import com.bookclub.app.feature.clubs.books.management.state.ClubBookManagementCoordinator

fun ClubBookManagementCoordinator.requestArchiveConfirmation(): Boolean {
    if (phase != ClubBookManagementPhase.Idle || !canArchive) return false
    beginIntent(ClubBookManagementIntent.Archive); phase = ClubBookManagementPhase.ConfirmingArchive; return true
}
fun ClubBookManagementCoordinator.requestDeleteConfirmation(): Boolean {
    if (phase != ClubBookManagementPhase.Idle || !canDelete) return false
    beginIntent(ClubBookManagementIntent.Delete); phase = ClubBookManagementPhase.ConfirmingDelete; return true
}
fun ClubBookManagementCoordinator.requestArchiveAlternative(): Boolean {
    if (failure != ClubBookManagementFailure.InUse || phase != ClubBookManagementPhase.DeterministicFailure || !canArchive) return false
    beginIntent(ClubBookManagementIntent.Archive); phase = ClubBookManagementPhase.ConfirmingArchive; return true
}
fun ClubBookManagementCoordinator.requestMakeAvailable(): Boolean {
    if (phase != ClubBookManagementPhase.Idle || !canUnarchive) return false
    beginIntent(ClubBookManagementIntent.Unarchive); pendingMutationID = mutationIDProvider(); phase = ClubBookManagementPhase.Unarchiving; return true
}
suspend fun ClubBookManagementCoordinator.makeAvailable() { if (requestMakeAvailable()) executePending() }
suspend fun ClubBookManagementCoordinator.executePending() {
    if (pendingOperation == ClubBookManagementIntent.Unarchive && phase == ClubBookManagementPhase.Unarchiving && pendingMutationID != null) execute(ClubBookManagementIntent.Unarchive)
}
suspend fun ClubBookManagementCoordinator.confirm() {
    val operation = pendingOperation ?: return
    if (phase in setOf(ClubBookManagementPhase.ConfirmingArchive, ClubBookManagementPhase.ConfirmingDelete) ||
        (phase == ClubBookManagementPhase.RetryableFailure && retryTarget == ClubBookManagementRetryTarget.Mutation)) execute(operation)
}
suspend fun ClubBookManagementCoordinator.retry() {
    when (retryTarget) { ClubBookManagementRetryTarget.Mutation -> confirm(); ClubBookManagementRetryTarget.Refresh -> retryRefresh(); ClubBookManagementRetryTarget.None -> Unit }
}
fun ClubBookManagementCoordinator.cancel(): Boolean {
    if (!canDismiss) return false
    generation++; intent = null; pendingOperation = null; pendingMutationID = null; acceptedBook = null
    failure = null; resolutionFailure = null; retryTarget = ClubBookManagementRetryTarget.None; completionEvent = null; phase = ClubBookManagementPhase.Idle
    return true
}
internal fun ClubBookManagementCoordinator.beginIntent(newIntent: ClubBookManagementIntent) {
    generation++; intent = newIntent; pendingOperation = newIntent; pendingMutationID = null; acceptedBook = null
    failure = null; resolutionFailure = null; retryTarget = ClubBookManagementRetryTarget.None; completionEvent = null
}
internal fun ClubBookManagementCoordinator.beginGeneration(): Long = ++generation
