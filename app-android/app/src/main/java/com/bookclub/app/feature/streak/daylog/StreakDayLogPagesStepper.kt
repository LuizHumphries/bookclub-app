package com.bookclub.app.feature.streak.daylog

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.feature.library.models.LibraryBook
import com.bookclub.app.feature.userbook.models.bookPageJumpOffsets
import com.bookclub.app.ui.components.*
import com.bookclub.app.ui.theme.*
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToLong

@Composable
internal fun StreakDayLogPagesStepper(copy: BookclubCopy, book: LibraryBook, input: MutableState<String>, errorText: String?, enabled: Boolean = true) {
    val colors = BookclubThemeValues.colors
    val bounded = book.pageCount > 0
    val maximum = if (bounded) (book.pageCount.toLong() - book.currentPage.toLong()).coerceAtLeast(1L) else Int.MAX_VALUE.toLong()
    val pages = minOf(input.value.toLongOrNull() ?: 0L, maximum)
    val sliderMaximum = if (bounded) maximum else maxOf(200L, pages)
    fun setPages(value: Long) { input.value = if (value >= 1) value.toString() else "" }
    Row(Modifier.fillMaxWidth().testTag("home.streak.daylog.pages.value"), verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
        Text(NumberFormat.getIntegerInstance(Locale.forLanguageTag(copy.language.tag)).format(pages), style = BookclubThemeValues.type.displayLarge, color = colors.onSurface)
        Text(copy.text("streakDayLogModePagesRead"), style = BookclubThemeValues.type.bodyMedium, color = colors.onSurfaceVariant)
    }
    Slider(value = pages.coerceIn(0L, sliderMaximum).toFloat(),
        onValueChange = { setPages(it.toDouble().roundToLong().coerceIn(0L, sliderMaximum)) },
        valueRange = 0f..sliderMaximum.toFloat(), enabled = enabled,
        modifier = Modifier.testTag("home.streak.daylog.pages.slider").semantics { contentDescription = copy.text("streakDayLogModePagesRead") },
        colors = SliderDefaults.colors(thumbColor = colors.tertiary, activeTrackColor = colors.tertiary, inactiveTrackColor = colors.tertiaryTint16))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(BookclubSpace.pageJumpGap), verticalAlignment = Alignment.CenterVertically) {
        bookPageJumpOffsets.forEach { jump -> BookclubButton(if (jump > 0) "+$jump" else jump.toString(), {
            val delta = jump.toLong()
            val next = when {
                delta > 0 && pages > maximum - delta -> maximum
                delta < 0 && pages < -delta -> 0L
                else -> (pages + delta).coerceIn(0L, maximum)
            }
            setPages(next)
        }, Modifier.weight(1f).heightIn(min = BookclubSpace.minimumTouchTarget), variant = BookclubButtonVariant.Ghost,
            size = BookclubButtonSize.Small, fullWidth = true, enabled = enabled, accent = if (jump > 0) colors.tertiary else colors.error) }
    }
    errorText?.let { BookclubNotice(it, true) }
}
