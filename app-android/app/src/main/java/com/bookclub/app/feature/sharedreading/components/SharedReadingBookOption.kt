package com.bookclub.app.feature.sharedreading.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import com.bookclub.app.feature.clubs.models.APIClubBook
import com.bookclub.app.feature.sharedreading.models.SelectionGlyph
import com.bookclub.app.ui.components.BookclubCover
import com.bookclub.app.ui.components.bookclubSelectable
import com.bookclub.app.ui.theme.BookclubCoverMetric
import com.bookclub.app.ui.theme.BookclubRadius
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun SharedReadingBookOption(book: APIClubBook, isSelected: Boolean? = null) {
    val colors = BookclubThemeValues.colors
    SelectionSurface(
        modifier = Modifier.fillMaxWidth(),
        rim = if (isSelected == true) colors.primaryFixed else colors.surfaceContainerLow,
    ) {
        Row(
            Modifier.fillMaxWidth().padding(BookclubSpace.gutter),
            horizontalArrangement = Arrangement.spacedBy(BookclubSpace.gutter), verticalAlignment = Alignment.CenterVertically,
        ) {
            BookclubCover(book.book.title, book.book.coverURL, width = BookclubCoverMetric.smallWidth)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(BookclubSpace.micro)) {
                Text(book.book.title, style = BookclubThemeValues.type.headlineSmall)
                Text(book.book.authors.joinToString(", "), style = BookclubThemeValues.type.labelSmall, color = colors.onSurfaceVariant)
            }
            if (isSelected != null) SelectionIcon(if (isSelected) SelectionGlyph.Check else SelectionGlyph.Radio, if (isSelected) colors.primary else colors.outlineVariant)
        }
    }
}
