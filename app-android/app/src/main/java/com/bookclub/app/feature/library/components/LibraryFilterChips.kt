package com.bookclub.app.feature.library.components

import com.bookclub.app.feature.library.models.*
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.bookclub.app.feature.library.models.LibraryFilter
import com.bookclub.app.ui.components.BookclubChip
import com.bookclub.app.ui.theme.BookclubAccent
import com.bookclub.app.ui.theme.BookclubSpace

/** The horizontally scrolling status chips above the shelf. */
@Composable
internal fun LibraryFilterChips(
    selected: LibraryFilter,
    label: (LibraryFilter) -> String,
    accent: @Composable (LibraryFilter) -> BookclubAccent,
    onSelect: (LibraryFilter) -> Unit,
) {
    Box(Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(BookclubSpace.s1),
        ) {
            LibraryFilter.entries.forEach { filter ->
                BookclubChip(
                    label = label(filter),
                    selected = selected == filter,
                    onClick = { onSelect(filter) },
                    unselectedAccent = accent(filter),
                )
            }
            Spacer(Modifier.width(BookclubSpace.s2))
        }
    }
}
