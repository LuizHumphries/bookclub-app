package com.bookclub.app.feature.clubs.vault

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.userbook.AnnotationKind
import com.bookclub.app.core.product.clubs.SharedClubBookEntry
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.ui.components.*
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

/** One member's review, in full, over the entries sheet. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ClubOpenedReviewSheet(
    opened: SharedClubBookEntry,
    annotationId: String,
    clubId: String,
    clubBookId: String,
    copy: ProductCopy,
    language: ProductLanguage,
    actions: BookclubActions,
    viewerMembershipId: String?,
    viewerRating: Double?,
    viewerTrackedPages: Int?,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        modifier = Modifier.testTag("club.review.sheet"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = BookclubSpace.containerMargin)
                .padding(bottom = BookclubSpace.containerMargin),
            verticalArrangement = Arrangement.spacedBy(BookclubSpace.gutter),
        ) {
            Text(
                copy.text("bookTabReviews", language),
                modifier = Modifier.semantics { heading() },
                style = BookclubThemeValues.type.headlineSmall,
                color = BookclubThemeValues.colors.onSurface,
            )
            ClubVaultEntry(
                entry = opened,
                clubId = clubId,
                clubBookId = clubBookId,
                copy = copy,
                language = language,
                actions = actions,
                isViewer = opened.membershipId == viewerMembershipId,
                viewerRating = viewerRating,
                viewerTrackedPages = viewerTrackedPages,
                tab = AnnotationKind.REVIEW,
                fullReviewId = annotationId,
            )
        }
    }
}
