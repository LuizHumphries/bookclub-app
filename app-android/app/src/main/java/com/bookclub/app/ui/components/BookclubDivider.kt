package com.bookclub.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
fun BookclubDivider() {
    Box(
        Modifier
            .fillMaxWidth()
            .padding(start = BookclubSpace.cardPadding)
            .height(BookclubSpace.dividerHeight)
            .background(BookclubThemeValues.colors.outlineVariant.copy(alpha = 0.6f))
    )
}
