package com.bookclub.app.feature.userbook.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.feature.userbook.models.APIUserBookAnnotation
import com.bookclub.app.ui.components.BookclubIconButton
import com.bookclub.app.ui.theme.BookclubRadius
import com.bookclub.app.ui.theme.BookclubReviewMetric
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

/**
 * The reader's one review in an emphasized card. Tapping the text edits it. The text is clamped
 * to a fixed height and the overflow fades into the card; the full height decides whether the
 * footer offers "view more".
 */
@Composable
internal fun PersonalBookReviewPreview(
    review: APIUserBookAnnotation,
    isWorking: Boolean,
    copy: ProductCopy,
    language: ProductLanguage,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onViewMore: () -> Unit,
) {
    var fullHeightPx by remember(review.annotationId, review.text) { mutableIntStateOf(0) }
    val maxHeightPx = with(LocalDensity.current) { BookclubReviewMetric.previewMaxHeight.roundToPx() }
    val isTruncated = fullHeightPx > maxHeightPx
    val accent = BookclubThemeValues.accents.lagoon
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("review.section")
            .clip(RoundedCornerShape(BookclubRadius.card))
            .background(accent.fill)
            .padding(BookclubSpace.cardPadding),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
            verticalAlignment = Alignment.Top,
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(max = BookclubReviewMetric.previewMaxHeight)
                    .clip(RoundedCornerShape(BookclubRadius.card))
                    .clickable(enabled = !isWorking, role = Role.Button, onClick = onEdit)
                    .testTag("review.edit"),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .wrapContentHeight(align = Alignment.Top, unbounded = true)
                        .onSizeChanged { fullHeightPx = it.height },
                ) {
                    Text(
                        review.text.orEmpty(),
                        style = BookclubThemeValues.type.bodyMediumStrong,
                        color = accent.ink,
                    )
                }
                if (isTruncated) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(BookclubReviewMetric.previewFadeHeight)
                            .background(Brush.verticalGradient(listOf(accent.fill.copy(alpha = 0f), accent.fill))),
                    )
                }
            }
            BookclubIconButton(
                icon = Icons.Outlined.Delete,
                contentDescription = copy.text("bookDeleteReview", language),
                onClick = onDelete,
                enabled = !isWorking,
                tint = accent.ink,
            )
        }
        PersonalBookAnnotationFooter(
            viewMoreLabel = if (isTruncated) copy.text("bookViewMore", language) else null,
            viewMoreTag = "review.see-all",
            onViewMore = onViewMore,
            writeLabel = copy.text("bookEditReviewShort", language),
            writeTag = "review.write",
            enabled = !isWorking,
            onWrite = onEdit,
        )
    }
}
