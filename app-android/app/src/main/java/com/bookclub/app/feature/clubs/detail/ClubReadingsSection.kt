package com.bookclub.app.feature.clubs.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.clubs.ClubSnapshot
import com.bookclub.app.feature.clubs.models.displayName
import com.bookclub.app.ui.components.BookclubCard
import com.bookclub.app.ui.components.BookclubDivider
import com.bookclub.app.ui.theme.BookclubIconSize
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues
import com.bookclub.app.feature.clubs.detail.models.clubReadingOutcome
import com.bookclub.app.feature.clubs.detail.ClubDetailEmptyRow

@Composable
internal fun ClubReadingsSection(snapshot: ClubSnapshot, copy: ProductCopy, language: ProductLanguage) {
    if (snapshot.readings.isEmpty()) {
        ClubDetailEmptyRow(Icons.Outlined.AutoStories, copy.text("clubNoReadings", language))
        return
    }
    BookclubCard(contentPadding = BookclubSpace.zero, contentSpacing = BookclubSpace.zero) {
        snapshot.readings.forEachIndexed { index, reading ->
            val book = snapshot.books.firstOrNull { it.id == reading.clubBookId }
            val member = snapshot.memberships.firstOrNull { it.id == reading.clubMembershipId }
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
                            member?.user?.displayName(copy, language)?.takeIf(String::isNotBlank),
                            reading.trackedPages?.let {
                                copy.text("clubPages", language, parameters = mapOf("pages" to it.toString()))
                            },
                        ).joinToString(" · "),
                        style = BookclubThemeValues.type.labelSmall,
                        color = BookclubThemeValues.colors.onSurfaceVariant,
                    )
                }
                if (reading.outcome != null) {
                    Icon(
                        Icons.Outlined.CheckCircle,
                        contentDescription = clubReadingOutcome(copy, language, reading),
                        tint = BookclubThemeValues.colors.tertiary,
                        modifier = Modifier.size(BookclubIconSize.small),
                    )
                }
            }
            if (index != snapshot.readings.lastIndex) BookclubDivider()
        }
    }
}
