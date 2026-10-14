package com.bookclub.app.feature.sharedreading.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.clubs.ClubBook
import com.bookclub.app.ui.components.BookclubNotice
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun SharedReadingManualPicker(
    books: List<ClubBook>, selectedBookId: String?, copy: ProductCopy, language: ProductLanguage,
    onChoose: (ClubBook) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackMd)) {
        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
            Text(copy.text("sharedReadingManualTitle", language), style = BookclubThemeValues.type.headlineLarge, modifier = Modifier.semantics { heading() })
            Text(copy.text("sharedReadingManualBody", language), style = BookclubThemeValues.type.bodyMedium, color = BookclubThemeValues.colors.onSurfaceVariant)
        }
        if (books.isEmpty()) BookclubNotice(copy.text("sharedReadingNoEligibleBooks", language), false)
        Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
            books.forEach { book -> SharedReadingBookOption(book, book.id == selectedBookId) { onChoose(book) } }
        }
    }
}
