package com.bookclub.app.feature.clubs.create.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import com.bookclub.app.feature.clubs.models.shouldAnimateClubRuleChanges
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.ui.components.bookclubSelectable
import com.bookclub.app.ui.theme.BookclubIconSize
import com.bookclub.app.ui.theme.BookclubMotion
import com.bookclub.app.ui.theme.BookclubRadius
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun ClubRuleChoice(
    option: ClubRuleChoiceOption,
    isSelected: Boolean,
    copy: BookclubCopy,
    onSelect: () -> Unit,
) {
    val shape = RoundedCornerShape(BookclubRadius.small)
    val colors = BookclubThemeValues.colors
    val animate = shouldAnimateClubRuleChanges()
    val background by animateColorAsState(
        targetValue = if (isSelected) colors.primaryFixed else colors.surfaceContainerLowest,
        animationSpec = if (animate) tween(BookclubMotion.baseMillis) else snap(),
        label = "club-rule-background",
    )
    val borderColor by animateColorAsState(
        targetValue = if (isSelected) colors.primary else colors.outlineVariant,
        animationSpec = if (animate) tween(BookclubMotion.baseMillis) else snap(),
        label = "club-rule-border",
    )
    val borderWidth by animateDpAsState(
        targetValue = if (isSelected) BookclubRadius.avatarRing else BookclubRadius.hairline,
        animationSpec = if (animate) tween(BookclubMotion.baseMillis) else snap(),
        label = "club-rule-border-width",
    )
    Surface(
        modifier = Modifier.fillMaxWidth()
            .heightIn(min = BookclubSpace.controlHeight)
            .bookclubSelectable(
                selected = isSelected,
                role = Role.RadioButton,
                shape = shape,
                onClick = onSelect,
            ),
        shape = shape,
        color = background,
        border = BorderStroke(borderWidth, borderColor),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(BookclubSpace.stackSm),
            horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                option.label,
                modifier = Modifier.weight(1f),
                style = BookclubThemeValues.type.labelBold,
                color = if (isSelected) colors.onPrimaryFixedVariant else colors.onSurface,
            )
            Icon(
                imageVector = if (isSelected) Icons.Filled.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                contentDescription = null,
                modifier = Modifier.size(BookclubIconSize.medium),
                tint = if (isSelected) colors.onPrimaryFixedVariant else colors.outline,
            )
        }
    }
}
