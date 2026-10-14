package com.bookclub.app.feature.streak

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.Dp
import com.bookclub.app.R
import com.bookclub.app.ui.theme.BookclubStreakAccent

@DrawableRes
internal fun streakAccentDrawable(accent: BookclubStreakAccent): Int = when (accent) {
    BookclubStreakAccent.Drop -> R.drawable.streak_frame_drop
    BookclubStreakAccent.Flame -> R.drawable.streak_frame_flame
    BookclubStreakAccent.FlameLarge -> R.drawable.streak_frame_flame_large
    BookclubStreakAccent.Curl -> R.drawable.streak_frame_curl
    BookclubStreakAccent.Cluster -> R.drawable.streak_frame_cluster
    BookclubStreakAccent.LaurelFlame -> R.drawable.streak_frame_laurel_flame
    BookclubStreakAccent.CornerBracket -> R.drawable.streak_frame_corner_bracket
}

/** Decorative artwork: never announced and never given layout space (the frame keeps one size). */
@Composable
private fun StreakAccentImage(accent: BookclubStreakAccent, size: Dp, modifier: Modifier) {
    Image(
        painter = painterResource(streakAccentDrawable(accent)),
        contentDescription = null,
        modifier = modifier.size(size).clearAndSetSemantics { },
    )
}
