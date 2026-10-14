package com.bookclub.app.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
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
import com.bookclub.app.core.copy.ProductCopy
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
) {
    Row(
        modifier = Modifier.fillMaxWidth().semantics { heading() },
        horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(BookclubSpace.s1),
        ) {
            Text(
                title,
                modifier = Modifier.weight(1f, fill = false).alignByBaseline(),
                style = BookclubThemeValues.type.headlineLarge,
                color = BookclubThemeValues.colors.onSurface,
            )
            if (pageCount == null) {
                count?.let {
                    Text(
                        it.toString(),
                        modifier = Modifier.alignByBaseline(),
                        style = BookclubThemeValues.type.labelSmall,
                        color = BookclubThemeValues.colors.onSurface.copy(alpha = BookclubEmphasis.sectionHeaderCountOpacity),
                    )
                }
            }
        }
        pageCount?.takeIf { it > 1 }?.let { total ->
            Row(
                modifier = Modifier.clearAndSetSemantics {
                    contentDescription = pageAccessibility ?: ""
                },
                horizontalArrangement = Arrangement.spacedBy(BookclubSpace.micro),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                repeat(total) { index ->
                    Box(
                        modifier = Modifier
                            .size(BookclubSpace.detailMetadataGap)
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
    copy: ProductCopy,
    language: ProductLanguage,
    index: Int,
    total: Int,
): String = copy.text(
    "homeCarouselPageAccessibility",
    language,
    parameters = mapOf("page" to (index + 1).toString(), "total" to total.toString()),
)
