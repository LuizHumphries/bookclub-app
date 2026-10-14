package com.bookclub.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import com.bookclub.app.ui.theme.BookclubCoverMetric
import com.bookclub.app.ui.theme.BookclubRadius
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
fun BookclubSkeletonCover(width: Dp = BookclubCoverMetric.smallWidth) {
    Box(
        Modifier.width(width).aspectRatio(BookclubCoverMetric.widthToHeightRatio)
            .background(BookclubThemeValues.colors.surfaceContainerHigh, RoundedCornerShape(BookclubRadius.cover))
    )
}
