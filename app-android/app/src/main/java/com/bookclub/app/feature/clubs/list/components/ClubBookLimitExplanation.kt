package com.bookclub.app.feature.clubs.list.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.material3.Text
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.core.copy.clubBookLimitBody
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun ClubBookLimitExplanation(
    copy: BookclubCopy,
    maxAvailableClubBooks: Int? = null,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(BookclubSpace.relatedSiblings),
    ) {
        Text(
            copy.text("clubBookLimitTitle"),
            modifier = Modifier.semantics { heading() },
            style = BookclubThemeValues.type.headlineMedium,
            color = BookclubThemeValues.colors.onSurface,
        )
        Text(
            maxAvailableClubBooks?.let(copy::clubBookLimitBody) ?: copy.text("clubBookLimitBody"),
            style = BookclubThemeValues.type.bodyMedium,
            color = BookclubThemeValues.colors.onSurfaceVariant,
        )
        Text(
            copy.text("clubBookLimitTiming"),
            style = BookclubThemeValues.type.bodyMedium,
            color = BookclubThemeValues.colors.onSurfaceVariant,
        )
    }
}
