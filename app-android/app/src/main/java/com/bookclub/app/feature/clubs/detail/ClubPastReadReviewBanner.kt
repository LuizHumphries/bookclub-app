package com.bookclub.app.feature.clubs.detail

import androidx.compose.runtime.Composable
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonVariant
import com.bookclub.app.ui.components.BookclubNotice

/** Prompts the reader to settle past reads that are still waiting for a review. */
@Composable
internal fun ClubPastReadReviewBanner(copy: ProductCopy, language: ProductLanguage, onReview: () -> Unit) {
    BookclubNotice(copy.text("clubPastReadReviewNotice", language), false)
    BookclubButton(
        copy.text("clubPastReadReviewAction", language),
        onClick = onReview,
        variant = BookclubButtonVariant.Text,
    )
}
