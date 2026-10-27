package com.bookclub.app.feature.clubs.vault.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.feature.clubs.models.*
import com.bookclub.app.feature.clubs.services.ClubService
import com.bookclub.app.feature.clubs.vault.models.*
import com.bookclub.app.ui.*
import com.bookclub.app.ui.components.*
import com.bookclub.app.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ClubEntriesSheet(entries: List<APIClubBookShared>, copy: BookclubCopy, viewerMembershipID: String?, viewerRating: Double?,
    viewerTrackedPages: Long?, page: MutableState<Int>, onOpenReview: (APIClubBookShared, APIClubBookAnnotation) -> Unit,
    onReport: (APIClubBookAnnotation) -> Unit, onDone: () -> Unit) {
    val pageCount = maxOf(1, (entries.size + ClubEntriesSheetPageSize - 1) / ClubEntriesSheetPageSize)
    val current = page.value.coerceIn(1, pageCount)
    val pageEntries = entries.drop((current - 1) * ClubEntriesSheetPageSize).take(ClubEntriesSheetPageSize)
    // A changed page remounts the native scroll owner at its top, matching ScrollViewReader.scrollTo.
    Scaffold(topBar = { CenterAlignedTopAppBar(title = { Text(copy.text("bookTabReviews"), style = BookclubThemeValues.type.labelBold) },
        actions = { TextButton(onClick = onDone) { Text(copy.text("bookReviewDone")) } }) }) { insets ->
        key(current) { Box(Modifier.padding(insets)) {
            BookclubPage(flow = BookclubPageFlow.Page, backdrop = PageBackdrop.None, topPadding = BookclubSpace.stackSm) {
                Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.gutter)) {
                    pageEntries.forEach { entry -> ClubVaultEntry(entry, copy, entry.membershipId == viewerMembershipID, viewerRating, viewerTrackedPages,
                        ClubReviewDisplay.Preview { annotation -> onOpenReview(entry, annotation) }, onReport) }
                    if (pageCount > 1) ClubEntriesPager(copy, current, pageCount, { page.value = current - 1 }, { page.value = current + 1 })
                }
            }
        } }
    }
}
internal const val ClubEntriesSheetPageSize = 5
