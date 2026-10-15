package com.bookclub.app.feature.clubs.create

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.app.BookclubUiState
import com.bookclub.app.app.ProductSheet
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.feature.clubs.models.CREATE_IMAGE_KEY
import com.bookclub.app.feature.sharedreading.*
import com.bookclub.app.ui.components.BookclubBackHeader
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubNotice
import com.bookclub.app.ui.components.BookclubPage
import com.bookclub.app.ui.theme.BookclubPageFlow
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
        ClubCreateHeader(copy, language)
        ClubImagePicker(
            name = clubs.createName.ifBlank { copy.text("clubNamePlaceholder", language) },
            imageReference = clubs.createImageReference,
            error = clubs.imageErrors[CREATE_IMAGE_KEY],
            copy = copy,
            language = language,
            onPick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
            onRemove = actions.removeCreateClubImage,
        )
        ClubCreateFields(
            copy = copy,
            language = language,
            name = clubs.createName,
            description = clubs.createDescription,
            nameError = clubs.createError?.takeIf { clubs.createName.isBlank() },
            onNameChange = actions.updateCreateClubName,
            onDescriptionChange = actions.updateCreateClubDescription,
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
