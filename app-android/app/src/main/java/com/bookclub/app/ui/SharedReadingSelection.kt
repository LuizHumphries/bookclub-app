package com.bookclub.app.ui

import android.animation.ValueAnimator
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.ClubBook
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonVariant
import com.bookclub.app.ui.components.BookclubCover
import com.bookclub.app.ui.components.BookclubNotice
import com.bookclub.app.ui.components.bookclubPress
import com.bookclub.app.ui.components.bookclubSelectable
import com.bookclub.app.ui.theme.BookclubIconSize
import com.bookclub.app.ui.theme.BookclubCoverMetric
import com.bookclub.app.ui.theme.BookclubMotion
import com.bookclub.app.ui.theme.BookclubRadius
import com.bookclub.app.ui.theme.BookclubSelection
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues
import kotlinx.coroutines.delay
import java.time.ZonedDateTime
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

internal data class SharedReadingDrawPlan(val bookIds: List<String>, val landingIndex: Int) {
    fun bookIdAt(index: Int): String = bookIds[Math.floorMod(index, bookIds.size)]
    val winnerId: String get() = bookIdAt(landingIndex)

    companion object {
        fun create(bookIds: List<String>, winnerId: String): SharedReadingDrawPlan? {
            val index = bookIds.indexOf(winnerId)
            if (index < 0) return null
            return SharedReadingDrawPlan(bookIds, if (bookIds.size == 1) 0 else bookIds.size * 4 + index)
        }
    }
}

internal fun sharedReadingPollCandidates(books: List<ClubBook>): List<ClubBook> =
    books.filter { it.state == "available" }.distinctBy(ClubBook::id).take(4)

@Composable
internal fun SelectionSurface(
    modifier: Modifier = Modifier,
    fill: Color = BookclubThemeValues.colors.surfaceContainerLowest,
    rim: Color = BookclubThemeValues.colors.surfaceContainerLow,
    content: @Composable () -> Unit,
) {
    Surface(modifier = modifier, shape = RoundedCornerShape(BookclubRadius.input), color = rim) {
        Surface(
            modifier = Modifier.padding(BookclubSelection.shellInset),
            shape = RoundedCornerShape(BookclubSelection.innerRadius),
            color = fill,
            content = content,
        )
    }
}

internal enum class SelectionGlyph { Book, Shuffle, Ballot, Arrow, Close, Back, Radio, Check, Minus, Plus }

