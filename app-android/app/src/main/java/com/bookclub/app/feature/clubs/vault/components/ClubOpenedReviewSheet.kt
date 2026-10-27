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
internal fun ClubOpenedReviewSheet(opened: OpenedClubReview, copy: BookclubCopy, viewerMembershipID: String?, viewerRating: Double?,
    viewerTrackedPages: Long?, onReport: (APIClubBookAnnotation) -> Unit, onDone: () -> Unit) {
    Scaffold(modifier = Modifier.testTag("club.review.sheet"), topBar = { CenterAlignedTopAppBar(title = { Text(copy.text("bookTabReviews"), style = BookclubThemeValues.type.labelBold) },
        actions = { TextButton(onClick = onDone) { Text(copy.text("bookReviewDone")) } }) }) { insets ->
        Box(Modifier.padding(insets)) {
            BookclubPage(flow = BookclubPageFlow.Page, backdrop = PageBackdrop.None, topPadding = BookclubSpace.stackSm) {
                ClubVaultEntry(opened.entry, copy, opened.entry.membershipId == viewerMembershipID, viewerRating, viewerTrackedPages, ClubReviewDisplay.Full(opened.annotationID), onReport)
            }
        }
    }
}
