package com.bookclub.app.feature.reactions.composer

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.ui.theme.BookclubRadius
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

/** Fixed set offered by the composer's single emoji slot (same order as iOS). */
internal object PageReactionEmojiPalette {
    val all: List<String> = listOf(
        "😀", "😂", "🥹", "😍", "🥰", "😭",
        "😮", "🤯", "😡", "😢", "🤔", "🙄",
        "🔥", "❤️", "💔", "✨", "👏", "🙌",
        "👍", "👎", "🎉", "📚", "😴", "🤩",
    )
}

/** Bottom sheet with a grid of common emoji and a clear option. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PageReactionComposerEmojiPicker(
    copy: ProductCopy,
    language: ProductLanguage,
    selected: String?,
    onSelect: (String) -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        modifier = Modifier.semantics { testTagsAsResourceId = true },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        com.bookclub.app.ui.NativeSheetPresentationEffect()

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = BookclubSpace.pageHorizontalInset)
                .padding(bottom = BookclubSpace.s2),
            verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
        ) {
            Text(
                copy.text("reactionComposerEmojiPickerTitle", language),
                modifier = Modifier.semantics { heading() },
                style = BookclubThemeValues.type.headlineSmall,
                color = BookclubThemeValues.colors.onSurface,
            )
            LazyVerticalGrid(
                columns = GridCells.Adaptive(BookclubSpace.minimumTouchTarget),
                modifier = Modifier.fillMaxWidth().heightIn(max = BookclubSpace.s6 * 6),
                horizontalArrangement = Arrangement.spacedBy(BookclubSpace.s1),
                verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1),
            ) {
                items(PageReactionEmojiPalette.all) { emoji ->
                    val isSelected = selected == emoji
                    Box(
                        modifier = Modifier
                            .sizeIn(minWidth = BookclubSpace.minimumTouchTarget, minHeight = BookclubSpace.minimumTouchTarget)
                            .background(
                                if (isSelected) BookclubThemeValues.colors.surfaceContainerHigh
                                else androidx.compose.ui.graphics.Color.Transparent,
                                RoundedCornerShape(BookclubRadius.small),
                            )
                            .clickable { onSelect(emoji) }
                            .semantics {
                                contentDescription = emoji
                                this.selected = isSelected
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(emoji, style = BookclubThemeValues.type.headlineSmall)
                    }
                }
            }
            if (selected != null) {
                TextButton(
                    onClick = onClear,
                    modifier = Modifier.testTag("reaction.composer.emoji.clear"),
                ) {
                    Text(copy.text("reactionComposerEmojiClear", language))
                }
            }
        }
    }
}
