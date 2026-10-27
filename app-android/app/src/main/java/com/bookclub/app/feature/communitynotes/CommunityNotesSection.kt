package com.bookclub.app.feature.communitynotes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import com.bookclub.app.core.copy.bookclubCopy
import com.bookclub.app.feature.clubs.services.contract.SafetyReportTarget
import com.bookclub.app.feature.clubs.vault.SafetyReportSheet
import com.bookclub.app.feature.communitynotes.components.*
import com.bookclub.app.feature.communitynotes.models.BookCommunityServices
import com.bookclub.app.feature.communitynotes.models.CommunityNote
import com.bookclub.app.feature.communitynotes.models.id
import com.bookclub.app.feature.communitynotes.state.CommunityNotesModel
import com.bookclub.app.feature.userbook.models.UserBookAnnotationKind
import com.bookclub.app.ui.*
import com.bookclub.app.ui.components.BookclubSectionTitle
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun CommunityNotesSection(bookID: String, services: BookCommunityServices) {
    val copy = LocalProductCopy.current.bookclubCopy(LocalAppSettings.current.language)
    val model = rememberBookclubRouteState("community-notes.$bookID") {
        CommunityNotesModel(bookID) { id, page, limit ->
            services.notes.communityNotes(id, page, limit, UserBookAnnotationKind.REVIEW)
        }
    }
    var reportTarget by remember(bookID) { mutableStateOf<SafetyReportTarget?>(null) }
    var openedReview by remember(bookID) { mutableStateOf<CommunityNote?>(null) }
    var isShowingAll by remember(bookID) { mutableStateOf(false) }
    val report: (CommunityNote) -> Unit = { reportTarget = SafetyReportTarget.CommunityNote(model.bookID, it.noteID) }
    LaunchedEffect(model) { model.reload() }
    Column(Modifier.fillMaxWidth().testTag("community-notes"), verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
        BookclubSectionTitle(copy.text("communityNotesTitle"))
        Text(copy.text("communityNotesIntro"), style = BookclubThemeValues.type.labelSmall, color = BookclubThemeValues.colors.onSurfaceVariant)
        CommunityNotesInlineContent(model, reviewPreviewCount, copy,
            onSeeMore = { model.resetSheet(); isShowingAll = true },
            onOpenReview = { openedReview = it }, onReport = report)
    }
    // Compose Dialog windows stack directly; SwiftUI attaches these presenters to its top sheet.
    if (isShowingAll) NativeCommunitySheet("community-notes.sheet", { isShowingAll = false }) {
        CommunityNotesAllSheet(model, copy, { isShowingAll = false }, { openedReview = it }, report)
    }
    openedReview?.let { note -> NativeCommunitySheet("community-notes.review-sheet", { openedReview = null }) {
        CommunityNotesReviewSheet(note, copy, { openedReview = null }, report)
    } }
    reportTarget?.let { target -> key(target.id) { NativeCommunitySheet("safety-report.sheet", { reportTarget = null }) {
        SafetyReportSheet(target, services.safety)
    } } }
}

internal const val reviewPreviewCount = 1

/** Native presentation adapter for SwiftUI's sheet and interactiveDismissDisabled. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NativeCommunitySheet(tag: String, dismiss: () -> Unit, content: @Composable () -> Unit) {
    val allowed = remember { mutableStateOf(true) }
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true, confirmValueChange = { allowed.value })
    ModalBottomSheet(onDismissRequest = { if (allowed.value) dismiss() }, sheetState = state,
        modifier = Modifier.semantics { testTagsAsResourceId = true }.testTag(tag)) {
        com.bookclub.app.ui.NativeSheetPresentationEffect()

        CompositionLocalProvider(LocalDismiss provides dismiss, LocalBookclubSheetDismissAllowed provides allowed, content = content)
    }
}
