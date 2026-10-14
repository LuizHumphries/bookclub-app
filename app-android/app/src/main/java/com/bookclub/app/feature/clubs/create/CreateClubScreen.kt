package com.bookclub.app.feature.clubs.create

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.input.ImeAction
import com.bookclub.app.app.BookclubUiState
import com.bookclub.app.app.ProductSheet
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.feature.clubs.models.CREATE_IMAGE_KEY
import com.bookclub.app.feature.sharedreading.*
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.ui.components.BookclubBackHeader
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubField
import com.bookclub.app.ui.components.BookclubIconButton
import com.bookclub.app.ui.components.BookclubNotice
import com.bookclub.app.ui.components.BookclubPage
import com.bookclub.app.ui.theme.BookclubPageFlow
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues
import com.bookclub.app.ui.theme.PageBackdrop
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun CreateClubScreen(state: BookclubUiState, copy: ProductCopy, actions: BookclubActions) {
    val clubs = state.product.clubs
    val language = state.language
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch {
            val bytes = withContext(Dispatchers.IO) {
                context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            }
            bytes?.let(actions.selectCreateClubImage)
        }
    }
    BookclubPage(
        flow = BookclubPageFlow.Form,
        backdrop = PageBackdrop.None,
    ) {
        BookclubBackHeader(copy.text("backAction", language), actions.closeDetail)
        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
            Text(copy.text("clubCreateTitle", language), style = BookclubThemeValues.type.headlineLarge)
            Text(
                copy.text("clubCreateSubtitle", language),
                style = BookclubThemeValues.type.bodyLarge,
                color = BookclubThemeValues.colors.onSurfaceVariant,
            )
        }
        ClubImagePicker(
            name = clubs.createName.ifBlank { copy.text("clubNamePlaceholder", language) },
            imageReference = clubs.createImageReference,
            error = clubs.imageErrors[CREATE_IMAGE_KEY],
            copy = copy,
            language = language,
            onPick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
            onRemove = actions.removeCreateClubImage,
        )
        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackMd)) {
            BookclubField(
                label = copy.text("clubNameLabel", language),
                placeholder = copy.text("clubNamePlaceholder", language),
                value = clubs.createName,
                onValueChange = actions.updateCreateClubName,
                errorMessage = clubs.createError?.takeIf { clubs.createName.isBlank() },
                modifier = Modifier.testTag("club.create.name"),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            )
            BookclubField(
                label = copy.text("clubDescriptionLabel", language),
                placeholder = copy.text("clubDescriptionPlaceholder", language),
                value = clubs.createDescription,
                onValueChange = actions.updateCreateClubDescription,
                minLines = 4,
                maxLines = 6,
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.sectionContent)) {
            Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.tightGap)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        copy.text("clubRulesTitle", language),
                        modifier = Modifier.weight(1f),
                        style = BookclubThemeValues.type.headlineSmall,
                        color = BookclubThemeValues.colors.onSurface,
                    )
                    BookclubIconButton(
                        icon = Icons.Outlined.Info,
                        contentDescription = copy.text("clubRulesInfoTitle", language),
                        onClick = { actions.showSheet(ProductSheet.ClubRulesInfo) },
                        tint = BookclubThemeValues.colors.primary,
                    )
                }
                Text(
                    copy.text("clubRulesSubtitle", language),
                    style = BookclubThemeValues.type.bodyMedium,
                    color = BookclubThemeValues.colors.onSurfaceVariant,
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.relatedSiblings)) {
                ClubRulePicker(
                    copy.text("sharedReadingModeLabel", language),
                    listOf(
                        "free_choice" to copy.text("sharedReadingModeFree", language),
                        "shared_reading" to copy.text("sharedReadingModeShared", language),
                    ),
                    clubs.createReadingMode,
                ) { actions.setCreateClubReadingRules(it, clubs.createSharedReadingDurationDays, clubs.createLateJoinPolicy) }
                ClubRuleVisibility(visible = clubs.createReadingMode == "shared_reading") {
                    Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.relatedSiblings)) {
                        SharedReadingDurationControl(
                            value = clubs.createSharedReadingDurationDays,
                            copy = copy,
                            language = language,
                            onValueChange = {
                                actions.setCreateClubReadingRules(
                                    clubs.createReadingMode,
                                    it,
                                    clubs.createLateJoinPolicy,
                                )
                            },
                        )
                        ClubRulePicker(
                            copy.text("sharedReadingLateJoinLabel", language),
                            listOf(
                                "wait_for_next" to copy.text("sharedReadingLateJoinNext", language),
                                "join_current" to copy.text("sharedReadingLateJoinCurrent", language),
                            ),
                            clubs.createLateJoinPolicy,
                        ) { actions.setCreateClubReadingRules(clubs.createReadingMode, clubs.createSharedReadingDurationDays, it) }
                    }
                }
                ClubRulePicker(
                    copy.text("clubRuleImportLabel", language),
                    listOf(
                        "yes" to copy.text("clubRuleImportAllowed", language),
                        "no" to copy.text("clubRuleImportNotAllowed", language),
                    ),
                    if (clubs.createAllowsReadingImport) "yes" else "no",
                ) { actions.setCreateClubAllowsReadingImport(it == "yes") }
            }
        }
        clubs.createError?.let { BookclubNotice(it, true) }
        BookclubButton(
            copy.text("clubCreateSubmit", language),
            actions.createClub,
            modifier = Modifier.testTag("club.create.submit"),
            isLoading = clubs.isCreating,
        )
    }
}
