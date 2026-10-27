package com.bookclub.app.feature.sharedreading.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import com.bookclub.app.ui.components.bookclubPress
import com.bookclub.app.ui.theme.*

/** Compose's label/action arguments are the native equivalent of ButtonStyle.Configuration. */
internal class SharedReadingChoiceButtonStyle(val tone: SharedReadingChoiceTone, val isLoading: Boolean) {
    @Composable
    fun makeBody(enabled: Boolean, action: () -> Unit, label: @Composable () -> Unit) {
        val shape = RoundedCornerShape(BookclubRadius.card)
        Box(Modifier.fillMaxWidth().clip(shape).background(tone.fill)
            .then(if (tone.hasOutline) Modifier.border(BookclubRadius.ghostBorder, BookclubThemeValues.colors.primary, shape) else Modifier)
            .bookclubPress(enabled = enabled && !isLoading, shape = shape, onClick = action)
            .alpha(if (enabled) 1f else BookclubLayout.disabledAlpha)
            .padding(BookclubSpace.cardPadding), contentAlignment = Alignment.CenterStart) {
            Box(Modifier.alpha(if (isLoading) 0f else 1f)) { label() }
            if (isLoading) CircularProgressIndicator(Modifier.align(Alignment.Center), color = tone.title)
        }
    }
}
