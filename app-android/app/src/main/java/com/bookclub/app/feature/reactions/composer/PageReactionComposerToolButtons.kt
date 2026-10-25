package com.bookclub.app.feature.reactions.composer

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.SentimentSatisfied
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.layout.size
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.ui.theme.BookclubIconSize
import com.bookclub.app.ui.theme.BookclubRadius
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

/** The composer's single emoji slot: opens the picker and shows the chosen emoji. */
@Composable
internal fun PageReactionComposerToolButtons(
    copy: ProductCopy,
    language: ProductLanguage,
    emoji: String?,
    onOpenEmoji: () -> Unit,
) {
    val accent = BookclubThemeValues.accents.sunset
    val label = if (emoji == null) {
        copy.text("reactionComposerEmojiLabel", language)
    } else {
        copy.text("reactionComposerEmojiSelectedLabel", language, parameters = mapOf("emoji" to emoji))
    }
    Row(
        modifier = Modifier
            .sizeIn(minWidth = BookclubSpace.minimumTouchTarget, minHeight = BookclubSpace.minimumTouchTarget)
            .background(accent.fill, RoundedCornerShape(BookclubRadius.pill))
            .clickable(onClick = onOpenEmoji)
            .padding(horizontal = if (emoji == null) BookclubSpace.s2 else BookclubSpace.s1)
            .semantics { contentDescription = label }
            .testTag("reaction.composer.emoji"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(BookclubSpace.micro, Alignment.CenterHorizontally),
    ) {
        if (emoji != null) {
            Text(emoji, style = BookclubThemeValues.type.headlineSmall)
        } else {
            Icon(
                Icons.Outlined.SentimentSatisfied,
                contentDescription = null,
                modifier = Modifier.size(BookclubIconSize.medium),
                tint = accent.ink,
            )
            Text(
                copy.text("reactionComposerEmojiLabel", language),
                style = BookclubThemeValues.type.labelSmall,
                color = accent.ink,
                maxLines = 1,
            )
        }
    }
}
