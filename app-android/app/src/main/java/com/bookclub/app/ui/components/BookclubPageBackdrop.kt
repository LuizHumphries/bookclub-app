package com.bookclub.app.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import com.bookclub.app.R
import com.bookclub.app.ui.theme.BookclubThemeValues
import com.bookclub.app.ui.theme.PageBackdrop

/**
 * A named decorative page layer. The generated masters are complete viewport compositions,
 * including their approved fade into the terminal page surface. Android draws each one once
 * with aspect-fill sizing, clipped and top-aligned to the viewport. No extra runtime alpha,
 * mask, or secondary fade is applied over the approved composition.
 */
@Composable
internal fun BookclubPageBackdrop(
    mode: PageBackdrop,
    modifier: Modifier = Modifier.fillMaxSize(),
) {
    com.bookclub.app.ui.RecompositionProbe("BookclubPageBackdrop")
    val resource = when (mode) {
        PageBackdrop.None -> null
        PageBackdrop.Home -> if (BookclubThemeValues.isDarkTheme) {
            R.drawable.page_backdrop_home_dark
        } else {
            R.drawable.page_backdrop_home_light
        }
        PageBackdrop.ClubDetail -> if (BookclubThemeValues.isDarkTheme) {
            R.drawable.page_backdrop_club_detail_dark
        } else {
            R.drawable.page_backdrop_club_detail_light
        }
        PageBackdrop.Literary -> if (BookclubThemeValues.isDarkTheme) {
            R.drawable.page_backdrop_literary_dark
        } else {
            R.drawable.page_backdrop_literary_light
        }
        PageBackdrop.Achievements -> if (BookclubThemeValues.isDarkTheme) {
            R.drawable.page_backdrop_achievements_dark
        } else {
            R.drawable.page_backdrop_achievements_light
        }
        PageBackdrop.Reactions -> if (BookclubThemeValues.isDarkTheme) {
            R.drawable.page_backdrop_reactions_dark
        } else {
            R.drawable.page_backdrop_reactions_light
        }
    }
    resource?.let {
        Image(
            painter = painterResource(it),
            contentDescription = null,
            modifier = modifier,
            contentScale = ContentScale.Crop,
            alignment = Alignment.TopCenter,
        )
    }
}
