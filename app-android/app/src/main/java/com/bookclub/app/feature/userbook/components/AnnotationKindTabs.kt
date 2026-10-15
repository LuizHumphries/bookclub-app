package com.bookclub.app.feature.userbook.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.bookclub.app.core.product.userbook.AnnotationKind
import com.bookclub.app.ui.components.BookclubChip
import com.bookclub.app.ui.theme.BookclubSpace
/** Full-width Note | Review selector shared by the section and the composer. */
@Composable
internal fun AnnotationKindTabs(
    selected: String,
    onSelect: (String) -> Unit,
    noteLabel: String,
    reviewLabel: String,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
    ) {
        BookclubChip(
            label = noteLabel,
            selected = selected == AnnotationKind.NOTE,
            onClick = { onSelect(AnnotationKind.NOTE) },
            modifier = Modifier.weight(1f),
            fillsWidth = true,
        )
        BookclubChip(
            label = reviewLabel,
            selected = selected == AnnotationKind.REVIEW,
            onClick = { onSelect(AnnotationKind.REVIEW) },
            modifier = Modifier.weight(1f),
            fillsWidth = true,
        )
    }
}
