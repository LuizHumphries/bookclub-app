package com.bookclub.app.feature.clubs.create.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

/** Title and subtitle at the top of the create-club form. */
@Composable
internal fun ClubCreateHeader(copy: BookclubCopy) {
    Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
        Text(copy.text("clubCreateTitle"), style = BookclubThemeValues.type.headlineLarge)
        Text(
            copy.text("clubCreateSubtitle"),
            style = BookclubThemeValues.type.bodyLarge,
            color = BookclubThemeValues.colors.onSurfaceVariant,
        )
    }
}
