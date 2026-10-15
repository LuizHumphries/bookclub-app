package com.bookclub.app.feature.clubs.books

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.clubs.ClubBook
import com.bookclub.app.ui.components.BookclubCard
import com.bookclub.app.ui.theme.BookclubBookDeck
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun ClubBookDeckCard(
    books: List<ClubBook>,
    totalBookCount: Int,
    copy: ProductCopy,
    language: ProductLanguage,
    onOpen: () -> Unit,
) {
    val title = copy.text("clubBooksTitle", language)
    val countLabel = copy.text(
        "clubBookCount",
        language,
        variant = if (totalBookCount == 1) 1 else 2,
        parameters = mapOf("count" to totalBookCount.toString()),
    )
    val actionLabel = copy.text("clubBookDrawerOpenAction", language)

    BookclubCard(
        modifier = Modifier.semantics {
            contentDescription = "$title, $countLabel"
        },
        onClick = onOpen,
        onClickLabel = actionLabel,
        contentPadding = BookclubSpace.zero,
        contentSpacing = BookclubSpace.zero,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(BookclubBookDeck.cardHeight)
                .clearAndSetSemantics {},
        ) {
            ClubBookDeckArtwork(books = books)

            ClubBookDeckArtwork(
                books = books,
                modifier = Modifier
                    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                    .drawWithContent {
                        drawContent()
                        drawRect(
                            brush = Brush.verticalGradient(
                                0f to Color.Transparent,
                                BookclubBookDeck.blendMaskMidStop to
                                    Color.Black.copy(alpha = BookclubBookDeck.blendMaskMidAlpha),
                                1f to Color.Black,
                            ),
                            blendMode = BlendMode.DstIn,
                        )
                    }
                    .blur(BookclubBookDeck.blendBlurRadius),
            )

            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(BookclubBookDeck.blendHeight)
                    .background(
                        Brush.verticalGradient(
                            0f to BookclubThemeValues.colors.surfaceContainerLowest.copy(alpha = 0f),
                            BookclubBookDeck.blendSurfaceSoftStop to
                                BookclubThemeValues.colors.surfaceContainerLowest.copy(
                                    alpha = BookclubBookDeck.blendSurfaceSoftAlpha
                                ),
                            BookclubBookDeck.blendSurfaceSolidStop to
                                BookclubThemeValues.colors.surfaceContainerLowest,
                            1f to BookclubThemeValues.colors.surfaceContainerLowest,
                        )
                    ),
            )

            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = BookclubSpace.cardPadding)
                    .padding(bottom = BookclubSpace.stackMd),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    countLabel,
                    style = BookclubThemeValues.type.labelBold,
                    color = BookclubThemeValues.colors.onSurface,
                )
                Text(
                    actionLabel,
                    style = BookclubThemeValues.type.labelBold,
                    color = BookclubThemeValues.colors.primary,
                )
            }
        }
    }
}
