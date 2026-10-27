package com.bookclub.app.feature.clubs.settings.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.ui.components.*
import com.bookclub.app.ui.theme.BookclubSpace

@Composable
internal fun ClubSettingsDeleteAction(copy: BookclubCopy, isEnabled: Boolean, onDelete: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
        BookclubButton(copy.text("clubDeleteAction"), onDelete, variant = BookclubButtonVariant.Danger, size = BookclubButtonSize.Medium, enabled = isEnabled)
    }
}
