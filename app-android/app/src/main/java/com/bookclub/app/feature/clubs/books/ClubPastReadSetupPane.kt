package com.bookclub.app.feature.clubs.books

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.bookclub.app.app.BookclubUiState
import com.bookclub.app.app.item
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.product.clubs.ClubSnapshot
import com.bookclub.app.core.product.PartialDate
import com.bookclub.app.core.product.clubs.PastReadImportDraft
import com.bookclub.app.feature.search.models.BookSearchItem
import com.bookclub.app.feature.clubs.models.displayName
import com.bookclub.app.feature.clubs.sheets.ClubDialogAction
import com.bookclub.app.feature.clubs.sheets.ClubSheetColumn
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubChip
import com.bookclub.app.ui.components.BookclubNotice
import com.bookclub.app.ui.components.BookclubPartialDatePicker
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun ClubPastReadSetupPane(
    clubId: String,
    item: BookSearchItem,
    snapshot: ClubSnapshot?,
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
    onCancel: () -> Unit,
) {
    val language = state.language
    val clubs = state.product.clubs
    var memberCompletionSelection by remember(clubId, item.id) { mutableStateOf("all_read") }
    var notReadMembershipIds by remember(clubId, item.id) { mutableStateOf<Set<String>>(emptySet()) }
    // Starts on today; null is the explicit "club reading date unknown" choice. A known date is
    // calendar components, never an instant.
    var readOn by remember(clubId, item.id) { mutableStateOf<PartialDate?>(PartialDate.today()) }
    val isSubmitting = clubs.bookPickerAddingId != null
    // Back returns to the results (like Cancel) instead of dismissing the whole picker sheet.
    BackHandler(enabled = !isSubmitting, onBack = onCancel)
    // A successful import returns to the picker (kept open for consecutive additions), like
    // dismissing the iOS setup sheet; a failure stays here with the error.
    var wasSubmitting by remember(clubId, item.id) { mutableStateOf(false) }
    LaunchedEffect(isSubmitting, clubs.bookPickerError) {
        if (wasSubmitting && !isSubmitting && clubs.bookPickerError == null) onCancel()
        wasSubmitting = isSubmitting
    }
    ClubSheetColumn {
        Text(copy.text("clubAddPastReadTitle", language), style = BookclubThemeValues.type.headlineMedium)
        Text(item.title, style = BookclubThemeValues.type.headlineLarge)
        Text(
            item.authorLine,
            style = BookclubThemeValues.type.bodyMedium,
            color = BookclubThemeValues.colors.onSurfaceVariant,
        )
        clubs.bookPickerError?.let { BookclubNotice(it, true) }
        if (snapshot != null) {
                Text(
                    copy.text("clubPastReadMemberCompletionLabel", language),
                    style = BookclubThemeValues.type.bodyMedium,
                    color = BookclubThemeValues.colors.onSurfaceVariant,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
                    BookclubChip(
                        label = copy.text("clubPastReadAllRead", language),
                        selected = memberCompletionSelection == "all_read",
                        onClick = {
                            memberCompletionSelection = "all_read"
                            notReadMembershipIds = emptySet()
                        },
                    )
                    BookclubChip(
                        label = copy.text("clubPastReadSomeNotRead", language),
                        selected = memberCompletionSelection == "some_not_read",
                        onClick = { memberCompletionSelection = "some_not_read" },
                    )
                }
                if (memberCompletionSelection == "some_not_read") {
                    Text(
                        copy.text("clubPastReadMemberSelectionLabel", language),
                        style = BookclubThemeValues.type.labelBold,
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(BookclubSpace.s1),
                    ) {
                        snapshot.memberships
                            .filter { it.state == "active" }
                            .forEach { membership ->
                                val memberId = membership.id
                                BookclubChip(
                                    label = membership.user?.displayName(copy, language)
                                        ?: copy.text("clubMemberFallback", language),
                                    selected = memberId in notReadMembershipIds,
                                    onClick = {
                                        val wasSelected = memberId in notReadMembershipIds
                                        notReadMembershipIds = if (wasSelected) {
                                            notReadMembershipIds - memberId
                                        } else {
                                            notReadMembershipIds + memberId
                                        }
                                    },
                                )
                            }
                    }
                    if (notReadMembershipIds.isEmpty()) {
                        BookclubNotice(copy.text("clubRuleImportNotAllowedInfoExplanation", language), true)
                    }
                }
                BookclubPartialDatePicker(
                    title = copy.text("clubPastReadDateLabel", language),
                    unknownLabel = copy.text("clubPastReadDateUnknown", language),
                    copy = copy,
                    language = language,
                    identifier = "club.past-read.date",
                    unknownIdentifier = "club.past-read.date-unknown",
                    value = readOn,
                    onValueChange = { readOn = it },
                    enabled = clubs.bookPickerAddingId == null,
                )
            }
            BookclubButton(
                copy.text("clubPastReadSave", language),
                onClick = {
                    actions.addPastReadClubBookWithDraft(
                        clubId,
                        item.id,
                        PastReadImportDraft(
                            memberCompletionSelection = memberCompletionSelection,
                            notReadMembershipIds = notReadMembershipIds.toList(),
                            readOn = readOn,
                        ),
                    )
                },
                modifier = Modifier.fillMaxWidth().testTag("club.past-read.save"),
                isLoading = isSubmitting,
                enabled = !isSubmitting &&
                    !(memberCompletionSelection == "some_not_read" && notReadMembershipIds.isEmpty()),
            )
        ClubDialogAction(copy.text("cancelAction", language), onCancel, enabled = !isSubmitting)
    }
}
