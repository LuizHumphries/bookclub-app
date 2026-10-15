package com.bookclub.app.feature.clubs.books

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import com.bookclub.app.app.BookclubUiState
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.feature.clubs.sheets.ClubSheetColumn
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.ui.components.BookclubIconButton
import com.bookclub.app.ui.components.BookclubNotice
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun ClubBooksDrawer(
    clubId: String,
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
) {
    val language = state.language
    val snapshot = state.product.clubs.snapshots[clubId]

    ClubSheetColumn {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                copy.text("clubBooksTitle", language),
                modifier = Modifier.weight(1f),
                style = BookclubThemeValues.type.headlineMedium,
            )
            BookclubIconButton(
                icon = Icons.Outlined.Close,
                contentDescription = copy.text("closeAction", language),
                onClick = actions.dismissSheet,
            )
        }

        if (snapshot == null) {
            BookclubNotice(copy.text("clubLoadFailed", language), true)
        } else {
            ClubBookCollectionDrawerContent(clubId, snapshot, state, copy, actions)
        }
    }
}
