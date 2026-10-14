package com.bookclub.app.feature.userbook

import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonSize
import com.bookclub.app.ui.components.BookclubButtonVariant
import com.bookclub.app.ui.components.BookclubCard
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun PersonalBookReviewEmpty(
    canWrite: Boolean,
    copy: ProductCopy,
    language: ProductLanguage,
    onCreate: () -> Unit,
) {
    BookclubCard(contentPadding = BookclubSpace.cardPadding) {
        Text(
            copy.text("bookReviewsEmpty", language),
            style = BookclubThemeValues.type.bodyMedium,
            color = BookclubThemeValues.colors.onSurfaceVariant,
        )
        BookclubButton(
            label = copy.text("bookCreateReview", language),
            onClick = onCreate,
            modifier = Modifier.testTag("review.create"),
            variant = BookclubButtonVariant.Ghost,
            size = BookclubButtonSize.Medium,
            enabled = canWrite,
        )
    }
}
