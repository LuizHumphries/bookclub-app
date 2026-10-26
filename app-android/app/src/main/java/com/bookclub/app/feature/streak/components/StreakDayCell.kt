package com.bookclub.app.feature.streak.components

import com.bookclub.app.feature.streak.*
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
import com.bookclub.app.feature.streak.store.StreakStore
import com.bookclub.app.feature.streak.models.*
import com.bookclub.app.core.copy.BookclubCopy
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
    day: CalendarDay,
    record: ReadingCalendarDay?,
    isToday: Boolean,
    isFuture: Boolean,
    copy: BookclubCopy,
    locale: Locale,
    onSelect: ((CalendarDay) -> Unit)? = null,
) {
    val date = day.localDate()
    val language = copy.language
    val select = onSelect.takeUnless { isFuture }
    val tappable = select != null
    val hint = copy.text("streakDayLogHint")
    val pages = if (isFuture) 0L else record?.pagesAdvanced ?: 0L
    val marker = BookclubReadingVolumeMarker.forPages(pages)
    val dateLabel = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale).format(date)
    val description = streakDayDescription(dateLabel, isToday, pages, copy, language)
    val cellShape = RoundedCornerShape(BookclubRadius.small)
    // Source layout is 44pt; Compose clickable expands its hit bounds to the native 48dp target.
    // The cell can grow when its contents scale with the system font size.
    Box(Modifier.fillMaxWidth().heightIn(min = BookclubSpace.tapTarget)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = BookclubSpace.tapTarget)
                .testTag("home.streak.day.$date")
                .then(if (tappable) Modifier.clickable(onClickLabel = hint, role = Role.Button) { select?.invoke(day) } else Modifier)
                .then(
                    if (isToday) Modifier.border(BookclubRadius.ghostBorder, BookclubThemeValues.colors.primary, cellShape)
                    else Modifier,
                )
                .clearAndSetSemantics {
                    contentDescription = description
                    if (tappable) {
                        role = Role.Button
                        onClick(label = hint) { select?.invoke(day); true }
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
                ReadingVolumeMarkerImage(marker)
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
