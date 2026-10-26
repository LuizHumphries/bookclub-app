package com.bookclub.app.feature.sharedreading.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.feature.sharedreading.models.SelectionGlyph
import com.bookclub.app.ui.components.bookclubPress
import com.bookclub.app.ui.theme.BookclubRadius
import com.bookclub.app.ui.theme.BookclubSelection
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SharedReadingSelectionSheet(
    copy: BookclubCopy,
    isMutating: Boolean,
    onDismiss: () -> Unit,
    onBack: (() -> Unit)? = null,
    footer: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val currentIsMutating by rememberUpdatedState(isMutating)
    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
        confirmValueChange = { !currentIsMutating },
    )
    ModalBottomSheet(
        onDismissRequest = { if (!isMutating) onDismiss() },
        sheetState = sheetState,
        containerColor = BookclubThemeValues.colors.surface,
        shape = RoundedCornerShape(topStart = BookclubRadius.input, topEnd = BookclubRadius.input),
    ) {
        com.bookclub.app.ui.NativeSheetPresentationEffect()

        Column(Modifier.fillMaxHeight(BookclubSelection.sheetHeightFraction)) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = BookclubSpace.containerMargin),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                val label = copy.text(if (onBack == null) "closeAction" else "backAction")
                Box(
                    modifier = Modifier.size(BookclubSpace.minimumTouchTarget)
                        .background(BookclubThemeValues.colors.surfaceContainerLowest, CircleShape)
                        .semantics { contentDescription = label }
                        .bookclubPress(enabled = !isMutating, shape = CircleShape) { (onBack ?: onDismiss)() },
                    contentAlignment = Alignment.Center,
                ) {
                    SelectionIcon(if (onBack == null) SelectionGlyph.Close else SelectionGlyph.Back, BookclubThemeValues.colors.primary)
                }
            }
            Column(
                modifier = Modifier.weight(1f).verticalScroll(rememberScrollState())
                    .padding(BookclubSpace.containerMargin),
                verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackMd),
                content = content,
            )
            if (footer != null) {
                Box(Modifier.fillMaxWidth().padding(BookclubSpace.containerMargin)) { footer() }
            }
        }
    }
}