/** Light vectors share the same 24-unit drawing grid as the native outline glyphs. */
@Composable
internal fun SelectionIcon(glyph: SelectionGlyph, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier.size(BookclubIconSize.extraLarge)) {
        val unit = size.width / BookclubSelection.glyphGrid
        val stroke = BookclubSelection.glyphStroke.toPx() / unit
        withTransform({ scale(unit, unit, Offset.Zero) }) {
            fun line(x1: Float, y1: Float, x2: Float, y2: Float) =
                drawLine(color, Offset(x1, y1), Offset(x2, y2), stroke, StrokeCap.Round)
            when (glyph) {
                SelectionGlyph.Book -> {
                    drawRoundRect(color, Offset(5f, 3f), Size(14f, 18f), CornerRadius(2f), style = Stroke(stroke))
                    line(8f, 3f, 8f, 21f)
                    line(12f, 7f, 16f, 7f)
                }
                SelectionGlyph.Shuffle -> {
                    val paths = listOf(
                        Path().apply { moveTo(3f, 6f); lineTo(6f, 6f); cubicTo(11f, 6f, 13f, 18f, 18f, 18f); lineTo(21f, 18f) },
                        Path().apply { moveTo(3f, 18f); lineTo(6f, 18f); cubicTo(11f, 18f, 13f, 6f, 18f, 6f); lineTo(21f, 6f) },
                    )
                    paths.forEach { drawPath(it, color, style = Stroke(stroke, cap = StrokeCap.Round)) }
                    line(18f, 3f, 21f, 6f); line(21f, 6f, 18f, 9f)
                    line(18f, 15f, 21f, 18f); line(21f, 18f, 18f, 21f)
                }
                SelectionGlyph.Ballot -> {
                    drawRoundRect(color, Offset(4f, 10f), Size(16f, 11f), CornerRadius(2f), style = Stroke(stroke))
                    drawRoundRect(color, Offset(9f, 3f), Size(6f, 10f), CornerRadius(1f), style = Stroke(stroke))
                    line(7f, 14f, 17f, 14f)
                }
                SelectionGlyph.Arrow -> {
                    line(6f, 18f, 18f, 6f); line(8f, 6f, 18f, 6f); line(18f, 6f, 18f, 16f)
                }
                SelectionGlyph.Close -> { line(6f, 6f, 18f, 18f); line(18f, 6f, 6f, 18f) }
                SelectionGlyph.Back -> { line(15f, 5f, 8f, 12f); line(8f, 12f, 15f, 19f) }
                SelectionGlyph.Radio -> drawCircle(color, 9f, Offset(12f, 12f), style = Stroke(stroke))
                SelectionGlyph.Check -> {
                    drawCircle(color, 9f, Offset(12f, 12f), style = Stroke(stroke))
                    line(8f, 12f, 11f, 15f); line(11f, 15f, 16f, 9f)
                }
                SelectionGlyph.Minus -> line(6f, 12f, 18f, 12f)
                SelectionGlyph.Plus -> { line(6f, 12f, 18f, 12f); line(12f, 6f, 12f, 18f) }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SharedReadingSelectionSheet(
    copy: ProductCopy,
    language: ProductLanguage,
    isMutating: Boolean,
    onDismiss: () -> Unit,
    onBack: (() -> Unit)? = null,
    footer: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
        confirmValueChange = { !isMutating },
    )
    ModalBottomSheet(
        onDismissRequest = { if (!isMutating) onDismiss() },
        sheetState = sheetState,
        containerColor = BookclubThemeValues.colors.surface,
        shape = RoundedCornerShape(topStart = BookclubRadius.input, topEnd = BookclubRadius.input),
    ) {
        Column(Modifier.fillMaxHeight(BookclubSelection.sheetHeightFraction)) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = BookclubSpace.containerMargin),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                val label = copy.text(if (onBack == null) "closeAction" else "backAction", language)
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

@Composable
internal fun SharedReadingSetupDialog(
    books: List<ClubBook>,
    defaultDuration: Int,
    isMutating: Boolean,
    copy: ProductCopy,
    language: ProductLanguage,
    initialRandomSelection: Boolean = false,
    error: String? = null,
    onConfirm: (ClubBook, String?, Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    var selectedBook by remember { mutableStateOf<ClubBook?>(null) }
    var isScheduling by remember { mutableStateOf(false) }
    var startsNow by remember { mutableStateOf(true) }
    var scheduledStart by remember { mutableStateOf(ZonedDateTime.now().plusHours(1)) }
    var duration by remember { mutableStateOf(defaultDuration.coerceIn(1, 365)) }

    SharedReadingSelectionSheet(
        copy = copy, language = language, isMutating = isMutating, onDismiss = onDismiss,
        onBack = if (isScheduling) ({ isScheduling = false }) else null,
        footer = if (isScheduling) ({
            BookclubButton(
                copy.text("sharedReadingStart", language),
                enabled = selectedBook != null && !isMutating,
                isLoading = isMutating,
                onClick = {
                    selectedBook?.let { onConfirm(it, if (startsNow) null else scheduledStart.toInstant().toString(), duration) }
                },
            )
        }) else null,
    ) {
        if (isScheduling) {
            Text(copy.text("sharedReadingSetPace", language), style = BookclubThemeValues.type.headlineLarge, modifier = Modifier.semantics { heading() })
            selectedBook?.let { SharedReadingBookOption(it) }
            if (error != null) BookclubNotice(error, true)
            Text(copy.text("sharedReadingTimingSection", language), style = BookclubThemeValues.type.headlineSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
                BookclubButton(
                    copy.text("sharedReadingStartNow", language), onClick = { startsNow = true },
                    variant = if (startsNow) BookclubButtonVariant.Tonal else BookclubButtonVariant.Text,
                    modifier = Modifier.weight(1f), enabled = !isMutating,
                )
                BookclubButton(
                    copy.text("sharedReadingSchedule", language), onClick = { startsNow = false },
                    variant = if (!startsNow) BookclubButtonVariant.Tonal else BookclubButtonVariant.Text,
                    modifier = Modifier.weight(1f), enabled = !isMutating,
                )
            }
            if (!startsNow) {
                BookclubButton(
                    copy.text("sharedReadingScheduledFor", language, parameters = mapOf("date" to formatSharedDate(scheduledStart.toInstant().toString(), language))),
                    onClick = { showDateTimePicker(context, scheduledStart) { scheduledStart = it } },
                    variant = BookclubButtonVariant.Tonal, enabled = !isMutating,
                )
            }
            SharedReadingDurationPicker(duration, copy, language, enabled = !isMutating) { duration = it }
        } else if (initialRandomSelection) {
            SharedReadingRandomDraw(books, copy, language, previousWinner = selectedBook) { book -> selectedBook = book; isScheduling = true }
        } else {
            SharedReadingManualPicker(books, selectedBook?.id, copy, language) { book -> selectedBook = book; isScheduling = true }
        }
    }
}

@Composable
internal fun SharedReadingManualPicker(
    books: List<ClubBook>, selectedBookId: String?, copy: ProductCopy, language: ProductLanguage,
    onChoose: (ClubBook) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackMd)) {
        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
            Text(copy.text("sharedReadingManualTitle", language), style = BookclubThemeValues.type.headlineLarge, modifier = Modifier.semantics { heading() })
            Text(copy.text("sharedReadingManualBody", language), style = BookclubThemeValues.type.bodyMedium, color = BookclubThemeValues.colors.onSurfaceVariant)
        }
        if (books.isEmpty()) BookclubNotice(copy.text("sharedReadingNoEligibleBooks", language), false)
        Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
            books.forEach { book -> SharedReadingBookOption(book, book.id == selectedBookId) { onChoose(book) } }
        }
    }
}

