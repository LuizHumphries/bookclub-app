package com.bookclub.app.feature.clubs.books.management.state

import androidx.compose.runtime.*
import com.bookclub.app.feature.clubs.books.management.models.*
import com.bookclub.app.feature.clubs.detail.models.ClubSnapshot
import com.bookclub.app.feature.clubs.models.APIClubBook
import java.util.UUID

class ClubBookManagementCoordinator(
    snapshot: ClubSnapshot,
    val clubBookID: String,
    archive: suspend (String, String, String) -> APIClubBook,
    unarchive: suspend (String, String, String) -> APIClubBook,
    delete: suspend (String, String, String) -> Unit,
    refresh: suspend () -> ClubSnapshot,
    val installSnapshot: (ClubSnapshot) -> Unit = {},
    val installReturnedBook: (APIClubBook) -> Unit = {},
    val removeBook: () -> Unit = {},
    val reloadLibrary: suspend () -> Boolean = { true },
    val announce: (ClubBookManagementEvent) -> Unit = {},
    idProvider: () -> String = { UUID.randomUUID().toString() },
) {
    internal val archiveOperation = archive
    internal val unarchiveOperation = unarchive
    internal val deleteOperation = delete
    internal val refreshOperation = refresh
    internal val mutationIDProvider = idProvider
    internal var generation = 0L
    internal var acceptedBook: APIClubBook? = null
    internal var pendingOperation: ClubBookManagementIntent? = null
    var snapshot by mutableStateOf(snapshot); internal set
    var intent by mutableStateOf<ClubBookManagementIntent?>(null); internal set
    var phase by mutableStateOf(ClubBookManagementPhase.Idle); internal set
    var failure by mutableStateOf<ClubBookManagementFailure?>(null); internal set
    var resolutionFailure by mutableStateOf<ClubBookManagementFailure?>(null); internal set
    var retryTarget by mutableStateOf(ClubBookManagementRetryTarget.None); internal set
    var pendingMutationID: String? = null; internal set
    var lastMutationID: String? = null; internal set
    var completionEvent by mutableStateOf<ClubBookManagementEvent?>(null); internal set
    val currentBook get() = snapshot.books.firstOrNull { it.id == clubBookID }
    val canArchive get() = currentBook?.let { ClubBookManagementCapability.canArchive(it, snapshot) } == true
    val canUnarchive get() = currentBook?.let { ClubBookManagementCapability.canUnarchive(it, snapshot) } == true
    val canDelete get() = currentBook?.let { ClubBookManagementCapability.canDelete(it, snapshot) } == true
    val canOfferArchiveAlternative get() = canArchive && failure == ClubBookManagementFailure.InUse
    val isWorking get() = phase in setOf(ClubBookManagementPhase.Archiving, ClubBookManagementPhase.Unarchiving, ClubBookManagementPhase.Deleting, ClubBookManagementPhase.Refreshing)
    val requiresExplicitResolution get() = isWorking || retryTarget == ClubBookManagementRetryTarget.Mutation ||
        (intent in setOf(ClubBookManagementIntent.Delete, ClubBookManagementIntent.Unarchive) && retryTarget == ClubBookManagementRetryTarget.Refresh)
    val canDismiss get() = !requiresExplicitResolution
}
