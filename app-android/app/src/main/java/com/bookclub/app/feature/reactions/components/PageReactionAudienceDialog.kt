package com.bookclub.app.feature.reactions.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.selected
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.clubs.Club
import com.bookclub.app.core.product.clubs.ClubBookAudienceOption
import com.bookclub.app.core.product.clubs.ClubSummary
import com.bookclub.app.core.product.reactions.PageReactionRow
import com.bookclub.app.core.product.reactions.PageReactionVisibility
import com.bookclub.app.feature.reactions.composer.PageReactionAudienceChoice
import com.bookclub.app.feature.reactions.models.pageReactionAudienceRows
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun PageReactionAudienceDialog(
    row: PageReactionRow,
    options: List<ClubBookAudienceOption>,
    allClubs: List<ClubSummary>,
    isLoading: Boolean,
    isSaving: Boolean,
    copy: ProductCopy,
    language: ProductLanguage,
    onDismiss: () -> Unit,
    onApply: (PageReactionVisibility, List<String>) -> Unit,
) {
    var visibility by remember(row.reactionId) { mutableStateOf(row.visibility) }
    var selectedIDs by remember(row.reactionId) { mutableStateOf(row.clubBookIds.toSet()) }
    val personalizedAvailable = options.isNotEmpty()
    val audienceRows = pageReactionAudienceRows(allClubs, options)
    val valid = visibility != PageReactionVisibility.Club || selectedIDs.isNotEmpty()
    AlertDialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        containerColor = BookclubThemeValues.colors.surfaceContainerLowest,
        titleContentColor = BookclubThemeValues.colors.onSurface,
        textContentColor = BookclubThemeValues.colors.onSurface,
        title = { Text(copy.text("reactionsAudienceStep", language)) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = BookclubSpace.s6 * 10)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(BookclubSpace.micro),
            ) {
                PageReactionAudienceChoice(
                    label = copy.text("reactionsAudienceOnlyYou", language),
                    body = copy.text("reactionsAudienceOnlyYouBody", language),
                    icon = Icons.Outlined.Lock,
                    selected = visibility == PageReactionVisibility.Private,
                    enabled = !isSaving,
                    onClick = { visibility = PageReactionVisibility.Private; selectedIDs = emptySet() },
                )
                PageReactionAudienceChoice(
                    label = copy.text("reactionsAudienceEveryone", language),
                    body = copy.text("reactionsAudienceEveryoneBody", language),
                    icon = Icons.Outlined.Public,
                    selected = visibility == PageReactionVisibility.AllClubs,
                    enabled = !isSaving,
                    onClick = { visibility = PageReactionVisibility.AllClubs; selectedIDs = emptySet() },
                )
                if (personalizedAvailable) {
                    PageReactionAudienceChoice(
                        label = copy.text("reactionsAudiencePersonalized", language),
                        body = copy.text("reactionsAudiencePersonalizedBody", language),
                        icon = Icons.Outlined.Groups,
                        selected = visibility == PageReactionVisibility.Club,
                        enabled = !isSaving,
                        onClick = { visibility = PageReactionVisibility.Club },
                    )
                    if (visibility == PageReactionVisibility.Club) {
                        audienceRows.forEach { audienceRow ->
                            val option = audienceRow.option
                            if (option != null) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = BookclubSpace.minimumTouchTarget)
                                        .clickable(enabled = !isSaving) {
                                            selectedIDs = if (option.clubBookId in selectedIDs) {
                                                selectedIDs - option.clubBookId
                                            } else {
                                                selectedIDs + option.clubBookId
                                            }
                                        },
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(option.clubName, modifier = Modifier.weight(1f), style = BookclubThemeValues.type.bodyMedium)
                                    Checkbox(
                                        checked = option.clubBookId in selectedIDs,
                                        onCheckedChange = if (isSaving) null else { checked ->
                                            selectedIDs = if (checked) selectedIDs + option.clubBookId
                                            else selectedIDs - option.clubBookId
                                        },
                                    )
                                }
                            } else {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = BookclubSpace.minimumTouchTarget)
                                        .padding(vertical = BookclubSpace.micro),
                                    verticalArrangement = Arrangement.spacedBy(BookclubSpace.micro),
                                ) {
                                    Text(
                                        if (audienceRow.isRestricted) copy.text("clubRestrictedFallback", language)
                                        else audienceRow.name,
                                        style = BookclubThemeValues.type.bodyMedium,
                                    )
                                    Text(
                                        copy.text("reactionsAudienceUnavailable", language),
                                        style = BookclubThemeValues.type.labelSmall,
                                        color = BookclubThemeValues.colors.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
                if (isLoading) {
                    Text(copy.text("bookNoteAudienceLoading", language), style = BookclubThemeValues.type.bodyMedium)
                } else if (!personalizedAvailable) {
                    Text(copy.text("reactionsAudienceNoEligibleClubs", language), style = BookclubThemeValues.type.bodyMedium)
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = !isLoading && !isSaving && valid,
                onClick = { onApply(visibility, if (visibility == PageReactionVisibility.Club) selectedIDs.sorted() else emptyList()) },
            ) { Text(copy.text("bookNoteAudienceDone", language)) }
        },
        dismissButton = {
            TextButton(enabled = !isSaving, onClick = onDismiss) { Text(copy.text("bookCancel", language)) }
        },
    )

}
