package com.bookclub.app.feature.sharedreading.components

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.bookclub.app.ui.theme.BookclubRadius
import com.bookclub.app.ui.theme.BookclubSelection
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun SelectionSurface(
    modifier: Modifier = Modifier,
    fill: Color = BookclubThemeValues.colors.surfaceContainerLowest,
    rim: Color = BookclubThemeValues.colors.surfaceContainerLow,
    content: @Composable () -> Unit,
) {
    Surface(modifier = modifier, shape = RoundedCornerShape(BookclubRadius.input), color = rim) {
        Surface(
            modifier = Modifier.padding(BookclubSelection.shellInset),
            shape = RoundedCornerShape(BookclubSelection.innerRadius),
            color = fill,
            content = content,
        )
    }
}
