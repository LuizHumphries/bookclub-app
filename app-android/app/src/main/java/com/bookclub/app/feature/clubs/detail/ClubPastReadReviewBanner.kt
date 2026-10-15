package com.bookclub.app.feature.clubs.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonSize
import com.bookclub.app.ui.components.BookclubButtonVariant
import com.bookclub.app.ui.components.BookclubCard
import com.bookclub.app.ui.theme.BookclubIconSize
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

/** Prompts the reader to settle past reads that are still waiting for a review. */
@Composable
internal fun ClubPastReadReviewBanner(copy: ProductCopy, language: ProductLanguage, onReview: () -> Unit) {
    BookclubCard(
        containerColor = BookclubThemeValues.colors.tertiaryTint10,
        contentPadding = BookclubSpace.cardPadding,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(BookclubSpace.s1),
            ) {
                Icon(Icons.Outlined.Checklist, contentDescription = null, modifier = Modifier.size(BookclubIconSize.medium))
                Text(
                    copy.text("clubPastReadReviewNotice", language),
                    modifier = Modifier.weight(1f),
                    style = BookclubThemeValues.type.bodyMedium,
                    color = BookclubThemeValues.colors.onSurface,
                )
            }
            BookclubButton(
                copy.text("clubPastReadReviewAction", language),
                onClick = onReview,
                variant = BookclubButtonVariant.Solid,
                size = BookclubButtonSize.Small,
                fullWidth = false,
            )
        }
    }
}
