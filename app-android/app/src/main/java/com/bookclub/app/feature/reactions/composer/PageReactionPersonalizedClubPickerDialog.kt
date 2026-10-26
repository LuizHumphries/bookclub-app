package com.bookclub.app.feature.reactions.composer

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.feature.clubs.models.ClubBookAudienceOption
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonSize
import com.bookclub.app.ui.components.BookclubButtonVariant
import com.bookclub.app.ui.components.BookclubNotice
import com.bookclub.app.ui.components.BookclubTextButton
import com.bookclub.app.ui.components.bookclubSelectable
import com.bookclub.app.ui.theme.BookclubIconSize
import com.bookclub.app.ui.theme.BookclubRadius
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun PageReactionPersonalizedClubPickerDialog(
    options: List<ClubBookAudienceOption>,
    initialSelection: Set<String>,
    isLoading: Boolean,
    loaded: Boolean,
    errorMessage: String?,
    onRetry: () -> Unit,
    copy: ProductCopy,
    language: ProductLanguage,
    onDismiss: () -> Unit,
    onDone: (Set<String>) -> Unit,
) {
    var selection by remember(initialSelection) {
        mutableStateOf(initialSelection.intersect(options.map { it.clubBookID }.toSet()))
    }
    val validSelection = selection.intersect(options.map { it.clubBookID }.toSet())
    val canApply = loaded && !isLoading && errorMessage == null && validSelection.isNotEmpty()

    LaunchedEffect(options) {
        selection = selection.intersect(options.map { it.clubBookID }.toSet())
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = true,
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        Box(
            modifier = Modifier.fillMaxSize().safeDrawingPadding(),
            contentAlignment = Alignment.BottomCenter,
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = BookclubSpace.s6 * 8, max = BookclubSpace.s6 * 14)
                    .imePadding(),
                shape = RoundedCornerShape(topStart = BookclubRadius.card, topEnd = BookclubRadius.card),
                color = BookclubThemeValues.colors.surface,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = BookclubSpace.pageHorizontalInset, vertical = BookclubSpace.stackMd),
                    verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(BookclubSpace.micro)) {
                            Text(
                                copy.text("reactionsAudiencePersonalized", language),
                                style = BookclubThemeValues.type.headlineMedium,
                            )
                            Text(
                                copy.text("reactionsAudiencePersonalizedBody", language),
                                style = BookclubThemeValues.type.bodyMedium,
                                color = BookclubThemeValues.colors.onSurfaceVariant,
                            )
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Outlined.Close, contentDescription = copy.text("bookCancel", language))
                        }
                    }
                    when {
                        isLoading -> Text(
                            copy.text("bookNoteAudienceLoading", language),
                            style = BookclubThemeValues.type.bodyMedium,
                        )
                        errorMessage != null -> {
                            BookclubNotice(text = errorMessage, isError = true)
                            BookclubTextButton(
                                label = copy.text("reactionsAudienceRetry", language),
                                onClick = onRetry,
                            )
                        }
                        loaded && options.isEmpty() -> BookclubNotice(
                            text = copy.text("reactionsAudienceNoEligibleClubs", language),
                        )
                        else -> options.sortedBy { it.clubName.lowercase() }.forEach { option ->
                            val isSelected = option.clubBookID in validSelection
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = BookclubSpace.minimumTouchTarget)
                                    .bookclubSelectable(
                                        selected = isSelected,
                                        enabled = true,
                                        role = Role.Checkbox,
                                        onClick = {
                                            selection = if (isSelected) validSelection - option.clubBookID
                                            else validSelection + option.clubBookID
                                        },
                                    ),
                                shape = RoundedCornerShape(BookclubRadius.small),
                                color = if (isSelected) BookclubThemeValues.accents.amber.fill else BookclubThemeValues.colors.surfaceContainerLowest,
                                border = BorderStroke(
                                    BookclubRadius.hairline,
                                    if (isSelected) BookclubThemeValues.accents.amber.ink else BookclubThemeValues.colors.outlineVariant,
                                ),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(BookclubSpace.s2),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
                                ) {
                                    Icon(
                                        Icons.Outlined.Groups,
                                        contentDescription = null,
                                        tint = if (isSelected) BookclubThemeValues.accents.amber.ink else BookclubThemeValues.colors.onSurfaceVariant,
                                        modifier = Modifier.size(BookclubIconSize.medium),
                                    )
                                    Text(
                                        option.clubName,
                                        modifier = Modifier.weight(1f),
                                        style = BookclubThemeValues.type.bodyMedium,
                                    )
                                    Icon(
                                        if (isSelected) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                                        contentDescription = null,
                                        tint = if (isSelected) BookclubThemeValues.accents.amber.ink else BookclubThemeValues.colors.outline,
                                        modifier = Modifier.size(BookclubIconSize.medium),
                                    )
                                }
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
                    ) {
                        BookclubButton(
                            label = copy.text("bookCancel", language),
                            onClick = onDismiss,
                            modifier = Modifier.weight(1f),
                            variant = BookclubButtonVariant.Ghost,
                            size = BookclubButtonSize.Medium,
                        )
                        BookclubButton(
                            label = copy.text("bookNoteAudienceDone", language),
                            onClick = { if (canApply) onDone(validSelection) },
                            modifier = Modifier.weight(1f),
                            variant = BookclubButtonVariant.Solid,
                            size = BookclubButtonSize.Medium,
                            enabled = canApply,
                        )
                    }
                }
            }
        }
    }
}
