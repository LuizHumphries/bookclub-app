package com.bookclub.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import com.bookclub.app.ui.theme.BookclubLayout
import com.bookclub.app.ui.theme.BookclubRadius
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
fun BookclubSkeletonLine(
    style: TextStyle,
    modifier: Modifier = Modifier,
    width: Dp? = null,
    label: String? = null,
) {
    val density = LocalDensity.current
    val lineHeight = with(density) { style.lineHeight.toDp() }
    val inkHeight = with(density) { style.fontSize.toDp() } * BookclubLayout.skeletonInkHeightFraction
    Box(
        modifier = modifier.then(if (width == null) Modifier.fillMaxWidth() else Modifier.width(width))
            .height(lineHeight)
            .then(if (label == null) Modifier else Modifier.clearAndSetSemantics { contentDescription = label }),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            Modifier.fillMaxWidth().height(inkHeight)
                .background(BookclubThemeValues.colors.surfaceContainerHigh, RoundedCornerShape(BookclubRadius.cover))
        )
    }
}
