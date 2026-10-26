package com.bookclub.app.feature.badges

import com.bookclub.app.feature.badges.models.*

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.feature.badges.models.BadgeDefinition
import com.bookclub.app.feature.badges.models.BadgeFamilyProgress
import com.bookclub.app.ui.components.bookclubPress
import com.bookclub.app.ui.theme.BookclubBadgeMetric
import com.bookclub.app.ui.theme.BookclubSpace

@Composable
internal fun BadgeTile(
    item: BadgeDefinition,
    familyProgress: BadgeFamilyProgress?,
    copy: ProductCopy,
    language: ProductLanguage,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val label = badgeAccessibilityLabel(copy, language, item, familyProgress)
    Box(
        modifier = modifier
            .heightIn(min = BookclubSpace.minimumTouchTarget)
            .bookclubPress(
                onClickLabel = label,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics {
                contentDescription = label
            }
            .padding(vertical = BookclubSpace.micro),
        contentAlignment = Alignment.Center,
    ) {
        BadgeMedallion(item, size = BookclubBadgeMetric.art, familyProgress = familyProgress)
    }
}
