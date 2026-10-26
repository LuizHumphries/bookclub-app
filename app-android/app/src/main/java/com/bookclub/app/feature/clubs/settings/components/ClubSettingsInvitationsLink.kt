package com.bookclub.app.feature.clubs.settings.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import com.bookclub.app.core.copy.BookclubCopy
import androidx.compose.runtime.staticCompositionLocalOf
import com.bookclub.app.feature.clubs.services.ClubService
import com.bookclub.app.feature.clubs.models.APIClub
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.ui.theme.BookclubIconSize
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

/** Row that opens the club's invitations. */
@Composable
internal fun ClubSettingsInvitationsLink(clubID: String, service: ClubService, copy: BookclubCopy, onClubUpdated: (APIClub) -> Unit) {
    val open = LocalClubSettingsInvitations.current
    val onOpen = { open(clubID, service, onClubUpdated) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = BookclubSpace.tapTarget)
            .testTag("club.settings.invitations")
            .clickable(role = Role.Button, onClick = onOpen),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
    ) {
        Icon(
            Icons.Outlined.Email,
            contentDescription = null,
            tint = BookclubThemeValues.colors.primary,
            modifier = Modifier.size(BookclubIconSize.medium),
        )
        Text(
            copy.text("clubInvitationsAction"),
            modifier = Modifier.weight(1f),
            style = BookclubThemeValues.type.headlineSmall,
            color = BookclubThemeValues.colors.onSurface,
        )
        Icon(
            Icons.AutoMirrored.Outlined.KeyboardArrowRight,
            contentDescription = null,
            tint = BookclubThemeValues.colors.onSurfaceVariant,
            modifier = Modifier.size(BookclubIconSize.small),
        )
    }
}

/** Native destination-closure NavigationLink within the Settings sheet's own stack. */
internal val LocalClubSettingsInvitations = staticCompositionLocalOf<(String, ClubService, (APIClub) -> Unit) -> Unit> {
    error("Settings navigation stack was not provided")
}
