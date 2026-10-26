package com.bookclub.app.feature.clubs.books

import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.core.copy.localizedAPIErrorMessage
import com.bookclub.app.feature.clubs.books.models.*
import com.bookclub.app.core.network.ApiCallException
import com.bookclub.app.core.network.ApiFailure
import com.bookclub.app.core.product.PartialDate
import com.bookclub.app.feature.clubs.models.APIClubBook
import com.bookclub.app.feature.clubs.services.createClubBook
import com.bookclub.app.feature.clubs.books.management.models.createPastReadClubBook
import com.bookclub.app.feature.search.models.BookSearchItem
import java.util.UUID

internal suspend fun ClubBookPickerViewState.add(item: BookSearchItem, canAddClubBook: Boolean, canAddPastRead: Boolean,
    copy: BookclubCopy, onCapacityReached: suspend () -> Unit, onAdded: (APIClubBook) -> Unit, dismiss: () -> Unit) {
    if (addingID != null) return
    val past = addingPastRead
    val external = item.externalId
    if (!(if (past) canAddPastRead else canAddClubBook) || external == null || !item.isAddable) { errorMessage = copy.text("clubBookNotAddable"); return }
    if (past) { errorMessage = null; pastReadSetupItem.value = item; return }
    addingID = item.id; errorMessage = null
    val key = "available:${item.source.rawValue}:$external"
    addingMutationID = if (addingMutationKey == key) addingMutationID ?: UUID.randomUUID().toString() else UUID.randomUUID().toString()
    addingMutationKey = key
    try {
        val book = service.createClubBook(clubID, item.source.rawValue, external)
        knownBookIDs = knownBookIDs + book.book.id
        book.book.externalId?.takeIf { it.isNotEmpty() }?.let { knownExternalBookIDs = knownExternalBookIDs + it }
        onAdded(book); addingMutationKey = null; addingMutationID = null; dismiss()
    } catch (error: Throwable) {
        if ((error as? ApiCallException)?.failure !is ApiFailure.Transport) { addingMutationID = null; addingMutationKey = null }
        errorMessage = clubBookAddErrorMessage(error, copy)
        if (isClubBookCapacityError(error)) onCapacityReached()
    } finally { addingID = null }
}
internal suspend fun ClubBookPickerViewState.submitPastRead(item: BookSearchItem, memberCompletion: String,
    notReadMembershipIDs: List<String>, readOn: PartialDate?, canAddPastRead: Boolean, copy: BookclubCopy,
    onCapacityReached: suspend () -> Unit, onAdded: (APIClubBook) -> Unit): Boolean {
    val external = item.externalId
    if (addingID != null || !canAddPastRead || external == null || !item.isAddable) { errorMessage = copy.text("clubBookNotAddable"); return false }
    val key = listOf("past", item.source.rawValue, external, memberCompletion, notReadMembershipIDs.joinToString(","), readOn?.let { "${it.wireValue}/${it.precision.wireValue}" }.orEmpty()).joinToString(":")
    val id = if (addingMutationKey == key) addingMutationID ?: UUID.randomUUID().toString() else UUID.randomUUID().toString()
    addingMutationKey = key; addingMutationID = id; addingID = item.id; errorMessage = null
    try {
        val book = service.createPastReadClubBook(clubID, item.source.rawValue, external, memberCompletion, notReadMembershipIDs, readOn, mutationID = id)
        knownBookIDs = knownBookIDs + book.book.id
        book.book.externalId?.takeIf { it.isNotEmpty() }?.let { knownExternalBookIDs = knownExternalBookIDs + it }
        onAdded(book); addingMutationKey = null; addingMutationID = null; return true
    } catch (error: Throwable) {
        if ((error as? ApiCallException)?.failure !is ApiFailure.Transport) { addingMutationID = null; addingMutationKey = null }
        errorMessage = clubBookAddErrorMessage(error, copy)
        if (isClubBookCapacityError(error)) onCapacityReached()
        return false
    } finally { addingID = null }
}
