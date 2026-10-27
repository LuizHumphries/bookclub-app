package com.bookclub.app.feature.badges.components

import com.bookclub.app.feature.badges.*
import com.bookclub.app.feature.badges.models.*

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.bookclub.app.ui.components.BookclubSkeletonLine
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun BadgesLoadingState(label: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .semantics { contentDescription = label },
        verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1),
    ) {
        BookclubSkeletonLine(BookclubThemeValues.type.headlineSmall)
        BookclubSkeletonLine(BookclubThemeValues.type.bodyMedium, width = 180.dp)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
            repeat(5) {
                Box(
                    Modifier
                        .weight(1f)
                        .aspectRatio(1f)
                        .background(BookclubThemeValues.colors.surfaceContainerHigh, CircleShape)
                )
            }
        }
    }
}
