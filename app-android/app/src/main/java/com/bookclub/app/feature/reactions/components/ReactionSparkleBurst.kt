package com.bookclub.app.feature.reactions.components

import android.animation.ValueAnimator
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import com.bookclub.app.feature.badges.components.BadgeAwardSparkles
import com.bookclub.app.ui.theme.BookclubMotion
import kotlinx.coroutines.delay

@Composable
internal fun ReactionSparkleBurst(
    trigger: Int,
    modifier: Modifier = Modifier,
) {
    val animatorsEnabled = ValueAnimator.areAnimatorsEnabled()
    var visible by remember { mutableStateOf(false) }

    LaunchedEffect(trigger) {
        visible = false
        if (trigger == 0 || !animatorsEnabled) return@LaunchedEffect
        delay(BookclubMotion.badgeAwardSparklesDelayMillis.toLong())
        visible = true
        delay(BookclubMotion.burstMillis.toLong())
        visible = false
    }

    if (animatorsEnabled) {
        Box(modifier = modifier.clearAndSetSemantics { }) {
            BadgeAwardSparkles(isVisible = visible)
        }
    }
}
