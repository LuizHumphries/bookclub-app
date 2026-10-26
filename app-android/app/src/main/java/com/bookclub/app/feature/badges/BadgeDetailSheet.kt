package com.bookclub.app.feature.badges

import com.bookclub.app.feature.badges.models.*

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.Dp
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.feature.badges.models.BadgeDefinition
import com.bookclub.app.feature.badges.models.BadgeFamilyProgress
import com.bookclub.app.ui.theme.BookclubLayout
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
fun BadgeDetailSheet(
    item: BadgeDefinition,
    familyProgress: BadgeFamilyProgress?,
    copy: ProductCopy,
    language: ProductLanguage,
    onClose: () -> Unit,
) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        BadgeDetailContent(
            item = item,
            familyProgress = familyProgress,
            copy = copy,
            language = language,
            maxHeight = maxHeight,
        )
        com.bookclub.app.ui.components.BookclubIconButton(
            icon = Icons.Outlined.Close,
            contentDescription = copy.text("badgeClose", language),
            onClick = onClose,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = BookclubSpace.s2, end = BookclubSpace.cardPaddingLg)
                .background(BookclubThemeValues.colors.primaryFixed, CircleShape),
            tint = BookclubThemeValues.colors.onSurface,
            shape = CircleShape,
        )
    }
}

@Composable
internal fun BadgeDetailContent(
    item: BadgeDefinition,
    familyProgress: BadgeFamilyProgress?,
    copy: ProductCopy,
    language: ProductLanguage,
    maxHeight: Dp,
) {
    val displayState = item.displayState(familyProgress)
    val medalLabel = badgeAccessibilityLabel(copy, language, item, familyProgress)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = maxHeight * BookclubLayout.sheetMaxHeightFraction)
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .imePadding()
            .padding(
                start = BookclubSpace.cardPaddingLg,
                end = BookclubSpace.cardPaddingLg,
                top = BookclubSpace.cardPaddingLg + BookclubSpace.minimumTouchTarget + BookclubSpace.s1,
                bottom = BookclubSpace.cardPaddingLg,
            ),
        verticalArrangement = Arrangement.spacedBy(BookclubSpace.relatedSiblings),
    ) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            BadgeEntrance(
                item = item,
                familyProgress = familyProgress,
                accessibilityLabel = medalLabel,
                spinActionLabel = copy.text("badgeSpin", language),
            )
        }
        Text(
            badgeTitle(copy, language, item),
            style = BookclubThemeValues.type.headlineSmall,
            color = BookclubThemeValues.colors.onSurface,
        )
        Text(
            displayState.label(copy, language),
            style = BookclubThemeValues.type.labelBold,
            color = if (displayState == BadgeDisplayState.Earned) {
                displayState.color()
            } else {
                BookclubThemeValues.colors.onSurfaceVariant
            },
        )
        Text(
            badgeDescription(copy, language, item),
            style = BookclubThemeValues.type.bodyMedium,
            color = BookclubThemeValues.colors.onSurfaceVariant,
        )
        badgeCriterion(copy, language, item)?.let {
            Text(it, style = BookclubThemeValues.type.bodyMedium, color = BookclubThemeValues.colors.onSurface)
        }
        badgeDetailProgress(copy, language, item, familyProgress)?.let {
            Text(it, style = BookclubThemeValues.type.labelSmall, color = BookclubThemeValues.colors.onSurfaceVariant)
        }
    }
}
