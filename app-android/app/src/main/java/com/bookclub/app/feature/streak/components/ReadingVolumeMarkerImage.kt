package com.bookclub.app.feature.streak.components

import com.bookclub.app.feature.streak.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.bookclub.app.ui.theme.BookclubReadingVolumeMarker
import com.bookclub.app.ui.theme.BookclubThemeValues

/** The vector day marker; the dark variant is chosen from the resolved theme. */
@Composable
internal fun ReadingVolumeMarkerImage(marker: BookclubReadingVolumeMarker) {
    Image(
        painter = painterResource(streakMarkerDrawable(marker, BookclubThemeValues.isDarkTheme)),
        contentDescription = null,
        modifier = Modifier.size(BookclubReadingVolumeMarker.SIZE_DP.dp),
    )
}
