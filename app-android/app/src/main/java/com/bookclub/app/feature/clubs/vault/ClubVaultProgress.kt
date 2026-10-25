package com.bookclub.app.feature.clubs.vault

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import com.bookclub.app.app.AppRoute
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.app.ProductSheet
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.clubs.*
import com.bookclub.app.feature.library.models.LibraryBook
import com.bookclub.app.core.product.reactions.*
import com.bookclub.app.core.product.userbook.*
import com.bookclub.app.ui.components.*
import com.bookclub.app.ui.theme.*
import kotlin.math.roundToInt

/** Tappable personal-progress card: opens the page sheet, or the personal book once finished or abandoned. */
@Composable
internal fun ClubVaultProgress(
    entry: LibraryBook,
    copy: ProductCopy,
    language: ProductLanguage,
    actions: BookclubActions,
) {
    val isTerminal = entry.record?.readingStatus in setOf(
        ReadingStatus.Completed,
        ReadingStatus.Abandoned,
    )
    BookclubCard(
        onClick = {
            if (isTerminal) {
                actions.openDetail(AppRoute.PersonalBook(entry.id))
            } else {
                actions.showSheet(ProductSheet.Page(entry.id))
            }
        },
        containerColor = BookclubThemeValues.colors.tertiaryTint10,
        contentPadding = BookclubSpace.cardPadding,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(BookclubSpace.gutter)) {
            BookclubProgressDial(
                entry.fraction,
                entry.record?.let { "${(entry.fraction * 100).roundToInt()}%" },
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(BookclubSpace.tightGap)) {
                Text(
                    copy.text(if (entry.record == null) "bookStartPrompt" else "bookUpdatePrompt", language),
                    style = BookclubThemeValues.type.headlineSmall,
                )
                if (entry.record != null) {
                    Text(
                        copy.text(
                            "homePageOf",
                            language,
                            parameters = mapOf("page" to entry.currentPage.toString(), "total" to entry.pageCount.toString()),
                        ),
                        style = BookclubThemeValues.type.bodyMedium,
                        color = BookclubThemeValues.colors.onSurfaceVariant,
                    )
                }
            }
            BookclubChevron(size = BookclubIconSize.small, tint = BookclubThemeValues.colors.tertiary)
        }
    }
}
