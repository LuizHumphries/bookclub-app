package com.bookclub.app.feature.clubs.settings

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.feature.clubs.create.ClubImagePicker
import com.bookclub.app.ui.components.BookclubField

/**
 * Artwork, name and description. A restricted club shows placeholders until the member types, so
 * masked values are never presented as the club's own.
 */
@Composable
fun ClubSettingsFields(
    copy: ProductCopy,
    language: ProductLanguage,
    isRestricted: Boolean,
    clubName: String,
    imageReference: String?,
    imageError: String?,
    name: String,
    description: String,
    nameWasEdited: Boolean,
    descriptionWasEdited: Boolean,
    onPickImage: () -> Unit,
    onRemoveImage: () -> Unit,
    onNameChange: (String) -> Unit,
    onDescriptionChange: (String) -> Unit,
) {
    ClubImagePicker(
        name.ifBlank { clubName },
        imageReference,
        imageError,
        copy,
        language,
        onPick = onPickImage,
        onRemove = onRemoveImage,
    )
    BookclubField(
        label = copy.text("clubSettingsNameLabel", language),
        placeholder = if (isRestricted && !nameWasEdited) {
            copy.text("clubRestrictedFallback", language)
        } else copy.text("clubNamePlaceholder", language),
        value = name,
        modifier = Modifier.testTag("club.settings.name"),
        onValueChange = onNameChange,
    )
    BookclubField(
        label = copy.text("clubSettingsDescriptionLabel", language),
        placeholder = if (isRestricted && !descriptionWasEdited) {
            copy.text("clubRestrictedNotice", language)
        } else copy.text("clubSettingsDescriptionPlaceholder", language),
        value = description,
        onValueChange = onDescriptionChange,
        minLines = 4,
        maxLines = 6,
    )
}
