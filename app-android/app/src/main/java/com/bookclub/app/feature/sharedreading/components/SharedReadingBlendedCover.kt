package com.bookclub.app.feature.sharedreading.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import com.bookclub.app.core.product.clubs.ClubBook
import com.bookclub.app.ui.components.BookclubCover
import com.bookclub.app.ui.theme.BookclubLayout
import com.bookclub.app.ui.theme.BookclubSelectedBook
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun SharedReadingBlendedCover(book: ClubBook?, modifier: Modifier = Modifier) {
    val surface = BookclubThemeValues.colors.surfaceContainerLowest
    BoxWithConstraints(modifier.clipToBounds().clearAndSetSemantics {}) {
        val coverWidth = maxWidth * BookclubSelectedBook.coverWidthFraction
        Box(
            Modifier
                .align(Alignment.TopEnd)
                .width(coverWidth)
                .fillMaxHeight()
                .drawWithContent {
                    drawContent()
                    drawRect(
                        Brush.horizontalGradient(
                            BookclubLayout.transparentAlpha to surface,
                            BookclubSelectedBook.leadingFadeSoftFraction to
                                surface.copy(alpha = BookclubSelectedBook.leadingFadeSoftAlpha),
                            BookclubSelectedBook.leadingFadeClearFraction to Color.Transparent,
                        )
                    )
                    drawRect(
                        Brush.verticalGradient(
                            BookclubSelectedBook.bottomFadeStartFraction to Color.Transparent,
                            BookclubLayout.fullAlpha to surface,
                        )
                    )
                },
        ) {
            if (book == null) {
                Box(Modifier.fillMaxSize().background(BookclubThemeValues.colors.surfaceContainerHigh))
            } else {
                BookclubCover(
                    title = book.book.title,
                    imageReference = book.book.normalizedCoverUrl,
                    modifier = Modifier.wrapContentHeight(Alignment.Top, unbounded = true),
                    width = coverWidth,
                    showsChrome = false,
                )
            }
        }
    }
}
