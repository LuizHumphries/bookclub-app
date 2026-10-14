package com.bookclub.app.feature.userbook

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.bookclub.app.app.BookclubUiState
import com.bookclub.app.app.ProductSheet
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.library.LibraryEntry
import com.bookclub.app.core.product.PartialDate
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonSize
import com.bookclub.app.ui.components.BookclubButtonVariant
import com.bookclub.app.ui.components.BookclubNotice
import com.bookclub.app.ui.components.BookclubPartialDatePicker
import com.bookclub.app.ui.theme.BookclubNookArtMetric
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues
import kotlin.math.roundToInt

/** The writing-nook art, blurred and faded out toward the bottom, behind a sheet's top edge. */
@Composable
internal fun NookArtBackdrop(modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(
            if (BookclubThemeValues.isDarkTheme) {
                com.bookclub.app.R.drawable.review_nook_dark
            } else {
                com.bookclub.app.R.drawable.review_nook_light
            },
        ),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = modifier
            .fillMaxWidth()
            .height(BookclubNookArtMetric.height)
            .blur(BookclubNookArtMetric.blurRadius)
            .alpha(BookclubNookArtMetric.opacity)
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithContent {
                drawContent()
                drawRect(
                    Brush.verticalGradient(listOf(Color.Black, Color.Transparent)),
                    blendMode = BlendMode.DstIn,
                )
            }
            .clearAndSetSemantics { },
    )
}

/** The sheet's own handle sits above its content, so it is drawn here, over the art. */
@Composable
internal fun NookSheetHandle(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .padding(top = BookclubNookArtMetric.handleTop)
            .size(BookclubNookArtMetric.handleWidth, BookclubNookArtMetric.handleHeight)
            .clip(CircleShape)
            .background(BookclubThemeValues.colors.onSurfaceVariant.copy(alpha = 0.4f))
            .clearAndSetSemantics { },
    )
}

@Composable
fun BookSheet(
    sheet: ProductSheet,
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
) {
    val language = state.language
    when (sheet) {
        is ProductSheet.Page -> {
            val entry = state.product.library.entries.firstOrNull { it.id == sheet.userBookId }
            if (entry == null) {
                SheetColumn {
                    BookclubNotice(copy.text("bookLoadFailed", language), true)
                    BookclubButton(copy.text("bookCancel", language), actions.dismissSheet, variant = BookclubButtonVariant.Text)
                }
            } else {
                PageSheet(entry, state, copy, language, actions)
            }
        }
        is ProductSheet.NoteEditor -> {
            val entry = state.product.library.entries.firstOrNull { it.id == sheet.userBookId }
            if (entry == null) {
                SheetColumn {
                    BookclubNotice(copy.text("bookLoadFailed", language), true)
                    BookclubButton(copy.text("bookCancel", language), actions.dismissSheet, variant = BookclubButtonVariant.Text)
                }
            } else {
                ClubVaultNoteEditorSheet(sheet, entry, state, copy, language, actions)
            }
        }
        is ProductSheet.DeleteReading -> {
            val entry = state.product.library.entries.firstOrNull { it.id == sheet.userBookId }
            val record = entry?.history?.firstOrNull { it.id == sheet.readingRecordId }
            val period = record?.let { readingPeriod(it, 1, copy, language) }
                ?: copy.text("bookReadingHistoryTitle", language)
            SheetColumn {
                Text(
                    copy.text("bookDeleteReadingTitle", language, parameters = mapOf("period" to period)),
                    style = BookclubThemeValues.type.headlineMedium,
                )
                Text(copy.text("bookDeleteReadingBody", language), style = BookclubThemeValues.type.bodyMedium)
                entry?.let { state.product.library.operationErrors[it.id] }?.let { BookclubNotice(it, true) }
                BookclubButton(
                    copy.text("bookDeleteReadingConfirm", language),
                    onClick = { actions.deleteReading(sheet.userBookId, sheet.readingRecordId) },
                    variant = BookclubButtonVariant.Danger,
                    isLoading = sheet.userBookId in state.product.library.mutatingIds,
                )
                BookclubButton(copy.text("bookCancel", language), actions.dismissSheet, variant = BookclubButtonVariant.Text)
            }
        }
        is ProductSheet.RemoveBook -> {
            SheetColumn {
                Text(copy.text("bookRemoveTitle", language), style = BookclubThemeValues.type.headlineMedium)
                Text(copy.text("bookRemoveBody", language), style = BookclubThemeValues.type.bodyMedium)
                state.product.library.operationErrors[sheet.userBookId]?.let { BookclubNotice(it, true) }
                BookclubButton(
                    copy.text("bookRemoveConfirm", language),
                    onClick = { actions.removeBook(sheet.userBookId) },
                    variant = BookclubButtonVariant.Danger,
                    isLoading = sheet.userBookId in state.product.library.mutatingIds,
                )
                BookclubButton(copy.text("bookCancel", language), actions.dismissSheet, variant = BookclubButtonVariant.Text)
            }
        }
        else -> Unit
    }
}

