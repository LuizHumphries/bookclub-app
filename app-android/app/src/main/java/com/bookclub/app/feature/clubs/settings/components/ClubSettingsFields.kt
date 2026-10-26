package com.bookclub.app.feature.clubs.settings.components

import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardCapitalization
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.feature.clubs.create.components.ClubAvatarPicker
import com.bookclub.app.ui.components.BookclubField

enum class ClubSettingsField { Description }

@Composable
internal fun ClubSettingsFields(copy: BookclubCopy, isRestricted: Boolean, clubID: String,
    avatarPreset: MutableState<String?>, name: MutableState<String>, description: MutableState<String>,
    nameWasEdited: Boolean, descriptionWasEdited: Boolean, nameError: String?, focus: MutableState<ClubSettingsField?>) {
    val descriptionFocus = remember { FocusRequester() }
    LaunchedEffect(focus.value) { if (focus.value == ClubSettingsField.Description) descriptionFocus.requestFocus() }
    if (!isRestricted) ClubAvatarPicker(copy, name.value, clubID, avatarPreset)
    BookclubField(copy.text("clubSettingsNameLabel"), name.value, { name.value = it },
        modifier = Modifier.testTag("club.settings.name"), errorMessage = nameError,
        placeholder = copy.text(if (isRestricted && !nameWasEdited) "clubRestrictedFallback" else "clubNamePlaceholder"),
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences))
    BookclubField(copy.text("clubSettingsDescriptionLabel"), description.value, { description.value = it },
        modifier = Modifier.focusRequester(descriptionFocus).onFocusChanged { if (it.isFocused) focus.value = ClubSettingsField.Description },
        placeholder = copy.text(if (isRestricted && !descriptionWasEdited) "clubRestrictedNotice" else "clubSettingsDescriptionPlaceholder"),
        minLines = 4, maxLines = 6, keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences))
}
