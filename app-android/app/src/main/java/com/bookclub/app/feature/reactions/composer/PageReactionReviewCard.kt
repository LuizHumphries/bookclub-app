package com.bookclub.app.feature.reactions.composer

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.bookclub.app.ui.theme.BookclubRadius
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun PageReactionReviewCard(
    label: String,
    editLabel: String,
    enabled: Boolean,
    centerEditWithSummary: Boolean = false,
    onEdit: () -> Unit,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(BookclubRadius.small),
        color = BookclubThemeValues.colors.surfaceContainer,
    ) {
        Column(
            modifier = Modifier.padding(BookclubSpace.s2),
            verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1),
        ) {
            if (centerEditWithSummary) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1),
                    ) {
                        Text(
                            label,
                            style = BookclubThemeValues.type.labelBold,
                            color = BookclubThemeValues.colors.onSurfaceVariant,
                        )
                        content()
                    }
                    TextButton(
                        enabled = enabled,
                        onClick = onEdit,
                        modifier = Modifier.heightIn(min = BookclubSpace.minimumTouchTarget),
                        contentPadding = PaddingValues(horizontal = BookclubSpace.stackSm),
                    ) {
                        Text(editLabel)
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        label,
                        modifier = Modifier.weight(1f),
                        style = BookclubThemeValues.type.labelBold,
                        color = BookclubThemeValues.colors.onSurfaceVariant,
                    )
                    TextButton(
                        enabled = enabled,
                        onClick = onEdit,
                        modifier = Modifier.heightIn(min = BookclubSpace.minimumTouchTarget),
                        contentPadding = PaddingValues(horizontal = BookclubSpace.stackSm),
                    ) {
                        Text(editLabel)
                    }
                }
                content()
            }
        }
    }
}
