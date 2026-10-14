package com.bookclub.app.feature.sharedreading.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import com.bookclub.app.ui.components.BookclubCard
import com.bookclub.app.ui.theme.BookclubIconSize
import com.bookclub.app.ui.theme.BookclubShadows
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun SharedReadingChoiceButton(
    title: String,
    detail: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tone: SharedReadingChoiceTone,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val titleColor = tone.title
    BookclubCard(
        onClick = onClick,
        onClickLabel = title,
        containerColor = tone.fill,
        contentPadding = BookclubSpace.cardPadding,
        contentSpacing = BookclubSpace.zero,
        restingShadow = if (tone == SharedReadingChoiceTone.Existing) BookclubShadows.level1() else null,
        enabled = enabled,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier.size(BookclubSpace.minimumTouchTarget),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(BookclubIconSize.large),
                    tint = titleColor,
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(BookclubSpace.micro),
            ) {
                Text(
                    title,
                    style = BookclubThemeValues.type.labelBold,
                    color = titleColor,
                )
                Text(
                    detail,
                    style = BookclubThemeValues.type.labelSmall,
                    color = tone.detail,
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                contentDescription = null,
                modifier = Modifier.size(BookclubIconSize.medium),
                tint = titleColor,
            )
        }
    }
}
