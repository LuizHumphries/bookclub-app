package com.bookclub.app.feature.sharedreading.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import androidx.compose.runtime.*
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.feature.sharedreading.models.SharedReadingCompletion
import com.bookclub.app.ui.theme.BookclubMotion

@Composable
internal fun SharedReadingCompletionOverlay(completion: MutableState<SharedReadingCompletion?>, copy: BookclubCopy,
    reduceMotion: Boolean, content: @Composable () -> Unit) {
    var displayed by remember { mutableStateOf(completion.value) }
    completion.value?.let { SideEffect { displayed = it } }
    content()
    val duration = if (reduceMotion) 0 else BookclubMotion.baseMillis
    AnimatedVisibility(completion.value != null, enter = fadeIn(tween(duration)), exit = fadeOut(tween(duration))) {
        displayed?.let { SharedReadingCompletionCelebration(it, copy) { completion.value = null } }
    }
}
