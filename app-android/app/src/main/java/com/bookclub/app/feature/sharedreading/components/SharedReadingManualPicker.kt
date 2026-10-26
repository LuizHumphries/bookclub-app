package com.bookclub.app.feature.sharedreading.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.semantics.Role
import com.bookclub.app.ui.components.bookclubSelectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.feature.clubs.models.APIClubBook
import com.bookclub.app.ui.components.BookclubNotice
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun SharedReadingManualPicker(
    books: List<APIClubBook>, selectedBookID: String?, copy: BookclubCopy, onChoose: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackMd)) {
        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
            Text(copy.text("sharedReadingManualTitle"), style = BookclubThemeValues.type.headlineLarge, modifier = Modifier.semantics { heading() })
            Text(copy.text("sharedReadingManualBody"), style = BookclubThemeValues.type.bodyMedium, color = BookclubThemeValues.colors.onSurfaceVariant)
        }
        if (books.isEmpty()) BookclubNotice(copy.text("sharedReadingNoEligibleBooks"), false)
        Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
            books.forEach { book -> Box(Modifier.bookclubSelectable(selected = book.id == selectedBookID, role = Role.RadioButton, onClick = { onChoose(book.id) })) { SharedReadingBookOption(book, book.id == selectedBookID) } }
        }
    }
}
