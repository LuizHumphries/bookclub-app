package com.bookclub.app.feature.communitynotes.components

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.ui.components.*
import com.bookclub.app.ui.theme.*

@Composable
internal fun CommunityNotesPager(page: Int, pageCount: Int, isLoading: Boolean, copy: BookclubCopy,
    onPrevious: () -> Unit, onNext: () -> Unit) {
    val pageLabel = copy.text("homePageOf", parameters = mapOf("page" to page.toString(), "total" to pageCount.toString()))
    @Composable fun Previous() = BookclubButton(copy.text("communityNotesPreviousPage"), onPrevious,
        modifier = Modifier.testTag("community-notes.previous"), variant = BookclubButtonVariant.Tonal,
        size = BookclubButtonSize.Medium, fullWidth = false, enabled = page > 1 && !isLoading,
        leadingIcon = Icons.AutoMirrored.Outlined.KeyboardArrowLeft)
    @Composable fun Next() = BookclubButton(copy.text("communityNotesNextPage"), onNext,
        modifier = Modifier.testTag("community-notes.next"), variant = BookclubButtonVariant.Tonal,
        size = BookclubButtonSize.Medium, fullWidth = false, enabled = page < pageCount && !isLoading, leadingIcon = Icons.AutoMirrored.Outlined.KeyboardArrowRight)
    @Composable fun Label(modifier: Modifier = Modifier) = Text(pageLabel,
        modifier.testTag("community-notes.page"), style = BookclubThemeValues.type.labelBold,
        color = BookclubThemeValues.colors.onSurfaceVariant, textAlign = TextAlign.Center)
    // Native equivalent of ViewThatFits: measure actual localized text/buttons before choosing a stack.
    SubcomposeLayout(Modifier.fillMaxWidth()) { constraints ->
        val gap = BookclubSpace.stackSm.roundToPx()
        val natural = subcompose("horizontal") { Previous(); Label(); Next() }
            .map { it.measure(Constraints()) }
        val width = constraints.maxWidth
        if (natural.sumOf { it.width } + 2 * gap <= width) {
            val height = natural.maxOf { it.height }
            layout(width, height) {
                val previous = natural[0]; val label = natural[1]; val next = natural[2]
                previous.placeRelative(0, (height - previous.height) / 2)
                val centerStart = previous.width + gap
                val centerWidth = width - previous.width - next.width - 2 * gap
                label.placeRelative(centerStart + (centerWidth - label.width) / 2, (height - label.height) / 2)
                next.placeRelative(width - next.width, (height - next.height) / 2)
            }
        } else {
            val stacked = subcompose("stacked") {
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
                    Label(Modifier.fillMaxWidth())
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
                        Box(Modifier.weight(1f)) { Previous() }
                        Box(Modifier.weight(1f), contentAlignment = androidx.compose.ui.Alignment.CenterEnd) { Next() }
                    }
                }
            }.single().measure(constraints.copy(minHeight = 0))
            layout(width, stacked.height) { stacked.placeRelative(0, 0) }
        }
    }
}
