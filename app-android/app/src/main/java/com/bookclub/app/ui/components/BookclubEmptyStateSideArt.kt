package com.bookclub.app.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.ui.unit.Dp
import com.bookclub.app.R
import com.bookclub.app.core.product.clubs.Club
import com.bookclub.app.ui.theme.BookclubSideArt

/** Trailing-side art for an empty-state card (`components.emptyState.sideArt`). */
enum class BookclubEmptyStateSideArt(
    @DrawableRes val drawable: Int,
    val heightScale: Float,
    val verticalAnchor: Float,
    /** Leading edge of the art, or null when it is trailing-aligned. */
    val leadingOffset: Dp?,
) {
    Club(R.drawable.home_empty_club, BookclubSideArt.clubHeightScale, BookclubSideArt.clubVerticalAnchor, null),
    Reading(
        R.drawable.home_empty_reading,
        BookclubSideArt.readingHeightScale,
        BookclubSideArt.readingVerticalAnchor,
        BookclubSideArt.readingLeadingOffset,
    ),
}