@Composable
internal fun SharedReadingBookOption(book: ClubBook, isSelected: Boolean? = null, onClick: (() -> Unit)? = null) {
    val colors = BookclubThemeValues.colors
    val interaction = if (onClick == null) Modifier else Modifier.bookclubSelectable(
        selected = isSelected == true, role = Role.RadioButton,
        shape = RoundedCornerShape(BookclubRadius.input), onClick = onClick,
    )
    SelectionSurface(
        modifier = Modifier.fillMaxWidth().then(interaction),
        rim = if (isSelected == true) colors.primaryFixed else colors.surfaceContainerLow,
    ) {
        Row(
            Modifier.fillMaxWidth().padding(BookclubSpace.gutter),
            horizontalArrangement = Arrangement.spacedBy(BookclubSpace.gutter), verticalAlignment = Alignment.CenterVertically,
        ) {
            BookclubCover(book.book.title, book.book.normalizedCoverUrl, width = BookclubCoverMetric.smallWidth)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(BookclubSpace.micro)) {
                Text(book.book.title, style = BookclubThemeValues.type.headlineSmall)
                Text(book.book.authors.joinToString(", "), style = BookclubThemeValues.type.labelSmall, color = colors.onSurfaceVariant)
            }
            if (isSelected != null) SelectionIcon(if (isSelected) SelectionGlyph.Check else SelectionGlyph.Radio, if (isSelected) colors.primary else colors.outlineVariant)
        }
    }
}

@Composable
internal fun SharedReadingRandomDraw(books: List<ClubBook>, copy: ProductCopy, language: ProductLanguage, previousWinner: ClubBook? = null, onChoose: (ClubBook) -> Unit) {
    val drawBooks = remember { books }
    var drawAttempt by remember { mutableIntStateOf(0) }
    val plan = remember(drawAttempt) {
        val chosen = previousWinner?.takeIf { drawAttempt == 0 } ?: drawBooks.randomOrNull()
        chosen?.let { SharedReadingDrawPlan.create(drawBooks.map(ClubBook::id), it.id) }
    }
    val position = remember { Animatable(if (previousWinner == null) 0f else plan?.landingIndex?.toFloat() ?: 0f) }
    var revealed by remember { mutableStateOf(previousWinner != null) }
    val allowsMotion = ValueAnimator.areAnimatorsEnabled()
    val winner = drawBooks.firstOrNull { it.id == plan?.winnerId }
    LaunchedEffect(drawAttempt, allowsMotion) {
        if (plan == null || revealed) return@LaunchedEffect
        position.snapTo(0f)
        if (allowsMotion && drawBooks.size > 1) {
            delay(BookclubMotion.drawEntranceMillis.toLong())
            position.animateTo(plan.landingIndex.toFloat(), tween(BookclubMotion.drawMillis, easing = BookclubMotion.drawEasing))
        } else {
            position.snapTo(plan.landingIndex.toFloat())
        }
        revealed = true
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackMd)) {
        Text(copy.text("sharedReadingDrawTitle", language), style = BookclubThemeValues.type.headlineLarge, textAlign = TextAlign.Center, modifier = Modifier.semantics { heading() })
        if (plan == null) {
            BookclubNotice(copy.text("sharedReadingNoEligibleBooks", language), false)
        } else {
            SharedReadingDrawStage(drawBooks, plan, { position.value }, revealed, allowsMotion)
            Text(
                copy.text(if (revealed) "sharedReadingDrawWinner" else "sharedReadingDrawing", language),
                style = BookclubThemeValues.type.headlineMedium, textAlign = TextAlign.Center,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
            if (revealed && winner != null) {
                Text(winner.book.title, style = BookclubThemeValues.type.headlineSmall, color = BookclubThemeValues.colors.primary, textAlign = TextAlign.Center)
                Text(winner.book.authors.joinToString(", "), style = BookclubThemeValues.type.bodyMedium, color = BookclubThemeValues.colors.onSurfaceVariant, textAlign = TextAlign.Center)
                BookclubButton(copy.text("sharedReadingUseBook", language), onClick = { onChoose(winner) })
                BookclubButton(
                    copy.text("sharedReadingReroll", language),
                    variant = BookclubButtonVariant.Text,
                    onClick = {
                        if (revealed) {
                            revealed = false
                            drawAttempt += 1
                        }
                    },
                )
            }
        }
    }
}

