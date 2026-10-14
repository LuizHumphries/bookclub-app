package com.bookclub.app.feature.clubs.create

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.runtime.Composable
import com.bookclub.app.feature.clubs.models.shouldAnimateClubRuleChanges
import com.bookclub.app.feature.sharedreading.*
import com.bookclub.app.ui.theme.BookclubMotion

@Composable
internal fun ClubRuleVisibility(
    visible: Boolean,
    content: @Composable () -> Unit,
) {
    if (shouldAnimateClubRuleChanges()) {
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(BookclubMotion.baseMillis)) + expandVertically(tween(BookclubMotion.baseMillis)),
            exit = fadeOut(tween(BookclubMotion.baseMillis)) + shrinkVertically(tween(BookclubMotion.baseMillis)),
            content = { content() },
        )
    } else if (visible) {
        content()
    }
}
