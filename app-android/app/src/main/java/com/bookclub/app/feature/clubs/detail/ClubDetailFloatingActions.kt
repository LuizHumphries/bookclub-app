package com.bookclub.app.feature.clubs.detail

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
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.app.ProductSheet
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.feature.clubs.models.ClubCapabilities
import com.bookclub.app.ui.components.BookclubFloatingActionButton
import com.bookclub.app.ui.theme.BookclubIconSize
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

/** Invite and add-book floating actions, anchored by the caller (bottom end of the page). */
@Composable
internal fun ClubDetailFloatingActions(
    clubId: String,
    capabilities: ClubCapabilities,
    copy: ProductCopy,
    language: ProductLanguage,
    actions: BookclubActions,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(BookclubSpace.containerMargin),
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
    ) {
        if (capabilities.canInvite) {
            BookclubFloatingActionButton(
                onClick = { actions.showSheet(ProductSheet.ClubInvite(clubId)) },
                modifier = Modifier.testTag("club.invite.open"),
                size = BookclubSpace.floatingActionCompact,
                containerColor = BookclubThemeValues.colors.primaryFixed,
                contentColor = BookclubThemeValues.colors.onPrimaryFixedVariant,
            ) {
                Icon(
                    Icons.Outlined.PersonAdd,
                    contentDescription = copy.text("clubInviteAction", language),
                    modifier = Modifier.size(BookclubIconSize.large),
                )
            }
        }
        if (capabilities.canAddBook || capabilities.canAddPastRead) {
            BookclubFloatingActionButton(
                onClick = { actions.showSheet(ProductSheet.ClubBookPicker(clubId)) },
                size = BookclubSpace.floatingActionProminent,
                containerColor = BookclubThemeValues.colors.primary,
                contentColor = BookclubThemeValues.colors.onPrimary,
            ) {
                Icon(
                    Icons.Outlined.Add,
                    contentDescription = copy.text("clubAddBookAction", language),
                    modifier = Modifier.size(BookclubIconSize.floatingAction),
                )
            }
        }
    }
}