@Composable
internal fun SharedReadingDrawStage(
    books: List<ClubBook>, plan: SharedReadingDrawPlan, position: () -> Float, revealed: Boolean, allowsMotion: Boolean = true,
) {
    val celebration by animateFloatAsState(if (revealed) 1f else 0f, tween(BookclubMotion.burstMillis, easing = BookclubMotion.burstEasing), label = "draw-celebration")
    val density = LocalDensity.current
    val radius = with(density) { BookclubSelection.sparkRadius.toPx() }
    SelectionSurface {
        BoxWithConstraints(Modifier.fillMaxWidth().height(BookclubSelection.carouselHeight).clipToBounds()) {
            val center = with(density) { (maxWidth - BookclubCoverMetric.largeWidth).toPx() / 2 }
            val stride = with(density) { (BookclubCoverMetric.largeWidth + BookclubSelection.carouselSpacing).toPx() }
            Row(
                Modifier.align(Alignment.CenterStart).wrapContentWidth(Alignment.Start, unbounded = true)
                    .graphicsLayer { translationX = center - position() * stride },
                horizontalArrangement = Arrangement.spacedBy(BookclubSelection.carouselSpacing),
            ) {
                repeat(if (books.size == 1) 1 else plan.landingIndex + 3) { index ->
                    val book = books.first { it.id == plan.bookIdAt(index) }
                    BookclubCover(
                        book.book.title, book.book.normalizedCoverUrl, width = BookclubCoverMetric.largeWidth,
                        modifier = Modifier.graphicsLayer {
                            val scale = if (index == plan.landingIndex) BookclubSelection.carouselScale + (1 - BookclubSelection.carouselScale) * celebration else BookclubSelection.carouselScale
                            scaleX = scale; scaleY = scale
                            alpha = if (index == plan.landingIndex) 1f else 1 - (1 - BookclubSelection.quietOpacity) * celebration
                        },
                    )
                }
            }
            if (allowsMotion) repeat(BookclubSelection.sparkCount) { index ->
                val angle = index * PI * 2 / BookclubSelection.sparkCount
                Box(
                    Modifier.align(Alignment.Center).width(BookclubSelection.sparkSize / 2).height(BookclubSelection.sparkSize)
                        .graphicsLayer {
                            translationX = cos(angle).toFloat() * radius * celebration
                            translationY = sin(angle).toFloat() * radius * celebration
                            rotationZ = index * BookclubSelection.sparkRotation * celebration
                            alpha = celebration
                        }
                        .background(if (index % 2 == 0) BookclubThemeValues.colors.primary else BookclubThemeValues.accents.amber.ink, CircleShape),
                )
            }
        }
    }
}

