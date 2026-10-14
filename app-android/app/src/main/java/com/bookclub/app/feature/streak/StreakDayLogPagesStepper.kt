package com.bookclub.app.feature.streak

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.library.LibraryEntry
import com.bookclub.app.feature.userbook.models.bookPageJumpOffsets
import com.bookclub.app.feature.userbook.models.pageAfterJump
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonSize
import com.bookclub.app.ui.components.BookclubButtonVariant
import com.bookclub.app.ui.components.BookclubNotice
import com.bookclub.app.ui.components.BookclubNoticeTone
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues
import kotlin.math.roundToInt

/** Pages-read value, slider, jump buttons and validation error for the selected book. */
@Composable
internal fun StreakDayLogPagesStepper(
    selected: LibraryEntry,
    input: String,
    validation: StreakDayLogValidation,
    enabled: Boolean,
    copy: ProductCopy,
    language: ProductLanguage,
    onInputChange: (String) -> Unit,
) {
    val colors = BookclubThemeValues.colors
    // An unknown total is unbounded: jumps keep going and the slider grows with the value.
    val isBounded = selected.pageCount > 0
    val maximum = if (isBounded) (selected.pageCount - selected.currentPage).coerceAtLeast(1) else Int.MAX_VALUE
    val pages = (input.toIntOrNull() ?: 0).coerceIn(0, maximum)
    val sliderMaximum = if (isBounded) maximum else maxOf(200, pages)
    val setPages = { value: Int -> onInputChange(if (value >= 1) value.toString() else "") }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home.streak.daylog.pages.value"),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(BookclubSpace.s1),
    ) {
        Text(pages.toString(), style = BookclubThemeValues.type.displayLarge, color = colors.onSurface)
        Text(
            copy.text("streakDayLogModePagesRead", language),
            style = BookclubThemeValues.type.bodyMedium,
            color = colors.onSurfaceVariant,
        )
    }
    Slider(
        value = pages.toFloat(),
        onValueChange = { setPages(it.roundToInt()) },
        valueRange = 0f..sliderMaximum.toFloat(),
        enabled = enabled,
        modifier = Modifier
            .testTag("home.streak.daylog.pages.slider")
            .semantics { contentDescription = copy.text("streakDayLogModePagesRead", language) },
        colors = SliderDefaults.colors(
            thumbColor = colors.tertiary,
            activeTrackColor = colors.tertiary,
            inactiveTrackColor = colors.tertiaryTint16,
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
                onClick = { setPages(pageAfterJump(pages, jump, maximum)) },
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = BookclubSpace.minimumTouchTarget),
                variant = BookclubButtonVariant.Ghost,
                size = BookclubButtonSize.Small,
                fullWidth = true,
                enabled = enabled,
                accent = if (jump > 0) colors.tertiary else colors.error,
            )
        }
    }
    streakDayErrorText(validation, selected.currentPage, copy, language)?.let {
        BookclubNotice(text = it, tone = BookclubNoticeTone.Error)
    }
}
