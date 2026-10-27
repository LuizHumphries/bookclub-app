package com.bookclub.app.feature.clubs.vault.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.feature.clubs.models.*
import com.bookclub.app.feature.clubs.services.ClubService
import com.bookclub.app.feature.clubs.vault.models.*
import com.bookclub.app.ui.*
import com.bookclub.app.ui.components.*
import com.bookclub.app.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ClubVaultEntrySheets(clubID: String, clubBookID: String, service: ClubService, copy: BookclubCopy,
    entries: List<APIClubBookShared>, viewerMembershipID: String?, viewerRating: Double?, viewerTrackedPages: Long?, safetyReportAnnotation: APIClubBookAnnotation?,
    isShowingSafetyReport: MutableState<Boolean>, isShowingAllEntries: MutableState<Boolean>, openedReview: MutableState<OpenedClubReview?>,
    page: MutableState<Int>, onReport: (APIClubBookAnnotation) -> Unit, content: @Composable () -> Unit) {
    content()
    @Composable fun reportSheet() {
        val reportDismissAllowed = remember { mutableStateOf(true) }
        ModalBottomSheet(onDismissRequest = { if (reportDismissAllowed.value) isShowingSafetyReport.value = false }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true,
            confirmValueChange = { it != SheetValue.Hidden || reportDismissAllowed.value })) {
        com.bookclub.app.ui.NativeSheetPresentationEffect()

            CompositionLocalProvider(LocalBookclubSheetDismissAllowed provides reportDismissAllowed, LocalDismiss provides { isShowingSafetyReport.value = false }) { ClubVaultSafetyReportSheet(clubID, clubBookID, safetyReportAnnotation, service) }
        }
    }
    if (isShowingAllEntries.value) ModalBottomSheet(onDismissRequest = { isShowingAllEntries.value = false }, modifier = Modifier.semantics { testTagsAsResourceId = true }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        com.bookclub.app.ui.NativeSheetPresentationEffect()

        Box(Modifier.testTag("club.entries.sheet")) { ClubEntriesSheet(entries, copy, viewerMembershipID, viewerRating, viewerTrackedPages, page,
            { entry, annotation -> openedReview.value = OpenedClubReview(entry, annotation.id) }, onReport, { isShowingAllEntries.value = false }) }
        if (isShowingSafetyReport.value) reportSheet()
        openedReview.value?.let { opened -> ModalBottomSheet(onDismissRequest = { openedReview.value = null }, modifier = Modifier.semantics { testTagsAsResourceId = true }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        com.bookclub.app.ui.NativeSheetPresentationEffect()

            ClubOpenedReviewSheet(opened, copy, viewerMembershipID, viewerRating, viewerTrackedPages, onReport, { openedReview.value = null })
        } }
    } else if (isShowingSafetyReport.value) reportSheet()
}