@Composable
private fun PageSheet(
    entry: LibraryEntry,
    state: BookclubUiState,
    copy: ProductCopy,
    language: ProductLanguage,
    actions: BookclubActions,
) {
    val maximum = entry.pageCount.coerceAtLeast(1)
    var page by remember(entry.id, entry.currentPage) { mutableFloatStateOf(entry.currentPage.toFloat()) }
    val current = page.roundToInt().coerceIn(0, maximum)
    val isSaving = entry.id in state.product.library.mutatingIds
    var readAt by remember(entry.id) { mutableStateOf<PartialDate?>(PartialDate.today()) }
    SheetColumn {
        Column {
            Text(
                copy.text(if (entry.currentRecord == null) "bookStartPrompt" else "bookUpdatePrompt", language),
                style = BookclubThemeValues.type.headlineSmall,
            )
            Text(
                entry.book.title,
                style = BookclubThemeValues.type.labelSmall,
                color = BookclubThemeValues.colors.onSurfaceVariant,
                maxLines = 1,
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom,
        ) {
            Text(current.toString(), modifier = Modifier.testTag("reading.progress.value"), style = BookclubThemeValues.type.displayLarge)
            Text("/ ${entry.pageCount}", style = BookclubThemeValues.type.bodyMedium, color = BookclubThemeValues.colors.onSurfaceVariant)
            Spacer(Modifier.weight(1f))
            BookclubButton(
                label = copy.text("bookFinishAction", language),
                onClick = { actions.updateBookPage(entry.id, entry.pageCount, true, readAt) },
                variant = BookclubButtonVariant.Text,
                size = BookclubButtonSize.Small,
                fullWidth = false,
                enabled = !entry.isFinished && !isSaving,
                modifier = Modifier.heightIn(min = BookclubSpace.minimumTouchTarget),
            )
        }
        Slider(
            value = page,
            onValueChange = { page = it },
            valueRange = 0f..maximum.toFloat(),
            enabled = !isSaving,
            colors = SliderDefaults.colors(
                thumbColor = BookclubThemeValues.colors.tertiary,
                activeTrackColor = BookclubThemeValues.colors.tertiary,
                inactiveTrackColor = BookclubThemeValues.colors.tertiaryTint16,
            ),
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(BookclubSpace.pageJumpGap),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            bookPageJumpOffsets.forEach { jump ->
                BookclubButton(
                    label = if (jump > 0) "+$jump" else jump.toString(),
                    onClick = { page = pageAfterJump(current, jump, maximum).toFloat() },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = BookclubSpace.minimumTouchTarget),
                    variant = BookclubButtonVariant.Ghost,
                    size = BookclubButtonSize.Small,
                    fullWidth = true,
                    enabled = !isSaving,
                    accent = if (jump > 0) {
                        BookclubThemeValues.colors.tertiary
                    } else {
                        BookclubThemeValues.colors.error
                    },
                )
            }
        }
        BookclubPartialDatePicker(
            title = copy.text("bookPageReadDateLabel", language),
            unknownLabel = copy.text("partialDateReadingDateUnknown", language),
            copy = copy,
            language = language,
            identifier = "reading.progress.read-date",
            value = readAt,
            onValueChange = { readAt = it },
            enabled = !isSaving,
        )
        BookclubButton(
            copy.text("bookSavePage", language),
            onClick = { actions.updateBookPage(entry.id, current, !entry.isFinished && current >= entry.pageCount, readAt) },
            modifier = Modifier.testTag("reading.progress.save"),
            enabled = !isSaving,
            isLoading = isSaving,
        )
    }
}

@Composable
internal fun SheetColumn(topInset: Dp? = null, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .imePadding()
            .padding(BookclubSpace.containerMargin)
            .padding(top = topInset?.let { it - BookclubSpace.containerMargin } ?: 0.dp),
        verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackMd),
    ) {
        content()
        Spacer(Modifier.height(BookclubSpace.s2))
    }
}
