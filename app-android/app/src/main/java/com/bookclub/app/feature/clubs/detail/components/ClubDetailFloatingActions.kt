package com.bookclub.app.feature.clubs.detail.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.feature.clubs.detail.models.ClubDetailSurfaceCapabilities
import com.bookclub.app.ui.components.BookclubFloatingActionButton
import com.bookclub.app.ui.theme.BookclubIconSize
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

/** Invite and add-book floating actions, anchored by the caller (bottom end of the page). */
@Composable
internal fun ClubDetailFloatingActions(
    copy: BookclubCopy, capabilities: ClubDetailSurfaceCapabilities, onInvite: () -> Unit, onAddBook: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(end = BookclubSpace.containerMargin, top = BookclubSpace.gutter, bottom = BookclubSpace.stackSm),
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
    ) {
        if (capabilities.canInvite) {
            BookclubFloatingActionButton(
                onClick = onInvite,
                enabled = capabilities.allowsMutation(capabilities.canInvite),
                modifier = Modifier.testTag("club.invite.open"),
                size = BookclubSpace.floatingActionCompact,
                containerColor = BookclubThemeValues.colors.primaryFixed,
                contentColor = BookclubThemeValues.colors.onPrimaryFixedVariant,
            ) {
                Icon(
                    Icons.Outlined.PersonAdd,
                    contentDescription = copy.text("clubInviteAction"),
                    modifier = Modifier.size(BookclubIconSize.large),
                )
            }
        }
        if (capabilities.canAddClubBook || capabilities.canAddPastRead) {
            BookclubFloatingActionButton(
                onClick = onAddBook,
                enabled = capabilities.allowsMutation(capabilities.canAddClubBook || capabilities.canAddPastRead),
                size = BookclubSpace.floatingActionProminent,
                containerColor = BookclubThemeValues.colors.primary,
                contentColor = BookclubThemeValues.colors.onPrimary,
            ) {
                Icon(
                    Icons.Outlined.Add,
                    contentDescription = copy.text("clubAddBookAction"),
                    modifier = Modifier.size(BookclubIconSize.floatingAction),
                )
            }
        }
    }
}
