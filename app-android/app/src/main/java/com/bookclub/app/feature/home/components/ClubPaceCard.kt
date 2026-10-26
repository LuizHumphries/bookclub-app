package com.bookclub.app.feature.home.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.feature.clubs.models.ClubSummary
import com.bookclub.app.feature.home.clubSummary
import com.bookclub.app.ui.components.*
import com.bookclub.app.ui.theme.*

@Composable
internal fun ClubPaceCard(club: ClubSummary, copy: BookclubCopy, onOpen: () -> Unit, onRequestReopen: () -> Unit) {
    val content = HomeClubCardContent.resolve(club)
    val name = if (club.isRestricted) copy.text("clubRestrictedFallback") else club.name
    val press = rememberBookclubPressIndication(RectangleShape, null, null)
    BookclubCard(contentPadding = BookclubSpace.zero, contentSpacing = BookclubSpace.zero) {
        Row(Modifier.fillMaxWidth().clickable(remember { MutableInteractionSource() }, press, role = Role.Button, onClick = onOpen)
            .padding(BookclubSpace.cardPaddingLg), horizontalArrangement = Arrangement.spacedBy(BookclubSpace.gutter), verticalAlignment = Alignment.Top) {
            BookclubAvatar(name, club.id, club.avatarPreset, BookclubSpace.s6)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
                Text(name, style = BookclubThemeValues.type.headlineSmall, color = BookclubThemeValues.colors.onSurface)
                Text(clubSummary(copy, copy.language, club.memberCount, club.bookCount), style = BookclubThemeValues.type.labelSmall, color = BookclubThemeValues.colors.onSurfaceVariant)
                club.description?.trim()?.takeIf { !club.isRestricted && it.isNotEmpty() }?.let {
                    Text(it, style = BookclubThemeValues.type.labelSmall, color = BookclubThemeValues.colors.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
            BookclubChevron(size = BookclubIconSize.small, tint = BookclubThemeValues.colors.outline)
        }
        when (content) {
            is HomeClubCardContent.Closed -> Column(Modifier.fillMaxWidth().padding(horizontal = BookclubSpace.cardPaddingLg).padding(bottom = BookclubSpace.cardPaddingLg), verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackMd)) {
                Row(horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Lock, null, Modifier.size(BookclubIconSize.medium), tint = BookclubThemeValues.colors.primary)
                    Text(copy.text("homeClubClosed"), style = BookclubThemeValues.type.bodyMedium, color = BookclubThemeValues.colors.onSurfaceVariant)
                }
                if (content.canReopen) BookclubButton(copy.text("clubReopenAction"), onRequestReopen, size = BookclubButtonSize.Medium, leadingIcon = Icons.Outlined.LockOpen)
            }
            HomeClubCardContent.NoBook -> Text(copy.text(if (club.bookCount == 0) "clubNoBooksYet" else "clubNoBookYet"),
                modifier = Modifier.fillMaxWidth().heightIn(min = BookclubSpace.tapTarget).clickable(remember { MutableInteractionSource() }, press, role = Role.Button, onClick = onOpen)
                    .padding(horizontal = BookclubSpace.cardPaddingLg).padding(bottom = BookclubSpace.cardPaddingLg),
                style = BookclubThemeValues.type.bodyMedium, color = BookclubThemeValues.colors.onSurfaceVariant)
            HomeClubCardContent.Reading -> club.reading?.let { reading ->
                Row(Modifier.fillMaxWidth().clickable(remember { MutableInteractionSource() }, press, role = Role.Button, onClick = onOpen)
                    .padding(horizontal = BookclubSpace.cardPaddingLg).padding(bottom = BookclubSpace.cardPaddingLg),
                    horizontalArrangement = Arrangement.spacedBy(BookclubSpace.gutter), verticalAlignment = Alignment.Top) {
                    BookclubCover(reading.book.title, reading.book.coverURL, width = BookclubCoverMetric.mediumWidth)
                    Column(Modifier.weight(1f).heightIn(min = BookclubCoverMetric.mediumWidth * BookclubCoverMetric.heightToWidthRatio), verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
                        Text(reading.book.title, style = BookclubThemeValues.type.bodyMedium, color = BookclubThemeValues.colors.onSurface, maxLines = 2)
                        Text(reading.book.author, style = BookclubThemeValues.type.labelSmall, color = BookclubThemeValues.colors.onSurfaceVariant, maxLines = 1)
                        Spacer(Modifier.weight(1f))
                        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
                            Text(if (reading.readerCount == 1) copy.text("clubYouAreReading") else copy.text("clubActiveReaderCount", parameters = mapOf("count" to reading.readerCount.toString())), style = BookclubThemeValues.type.labelSmall, color = BookclubThemeValues.colors.onSurfaceVariant)
                            BookclubProgressBar(reading.fraction.toFloat(), label = copy.text("homePageOf", parameters = mapOf("page" to reading.readerPage.toString(), "total" to reading.targetPage.toString())))
                        }
                    }
                }
            }
        }
    }
}
