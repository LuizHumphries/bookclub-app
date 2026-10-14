package com.bookclub.app.feature.clubs.vault

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.clubs.*
import com.bookclub.app.core.product.reactions.*
import com.bookclub.app.core.product.userbook.*
import com.bookclub.app.ui.components.*
import com.bookclub.app.ui.theme.*

/** Hero cover with title, author line and the archived / finished / unavailable badge. */
@Composable
internal fun ClubVaultBookHeader(
    book: ClubBook,
    copy: ProductCopy,
    language: ProductLanguage,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackMd), verticalAlignment = Alignment.Top) {
        BookclubCover(book.book.title, book.book.normalizedCoverUrl, width = BookclubCoverMetric.heroWidth)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
            Text(book.book.title, style = BookclubThemeValues.type.headlineMedium)
            Text(
                book.book.authorLine,
                style = BookclubThemeValues.type.bodyMedium,
                color = BookclubThemeValues.colors.onSurfaceVariant,
            )
            if (book.state == "archived") BookclubStatusBadge(copy.text("clubArchivedBook", language))
            else if (book.state == "past_read") BookclubStatusBadge(
                copy.text("clubReadingFinished", language),
                tone = BookclubStatusBadgeTone.Progress,
            )
            else if (book.state != "available") BookclubStatusBadge(copy.text("clubBookStateUnavailable", language))
        }
    }
}
