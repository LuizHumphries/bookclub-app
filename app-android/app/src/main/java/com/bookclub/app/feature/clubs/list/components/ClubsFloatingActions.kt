package com.bookclub.app.feature.clubs.list.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.ui.LocalNavigation
import com.bookclub.app.app.AppRoute
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonSize
import com.bookclub.app.ui.components.BookclubButtonVariant
import com.bookclub.app.ui.components.BookclubFloatingActionButton
import com.bookclub.app.ui.theme.BookclubIconSize
import com.bookclub.app.ui.theme.BookclubLayout
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

/**
 * The two ways into a club, read as one lockup on a single baseline: the tonal pill for a link
 * someone sent you, then the prominent create action. The pill carries the resting floating
 * elevation so it separates from the scrolling list the way the squircle does instead of looking
 * pasted on. Accessibility font scales stack them, because by then the label needs more width
 * than the row can spare.
 */
@Composable
internal fun ClubsFloatingActions(
    copy: BookclubCopy,
    dynamicTypeSize: Float,
    onEnterClub: () -> Unit,
) {
    val navigate = LocalNavigation.current
    val stacked = dynamicTypeSize >= BookclubLayout.accessibilityStackFontScale
    val enterClub = @Composable {
        BookclubButton(
            label = copy.text("clubEnterAction"),
            onClick = onEnterClub,
            variant = BookclubButtonVariant.Tonal,
            size = BookclubButtonSize.Medium,
            fullWidth = false,
            leadingIcon = Icons.Outlined.Link,
            isElevated = true,
            modifier = Modifier.semantics {
                contentDescription = copy.text("clubsEnterAccessibility")
            },
        )
    }
    val createClub = @Composable {
        BookclubFloatingActionButton(
            onClick = { navigate(AppRoute.CreateClub) },
            modifier = Modifier.testTag("club.create.open"),
            size = BookclubSpace.floatingActionProminent,
            containerColor = BookclubThemeValues.colors.primary,
            contentColor = BookclubThemeValues.colors.onPrimary,
        ) {
            Icon(
                Icons.Outlined.Add,
                contentDescription = copy.text("clubsCreateAccessibility"),
                modifier = Modifier.size(BookclubIconSize.floatingAction),
            )
        }
    }
    if (stacked) {
        Column(
            modifier = Modifier,
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
        ) {
            enterClub()
            createClub()
        }
    } else {
        Row(
            modifier = Modifier,
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
        ) {
            enterClub()
            createClub()
        }
    }
}
