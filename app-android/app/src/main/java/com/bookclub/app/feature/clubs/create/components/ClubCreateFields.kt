package com.bookclub.app.feature.clubs.create.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.ui.components.BookclubField
import com.bookclub.app.ui.theme.BookclubSpace

enum class ClubCreateField { Name, Description }

/** MutableState and FocusRequester are the native Binding/FocusState adapters. */
@Composable
internal fun ClubCreateFields(copy: BookclubCopy, name: MutableState<String>, description: MutableState<String>,
    nameError: String?, focus: MutableState<ClubCreateField?>) {
    val nameFocus = remember { FocusRequester() }
    val descriptionFocus = remember { FocusRequester() }
    LaunchedEffect(focus.value) {
        when (focus.value) { ClubCreateField.Name -> nameFocus.requestFocus(); ClubCreateField.Description -> descriptionFocus.requestFocus(); null -> Unit }
    }
    Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackMd)) {
        BookclubField(copy.text("clubNameLabel"), name.value, { name.value = it },
            modifier = Modifier.testTag("club.create.name").focusRequester(nameFocus)
                .onFocusChanged { if (it.isFocused) focus.value = ClubCreateField.Name },
            placeholder = copy.text("clubNamePlaceholder"), errorMessage = nameError,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Next),
            keyboardActions = KeyboardActions(onNext = { focus.value = ClubCreateField.Description }))
        BookclubField(copy.text("clubDescriptionLabel"), description.value, { description.value = it },
            modifier = Modifier.focusRequester(descriptionFocus).onFocusChanged { if (it.isFocused) focus.value = ClubCreateField.Description },
            placeholder = copy.text("clubDescriptionPlaceholder"), minLines = 4, maxLines = 6,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Default))
    }
}
