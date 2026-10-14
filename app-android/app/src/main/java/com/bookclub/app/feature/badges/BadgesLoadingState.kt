package com.bookclub.app.feature.badges

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.bookclub.app.ui.components.BookclubCard
import com.bookclub.app.ui.theme.BookclubBadgeMetric
import com.bookclub.app.ui.theme.BookclubRadius
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun BadgesLoadingState(label: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .semantics { contentDescription = label },
        verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackMd),
    ) {
        BookclubCard {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
                repeat(3) {
                    Box(
                        Modifier
                            .weight(1f)
                            .size(BookclubBadgeMetric.art)
                            .background(
                                BookclubThemeValues.colors.surfaceContainerHigh,
                                RoundedCornerShape(BookclubRadius.small),
                            )
                    )
                }
            }
        }
    }
}
