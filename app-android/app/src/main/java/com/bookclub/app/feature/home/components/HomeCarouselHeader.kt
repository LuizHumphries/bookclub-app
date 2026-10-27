package com.bookclub.app.feature.home.components

import androidx.compose.ui.semantics.*

import com.bookclub.app.feature.home.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.ui.theme.BookclubEmphasis
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun HomeCarouselHeader(
    title: String,
    count: Int?,
    pageIndex: Int?,
    pageCount: Int?,
    pageAccessibility: String?,
    onAdjust: ((AccessibilityAdjustmentDirection) -> Unit)?,
) {
    Row(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.weight(1f)) {
            Text(
                title,
                modifier = Modifier.weight(1f, fill = false).alignByBaseline().semantics { heading() },
                style = BookclubThemeValues.type.headlineLarge,
                color = BookclubThemeValues.colors.onSurface,
            )
            if (pageCount == null) {
                count?.let {
                    Text(
                        it.toString(),
                        modifier = Modifier.padding(start = BookclubSpace.s1).alignByBaseline(),
                        style = BookclubThemeValues.type.labelSmall,
                        color = BookclubThemeValues.colors.onSurface.copy(alpha = BookclubEmphasis.sectionHeaderCountOpacity),
                    )
                }
            }
        }
        pageCount?.takeIf { it > 1 }?.let { total ->
            Row(
                modifier = Modifier
                    .padding(start = BookclubSpace.stackSm)
                    .alignBy { it.measuredHeight }
                    .clearAndSetSemantics {
                        contentDescription = pageAccessibility ?: ""
                        if (onAdjust != null) {
                            horizontalScrollAxisRange = ScrollAxisRange({ (pageIndex ?: 0).toFloat() }, { (total - 1).toFloat() })
                            scrollBy { x, _ ->
                                when { x > 0 -> onAdjust(AccessibilityAdjustmentDirection.Increment); x < 0 -> onAdjust(AccessibilityAdjustmentDirection.Decrement) }
                                x != 0f
                            }
                        }
                    },
                horizontalArrangement = Arrangement.spacedBy(BookclubSpace.micro),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                repeat(total) { index ->
                    Box(
                        modifier = Modifier
                            .size(com.bookclub.app.ui.theme.BookclubCoverMetric.compactTitleInset)
                            .background(
                                color = if (index == pageIndex) {
                                    BookclubThemeValues.colors.onSurface
                                } else {
                                    BookclubThemeValues.colors.onSurfaceVariant.copy(
                                        alpha = BookclubEmphasis.homeCarouselInactiveDotOpacity,
                                    )
                                },
                                shape = CircleShape,
                            ),
                    )
                }
            }
        }
    }
}

internal fun homeSectionCounterAccessibility(
    copy: BookclubCopy,
    index: Int,
    total: Int,
): String = copy.text(
    "homeCarouselPageAccessibility",
    parameters = mapOf("page" to (index + 1).toString(), "total" to total.toString()),
)

internal enum class AccessibilityAdjustmentDirection { Increment, Decrement }
