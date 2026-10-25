package com.bookclub.app.feature.clubs.create

import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.app.BookclubUiState
import com.bookclub.app.app.ProductSheet
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.feature.sharedreading.*
import com.bookclub.app.ui.components.BookclubBackHeader
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubNotice
import com.bookclub.app.ui.components.BookclubPage
import com.bookclub.app.ui.theme.BookclubPageFlow
import com.bookclub.app.ui.theme.PageBackdrop

@Composable
fun CreateClubScreen(state: BookclubUiState, copy: ProductCopy, actions: BookclubActions) {
    val clubs = state.product.clubs
    val language = state.language
    BookclubPage(
        flow = BookclubPageFlow.Form,
        backdrop = PageBackdrop.None,
    ) {
        BookclubBackHeader(copy.text("backAction", language), actions.closeDetail)
        ClubCreateHeader(copy, language)
        ClubCreateFields(
            copy = copy,
            language = language,
            name = clubs.createName,
            description = clubs.createDescription,
            nameError = clubs.createError?.takeIf { clubs.createName.isBlank() },
            onNameChange = actions.updateCreateClubName,
            onDescriptionChange = actions.updateCreateClubDescription,
        )
        ClubAvatarPicker(
            clubName = clubs.createName,
            clubId = "",
            preset = clubs.createAvatarPreset,
            copy = copy,
            language = language,
            onSelect = actions.setCreateClubAvatarPreset,
            isDisabled = clubs.isCreating,
        )
        ClubCreateRulesSection(
            copy = copy,
            language = language,
            readingMode = clubs.createReadingMode,
            sharedReadingDurationDays = clubs.createSharedReadingDurationDays,
            lateJoinPolicy = clubs.createLateJoinPolicy,
            allowsReadingImport = clubs.createAllowsReadingImport,
            onReadingModeChange = {
                actions.setCreateClubReadingRules(it, clubs.createSharedReadingDurationDays, clubs.createLateJoinPolicy)
            },
            onDurationChange = {
                actions.setCreateClubReadingRules(clubs.createReadingMode, it, clubs.createLateJoinPolicy)
            },
            onLateJoinPolicyChange = {
                actions.setCreateClubReadingRules(clubs.createReadingMode, clubs.createSharedReadingDurationDays, it)
            },
            onAllowsReadingImportChange = actions.setCreateClubAllowsReadingImport,
            onShowInfo = { actions.showSheet(ProductSheet.ClubRulesInfo) },
        )
        clubs.createError?.let { BookclubNotice(it, true) }
        BookclubButton(
            copy.text("clubCreateSubmit", language),
            actions.createClub,
            modifier = Modifier.testTag("club.create.submit"),
            isLoading = clubs.isCreating,
        )
    }
}
