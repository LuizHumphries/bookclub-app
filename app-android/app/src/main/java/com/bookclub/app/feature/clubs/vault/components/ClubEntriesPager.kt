package com.bookclub.app.feature.clubs.vault.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.feature.clubs.models.*
import com.bookclub.app.feature.clubs.services.ClubService
import com.bookclub.app.feature.clubs.vault.models.*
import com.bookclub.app.ui.*
import com.bookclub.app.ui.components.*
import com.bookclub.app.ui.theme.*

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.ui.Alignment
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints

@Composable
internal fun ClubEntriesPager(copy: BookclubCopy, page: Int, pageCount: Int, onPrevious: () -> Unit, onNext: () -> Unit) {
    val gap = BookclubSpace.stackSm
    Layout(modifier = Modifier.fillMaxWidth(), content = {
        BookclubButton(copy.text("communityNotesPreviousPage"), onPrevious, modifier = Modifier.testTag("club.entries.previous"), variant = BookclubButtonVariant.Tonal,
            size = BookclubButtonSize.Medium, fullWidth = false, enabled = page > 1, leadingIcon = Icons.AutoMirrored.Outlined.KeyboardArrowLeft)
        Text(copy.text("homePageOf", parameters = mapOf("page" to page.toString(), "total" to pageCount.toString())), Modifier.testTag("club.entries.page"),
            style = BookclubThemeValues.type.labelBold, color = BookclubThemeValues.colors.onSurfaceVariant, textAlign = TextAlign.Center)
        BookclubButton(copy.text("communityNotesNextPage"), onNext, modifier = Modifier.testTag("club.entries.next"), variant = BookclubButtonVariant.Tonal,
            size = BookclubButtonSize.Medium, fullWidth = false, enabled = page < pageCount, trailingIcon = Icons.AutoMirrored.Outlined.KeyboardArrowRight)
    }) { nodes, constraints ->
        val space = gap.roundToPx()
        val ideal = nodes.map { it.maxIntrinsicWidth(Constraints.Infinity) }
        val row = ideal.sum() + 2 * space <= constraints.maxWidth
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val previous = nodes[0].measure(loose)
        val next = nodes[2].measure(loose)
        val label = nodes[1].measure(loose.copy(maxWidth = if (row) (constraints.maxWidth - previous.width - next.width - 2 * space).coerceAtLeast(0) else constraints.maxWidth))
        val height = if (row) maxOf(previous.height, label.height, next.height) else label.height + space + maxOf(previous.height, next.height)
        layout(constraints.maxWidth, height) {
            if (row) { previous.placeRelative(0, (height - previous.height) / 2); label.placeRelative((constraints.maxWidth - label.width) / 2, (height - label.height) / 2); next.placeRelative(constraints.maxWidth - next.width, (height - next.height) / 2) }
            else {
                label.placeRelative((constraints.maxWidth - label.width) / 2, 0)
                val left = (constraints.maxWidth - previous.width - space - next.width) / 2
                previous.placeRelative(left, label.height + space); next.placeRelative(left + previous.width + space, label.height + space)
            }
        }
    }
}
