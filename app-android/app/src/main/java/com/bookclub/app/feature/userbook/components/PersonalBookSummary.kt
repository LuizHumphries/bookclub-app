package com.bookclub.app.feature.userbook.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import com.bookclub.app.app.AppRoute
import com.bookclub.app.ui.LocalNavigation
import com.bookclub.app.ui.components.BookclubChevron
import com.bookclub.app.ui.components.bookclubPress
import com.bookclub.app.ui.theme.BookclubIconSize
import com.bookclub.app.ui.theme.BookclubThemeValues
import com.bookclub.app.ui.theme.BookclubSpace

/** Cover plus title, author, publisher, badges and the details destination. */
@Composable
internal fun PersonalBookSummary(
    title: String,
    author: String,
    publisher: String,
    detailsLabel: String,
    detailsRoute: AppRoute,
    cover: @Composable () -> Unit,
    badges: @Composable () -> Unit,
) {
    val navigate = LocalNavigation.current
    Row(
        modifier = Modifier.height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackMd),
        verticalAlignment = Alignment.Top,
    ) {
        cover()
        Column(
            Modifier.weight(1f).fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(BookclubSpace.detailMetadataGap),
        ) {
            Text(title, style = BookclubThemeValues.type.headlineMedium)
            Text(
                author,
                style = BookclubThemeValues.type.bodyMedium,
                color = BookclubThemeValues.colors.onSurfaceVariant,
            )
            if (publisher.isNotEmpty()) {
                Text(
                    publisher,
                    style = BookclubThemeValues.type.labelSmall,
                    color = BookclubThemeValues.colors.onSurfaceVariant,
                )
            }
            badges()
            Spacer(Modifier.weight(1f))
            Row(
                modifier = Modifier
                    .heightIn(min = BookclubSpace.tapTarget)
                    .testTag("book.details.open")
                    .bookclubPress(role = Role.Button) { navigate(detailsRoute) },
                horizontalArrangement = Arrangement.spacedBy(BookclubSpace.micro),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    detailsLabel,
                    style = BookclubThemeValues.type.labelBold,
                    color = BookclubThemeValues.colors.primary,
                )
                BookclubChevron(size = BookclubIconSize.small, tint = BookclubThemeValues.colors.primary)
            }
        }
    }
}
