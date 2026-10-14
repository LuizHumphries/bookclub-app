package com.bookclub.app.feature.clubs.create

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.ui.components.BookclubField
import com.bookclub.app.ui.theme.BookclubSpace

/** Name and description inputs. */
@Composable
fun ClubCreateFields(
    copy: ProductCopy,
    language: ProductLanguage,
    name: String,
    description: String,
    nameError: String?,
    onNameChange: (String) -> Unit,
    onDescriptionChange: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackMd)) {
        BookclubField(
            label = copy.text("clubNameLabel", language),
            placeholder = copy.text("clubNamePlaceholder", language),
            value = name,
            onValueChange = onNameChange,
            errorMessage = nameError,
            modifier = Modifier.testTag("club.create.name"),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
        )
        BookclubField(
            label = copy.text("clubDescriptionLabel", language),
            placeholder = copy.text("clubDescriptionPlaceholder", language),
            value = description,
            onValueChange = onDescriptionChange,
            minLines = 4,
            maxLines = 6,
        )
    }
}
