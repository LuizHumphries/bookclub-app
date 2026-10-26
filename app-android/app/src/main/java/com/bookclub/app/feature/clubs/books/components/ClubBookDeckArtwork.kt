package com.bookclub.app.feature.clubs.books.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.zIndex
import com.bookclub.app.feature.clubs.models.APIClubBook
import com.bookclub.app.ui.components.BookclubCover
import com.bookclub.app.ui.theme.BookclubBookDeck
import com.bookclub.app.ui.theme.BookclubCoverMetric

@Composable
internal fun ClubBookDeckArtwork(
    books: List<APIClubBook>,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(BookclubBookDeck.cardHeight),
        contentAlignment = Alignment.BottomCenter,
    ) {
        books.forEachIndexed { index, book ->
            BookclubCover(
                title = book.book.title,
                imageReference = book.book.coverURL,
                modifier = Modifier
                    .zIndex(BookclubBookDeck.zIndex(index, books.size))
                    .offset(x = BookclubBookDeck.horizontalOffset(index, books.size))
                    .graphicsLayer {
                        transformOrigin = TransformOrigin(0.5f, 1f)
                        scaleX = BookclubBookDeck.scale(index, books.size)
                        scaleY = BookclubBookDeck.scale(index, books.size)
                        rotationZ = BookclubBookDeck.rotation(index, books.size)
                    },
                width = BookclubCoverMetric.largeWidth,
            )
        }
    }
}
