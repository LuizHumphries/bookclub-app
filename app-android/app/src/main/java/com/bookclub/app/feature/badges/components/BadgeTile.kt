package com.bookclub.app.feature.badges.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.feature.badges.badgeAccessibilityLabel
import com.bookclub.app.feature.badges.models.*
import com.bookclub.app.ui.LocalProductCopy
import com.bookclub.app.ui.components.rememberBookclubPressIndication
import com.bookclub.app.ui.theme.*

@Composable
internal fun BookclubAchievementTile(item: BadgeDefinition, familyProgress: BadgeFamilyProgress?, copy: BookclubCopy,
    focusOnAppear: Boolean, onTap: () -> Unit, modifier: Modifier = Modifier) {
    val label = badgeAccessibilityLabel(LocalProductCopy.current, copy.language, item, familyProgress)
    val requester = remember { FocusRequester() }
    LaunchedEffect(focusOnAppear) { if (focusOnAppear) { withFrameNanos {}; requester.requestFocus() } }
    Box(modifier.heightIn(min = BookclubSpace.tapTarget).focusRequester(requester).testTag("badges.tile.${item.id}")
        .clickable(remember { MutableInteractionSource() }, rememberBookclubPressIndication(RectangleShape, null, null), role = Role.Button, onClick = onTap)
        .semantics(mergeDescendants = true) { contentDescription = label }, contentAlignment = Alignment.Center) {
        BookclubAchievementMedallion(item, copy, BookclubBadgeMetric.art, familyProgress)
    }
}