@Composable
internal fun SharedReadingDurationPicker(
    value: Int, copy: ProductCopy, language: ProductLanguage, enabled: Boolean = true, onValueChange: (Int) -> Unit,
) {
    val largeText = LocalDensity.current.fontScale >= BookclubSelection.largeTextScale
    val presets = listOf(14 to "sharedReadingPaceQuick", 30 to "sharedReadingPaceSteady", 60 to "sharedReadingPaceLeisurely")
    Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.gutter)) {
        Text(copy.text("sharedReadingRoundDuration", language), style = BookclubThemeValues.type.headlineSmall)
        if (largeText) {
            Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
                presets.forEach { (days, title) -> DurationPreset(days, copy.text(title, language), value == days, copy, language, enabled = enabled, onClick = { onValueChange(days) }) }
            }
        } else {
            Row(Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
                presets.forEach { (days, title) -> DurationPreset(days, copy.text(title, language), value == days, copy, language, Modifier.weight(1f), enabled) { onValueChange(days) } }
            }
        }
        SelectionSurface {
            Row(Modifier.fillMaxWidth().padding(BookclubSpace.gutter), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(BookclubSpace.micro)) {
                    Text(copy.text("sharedReadingCustomDuration", language), style = BookclubThemeValues.type.labelSmall, color = BookclubThemeValues.colors.onSurfaceVariant)
                    Text(copy.text("sharedReadingDays", language, parameters = mapOf("days" to value.toString())), style = BookclubThemeValues.type.labelBold)
                }
                listOf(-1, 1).forEach { delta ->
                    val next = (value + delta).coerceIn(1, 365)
                    val label = copy.text("sharedReadingDays", language, parameters = mapOf("days" to next.toString()))
                    Box(
                        Modifier.size(BookclubSpace.minimumTouchTarget).semantics { contentDescription = label }
                            .bookclubPress(enabled = enabled && next != value, shape = CircleShape) { onValueChange(next) },
                        contentAlignment = Alignment.Center,
                    ) { SelectionIcon(if (delta < 0) SelectionGlyph.Minus else SelectionGlyph.Plus, BookclubThemeValues.colors.primary) }
                }
            }
        }
    }
}

@Composable
private fun DurationPreset(
    days: Int, title: String, isSelected: Boolean, copy: ProductCopy, language: ProductLanguage,
    modifier: Modifier = Modifier, enabled: Boolean, onClick: () -> Unit,
) {
    val colors = BookclubThemeValues.colors
    val ink = if (isSelected) colors.onPrimaryFixedVariant else colors.onSurface
    val label = copy.text("sharedReadingDays", language, parameters = mapOf("days" to days.toString()))
    SelectionSurface(
        modifier.fillMaxWidth().semantics { contentDescription = "$label, $title" }
            .bookclubSelectable(isSelected, enabled, Role.RadioButton, RoundedCornerShape(BookclubRadius.input), onClick),
        fill = if (isSelected) colors.primaryFixed else colors.surfaceContainerLowest,
        rim = if (isSelected) colors.primaryTint10 else colors.surfaceContainerLow,
    ) {
        Column(Modifier.fillMaxWidth().padding(BookclubSpace.stackSm), verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
            Row(horizontalArrangement = Arrangement.spacedBy(BookclubSpace.micro), verticalAlignment = Alignment.Bottom) {
                Text(days.toString(), style = BookclubThemeValues.type.headlineLarge, color = ink)
                Text(copy.text("sharedReadingDaysUnit", language), style = BookclubThemeValues.type.labelSmall, color = ink)
            }
            Canvas(Modifier.fillMaxWidth().height(BookclubSelection.calendarHeight)) {
                val columns = BookclubSelection.calendarColumns
                val rows = BookclubSelection.calendarRows
                val gap = BookclubSelection.calendarGap.toPx()
                val width = (size.width - (columns - 1) * gap) / columns
                val height = (size.height - (rows - 1) * gap) / rows
                val filledRows = if (days == 14) 1 else if (days == 30) 2 else 4
                repeat(rows) { row -> repeat(columns) { col ->
                    drawRoundRect(colors.primary.copy(alpha = if (row < filledRows) 1f else BookclubSelection.quietOpacity), Offset(col * (width + gap), row * (height + gap)), Size(width, height), CornerRadius(BookclubSelection.calendarDotRadius.toPx()))
                } }
            }
            Text(title, style = BookclubThemeValues.type.labelSmall, color = ink, minLines = 2)
            SelectionIcon(if (isSelected) SelectionGlyph.Check else SelectionGlyph.Radio, ink, Modifier.size(BookclubIconSize.medium))
        }
    }
}
