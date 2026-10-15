package com.bookclub.app.feature.userbook.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import com.bookclub.app.app.AppRoute
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.library.LibraryEntry
import com.bookclub.app.ui.components.BookclubChevron
import com.bookclub.app.ui.components.BookclubCover
import com.bookclub.app.ui.components.bookclubPress
import com.bookclub.app.ui.theme.BookclubIconSize
import com.bookclub.app.ui.theme.BookclubRadius
import com.bookclub.app.ui.theme.BookclubCoverMetric
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

/** Cover plus title, author, publisher, status badges and the details link. */
@Composable
internal fun PersonalBookSummary(
    entry: LibraryEntry,
    copy: ProductCopy,
    language: ProductLanguage,
    actions: BookclubActions,
) {
    Row(
        modifier = Modifier.height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackMd),
        verticalAlignment = Alignment.Top,
    ) {
        BookclubCover(
            entry.book.title,
            entry.book.normalizedCoverUrl,
            width = BookclubCoverMetric.largeWidth,
        )
        Column(
            Modifier.weight(1f).fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(BookclubSpace.detailMetadataGap),
        ) {
            Text(entry.book.title, style = BookclubThemeValues.type.headlineMedium)
            Text(
                entry.book.authorLine,
                style = BookclubThemeValues.type.bodyMedium,
                color = BookclubThemeValues.colors.onSurfaceVariant,
            )
            entry.book.publisher.takeIf(String::isNotBlank)?.let {
                Text(it, style = BookclubThemeValues.type.labelSmall, color = BookclubThemeValues.colors.onSurfaceVariant)
            }
            PersonalBookBadges(entry, copy, language)
            Spacer(Modifier.weight(1f))
            Row(
                modifier = Modifier
                    .heightIn(min = BookclubSpace.minimumTouchTarget)
                    .testTag("book.details.open")
                    .bookclubPress(
                        role = Role.Button,
                        shape = RoundedCornerShape(BookclubRadius.pill),
                    ) { actions.openDetail(AppRoute.BookDetails(entry.id)) },
                horizontalArrangement = Arrangement.spacedBy(BookclubSpace.micro),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    copy.text("bookViewMoreDetails", language),
                    style = BookclubThemeValues.type.labelBold,
                    color = BookclubThemeValues.colors.primary,
                )
                BookclubChevron(size = BookclubIconSize.small, tint = BookclubThemeValues.colors.primary)
            }
        }
    }
}
