package com.bookclub.app.feature.sharedreading.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import com.bookclub.app.ui.components.BookclubCard
import com.bookclub.app.ui.components.BookclubSkeletonLine
import com.bookclub.app.ui.theme.BookclubRadius
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun SharedReadingLoadingState(label: String, canManage: Boolean = false) {
    val type = BookclubThemeValues.type
    BookclubCard(
        modifier = Modifier.clearAndSetSemantics { contentDescription = label },
        contentPadding = BookclubSpace.cardPadding,
        contentSpacing = BookclubSpace.stackMd,
    ) {
        BookclubSkeletonLine(type.labelBold, width = BookclubSpace.s6 * 3)
        Column {
            BookclubSkeletonLine(type.headlineLarge)
            BookclubSkeletonLine(type.headlineLarge)
        }
        BookclubSkeletonLine(type.labelSmall, width = BookclubSpace.s6 * 4)
        if (canManage) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
                repeat(2) {
                    Box(Modifier.weight(1f).height(BookclubSpace.controlHeightSm).background(BookclubThemeValues.colors.surfaceContainerHigh, RoundedCornerShape(BookclubRadius.pill)))
                }
            }
        }
    }
}
