package com.bookclub.app.feature.clubs.detail.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.feature.clubs.models.APIClubBook
import com.bookclub.app.feature.clubs.models.APIClubReading
import com.bookclub.app.ui.theme.BookclubIconSize
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

/** One reading in the club history: the book, who read it, tracked pages and a finished mark. */
@Composable
internal fun ClubReadingRow(
    reading: APIClubReading,
    book: APIClubBook?,
    memberName: String?,
    copy: BookclubCopy,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(BookclubSpace.cardPadding),
        horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                book?.book?.title.orEmpty(),
                style = BookclubThemeValues.type.bodyMedium.copy(fontWeight = FontWeight.Medium),
            )
            Text(
                listOfNotNull(
                    memberName?.takeIf(String::isNotBlank),
                    reading.trackedPages?.let {
                        copy.text("clubPages", parameters = mapOf("pages" to it.toString()))
                    },
                ).joinToString(" · "),
                style = BookclubThemeValues.type.labelSmall,
                color = BookclubThemeValues.colors.onSurfaceVariant,
            )
        }
        if (reading.outcome != null) {
            Icon(
                Icons.Outlined.CheckCircle,
                contentDescription = copy.text(when (reading.outcome) { "read" -> "clubReadingRead"; "abandoned", "not_read" -> "clubReadingAbandoned"; "withdrawn" -> "clubReadingWithdrawn"; else -> "clubReadingUnavailable" }),
                tint = BookclubThemeValues.colors.tertiary,
                modifier = Modifier.size(BookclubIconSize.small),
            )
        }
    }
}
