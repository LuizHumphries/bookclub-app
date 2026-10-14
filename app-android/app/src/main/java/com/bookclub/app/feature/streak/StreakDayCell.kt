package com.bookclub.app.feature.streak

import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.unit.dp
import com.bookclub.app.app.StreakUiState
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.ui.components.ScaleToFitText
import com.bookclub.app.ui.theme.BookclubFlameTierColor
import com.bookclub.app.ui.theme.BookclubLayout
import com.bookclub.app.ui.theme.BookclubRadius
import com.bookclub.app.ui.theme.BookclubReadingVolumeMarker
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

@Composable
internal fun StreakDayCell(
    date: LocalDate,
    today: LocalDate,
    streak: StreakUiState,
    copy: ProductCopy,
    language: ProductLanguage,
    locale: Locale,
    onSelectDay: ((LocalDate) -> Unit)? = null,
) {
    val isFuture = date.isAfter(today)
    // Future days are not tappable; failed history still lets the reader log a day.
    val select = onSelectDay.takeUnless { isFuture }
    val tappable = select != null
    val hint = copy.text("streakDayLogHint", language)
    val isToday = date == today
    val pages = if (isFuture || streak.hasLoadFailure) 0 else streak.days[date.toString()]?.pagesAdvanced ?: 0
    val marker = BookclubReadingVolumeMarker.forPages(pages)
    val dateLabel = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale).format(date)
    val description = streakDayDescription(dateLabel, isToday, pages, copy, language)
    val cellShape = RoundedCornerShape(BookclubRadius.small)
    // Grows past the 48dp target when the date number scales up with the system font size.
    Box(Modifier.fillMaxWidth().heightIn(min = BookclubSpace.minimumTouchTarget)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = BookclubSpace.minimumTouchTarget)
                .testTag("home.streak.day.$date")
                .then(if (tappable) Modifier.clickable(onClickLabel = hint, role = Role.Button) { select?.invoke(date) } else Modifier)
                .then(
                    if (isToday) Modifier.border(BookclubRadius.ghostBorder, BookclubThemeValues.colors.primary, cellShape)
                    else Modifier,
                )
                .clearAndSetSemantics {
                    contentDescription = description
                    if (tappable) {
                        role = Role.Button
                        onClick(label = hint) { select?.invoke(date); true }
                    }
                },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            // The date number stays visible and separate from the reading-volume marker below it.
            ScaleToFitText(
                date.dayOfMonth.toString(),
                style = BookclubThemeValues.type.labelSmall,
                color = if (isFuture) {
                    BookclubThemeValues.colors.onSurfaceVariant.copy(alpha = BookclubLayout.disabledAlpha)
                } else {
                    BookclubThemeValues.colors.onSurface
                },
                minScale = BookclubFlameTierColor.calendarLabelMinScale,
            )
            // The marker slot is always reserved so a day gaining its marker (data arriving) never
            // grows the cell or its row.
            if (marker != null) {
                Image(
                    painter = painterResource(streakMarkerDrawable(marker, BookclubThemeValues.isDarkTheme)),
                    contentDescription = null,
                    modifier = Modifier.size(BookclubReadingVolumeMarker.SIZE_DP.dp),
                )
            } else {
                Spacer(Modifier.size(BookclubReadingVolumeMarker.SIZE_DP.dp))
            }
        }
        if (marker != null) {
            // The volume level is addressable outside the Column (its clearAndSetSemantics would drop a
            // child's tag): `home.streak.marker.<level>.YYYY-MM-DD`, tagged on iOS the same way.
            Box(
                Modifier
                    .matchParentSize()
                    .testTag("home.streak.marker.${marker.name.lowercase()}.$date")
                    .clearAndSetSemantics { },
            )
            // Marker sibling (the cell clears its own semantics) so flows, like iOS, can tell read
            // days from blank ones by `home.streak.day-mark.YYYY-MM-DD`; it spans the cell so the
            // accessibility tree keeps it.
            Box(
                Modifier
                    .matchParentSize()
                    .testTag("home.streak.day-mark.$date")
                    // Test-only marker: the cell already announces the day, so TalkBack skips this node.
                    .clearAndSetSemantics { },
            )
        }
    }
}
