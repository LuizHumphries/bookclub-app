package com.bookclub.app.feature.userbook.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.userbook.BookNoteDeletion
import com.bookclub.app.core.product.userbook.UserBookAnnotation
import com.bookclub.app.core.product.userbook.UserBookAnnotationAudience
import com.bookclub.app.ui.theme.BookclubRadius
import com.bookclub.app.ui.theme.BookclubReviewMetric
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

/** The reader's single review, clipped to a preview height with a fade and a "view more" footer. */
@Composable
internal fun PersonalBookReviewPreview(
    review: UserBookAnnotation,
    notes: List<String>,
    isWorking: Boolean,
    copy: ProductCopy,
    language: ProductLanguage,
    onOpenAudience: (annotationId: String?, initialAudience: UserBookAnnotationAudience, initialShared: Boolean) -> Unit,
    onDelete: (BookNoteDeletion) -> Unit,
    onViewMore: () -> Unit,
) {
    var fullHeightPx by remember(review.annotationId, review.text) { mutableIntStateOf(0) }
    val maxHeightPx = with(LocalDensity.current) { BookclubReviewMetric.previewMaxHeight.roundToPx() }
    val isTruncated = fullHeightPx > maxHeightPx
    val reviewFill = BookclubThemeValues.accents.lagoon.fill
    Column(
        modifier = Modifier.testTag("review.section"),
        verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = BookclubReviewMetric.previewMaxHeight)
                .clip(RoundedCornerShape(BookclubRadius.card)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .wrapContentHeight(align = Alignment.Top, unbounded = true)
                    .onSizeChanged { fullHeightPx = it.height },
            ) {
                PersonalBookNoteCard(
                    text = review.text.orEmpty(),
                    annotation = review,
                    index = -1,
                    notes = notes,
                    isWorking = isWorking,
                    copy = copy,
                    language = language,
                    onOpenAudience = onOpenAudience,
                    onDelete = onDelete,
                    accentOverride = BookclubThemeValues.accents.lagoon,
                    onClick = {
                        onOpenAudience(
                            review.annotationId,
                            review.audience ?: UserBookAnnotationAudience.Private,
                            review.sharedWithCommunity,
                        )
                    },
                )
            }
            if (isTruncated) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(BookclubReviewMetric.previewFadeHeight)
                        .background(
                            Brush.verticalGradient(listOf(reviewFill.copy(alpha = 0f), reviewFill)),
                        ),
                )
            }
        }
        PersonalBookAnnotationFooter(
            viewMoreLabel = if (isTruncated) copy.text("bookViewMore", language) else null,
            viewMoreTag = "review.see-all",
            onViewMore = onViewMore,
            writeLabel = copy.text("bookEditReviewShort", language),
            writeTag = "review.write",
            enabled = !isWorking,
            onWrite = {
                onOpenAudience(
                    review.annotationId,
                    review.audience ?: UserBookAnnotationAudience.Private,
                    review.sharedWithCommunity,
                )
            },
        )
    }
}
