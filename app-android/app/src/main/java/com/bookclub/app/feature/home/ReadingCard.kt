package com.bookclub.app.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import com.bookclub.app.app.AppRoute
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.app.ProductSheet
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.library.LibraryEntry
import com.bookclub.app.ui.components.BookclubCard
import com.bookclub.app.ui.components.BookclubCover
import com.bookclub.app.ui.components.BookclubNotice
import com.bookclub.app.ui.components.BookclubProgressDial
import com.bookclub.app.ui.components.bookclubPress
import com.bookclub.app.ui.theme.BookclubCoverMetric
import com.bookclub.app.ui.theme.BookclubRadius
import com.bookclub.app.ui.theme.BookclubShadows
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun ReadingCard(
    entry: LibraryEntry,
    copy: ProductCopy,
    language: ProductLanguage,
    errorMessage: String?,
    actions: BookclubActions,
) {
    val accent = BookclubThemeValues.accents.forKey(entry.book.title)
    val pressInteractionSource = remember { MutableInteractionSource() }
    BookclubCard(
        contentPadding = BookclubSpace.zero,
        contentSpacing = BookclubSpace.zero,
        restingShadow = BookclubShadows.level2(),
        pressInteractionSource = pressInteractionSource,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .bookclubPress(
                    role = Role.Button,
                    shape = RoundedCornerShape(
                        topStart = BookclubRadius.card,
                        topEnd = BookclubRadius.card,
                    ),
                    interactionSource = pressInteractionSource,
                    showIndication = false,
                ) { actions.openDetail(AppRoute.PersonalBook(entry.id)) }
                .padding(BookclubSpace.cardPaddingLg),
            horizontalArrangement = Arrangement.spacedBy(BookclubSpace.gutter),
            verticalAlignment = Alignment.Top,
        ) {
            BookclubCover(
                entry.book.title,
                entry.book.normalizedCoverUrl,
                width = BookclubCoverMetric.heroWidth,
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(BookclubSpace.micro)) {
                Text(entry.book.title, style = BookclubThemeValues.type.headlineSmall)
                Text(
                    entry.book.authorLine,
                    style = BookclubThemeValues.type.bodyMedium,
                    color = BookclubThemeValues.colors.onSurfaceVariant,
                )
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(accent.fill.copy(alpha = BookclubThemeValues.colors.primaryTint16Opacity))
                .bookclubPress(
                    role = Role.Button,
                    shape = RoundedCornerShape(
                        bottomStart = BookclubRadius.card,
                        bottomEnd = BookclubRadius.card,
                    ),
                    interactionSource = pressInteractionSource,
                    showIndication = false,
                ) { actions.showSheet(ProductSheet.Page(entry.id)) }
                .padding(horizontal = BookclubSpace.cardPaddingLg, vertical = BookclubSpace.stackSm),
            horizontalArrangement = Arrangement.spacedBy(BookclubSpace.gutter),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(BookclubSpace.micro)) {
                Text(
                    copy.text(if (entry.currentRecord != null) "bookUpdatePrompt" else "bookStartPrompt", language),
                    style = BookclubThemeValues.type.headlineSmall,
                    color = accent.ink,
                )
                Text(
                    if (entry.currentRecord == null) {
                        copy.text(
                            "searchPageCount",
                            language,
                            parameters = mapOf("pages" to entry.pageCount.toString()),
                        )
                    } else {
                        pageLine(copy, language, entry.currentPage, entry.pageCount)
                    },
                    style = BookclubThemeValues.type.labelSmall,
                    color = BookclubThemeValues.colors.onSurfaceVariant,
                )
            }
            BookclubProgressDial(
                fraction = entry.fraction,
                text = entry.currentRecord?.let { "${(entry.fraction * 100).toInt()}%" },
                diameter = BookclubSpace.readingDial,
            )
        }
        errorMessage?.let {
            BookclubNotice(it, isError = true)
        }
    }
}
