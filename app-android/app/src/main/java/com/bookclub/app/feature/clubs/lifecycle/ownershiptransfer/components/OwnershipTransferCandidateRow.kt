package com.bookclub.app.feature.clubs.lifecycle.ownershiptransfer.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import com.bookclub.app.core.copy.*
import com.bookclub.app.feature.clubs.lifecycle.ownershiptransfer.models.*
import com.bookclub.app.feature.clubs.services.contract.OwnershipTransferPolicy
import com.bookclub.app.ui.components.*
import com.bookclub.app.ui.theme.*

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.semantics.*

@Composable
internal fun OwnershipTransferCandidateRow(candidate: OwnershipTransferCandidate, copy: BookclubCopy, isSelected: Boolean,
    eligibility: Boolean?, isPreviewing: Boolean, isEnabled: Boolean, select: () -> Unit) {
    val name = candidate.user?.let { if (it.isRestricted) copy.text("clubMemberRestrictedFallback") else it.name } ?: copy.text("clubMemberFallback")
    val source = remember { MutableInteractionSource() }
    Row(Modifier.fillMaxWidth().clickable(enabled = isEnabled, interactionSource = source,
        indication = rememberBookclubPressIndication(RectangleShape, restingShadow = null, pressShadow = null), onClick = select)
        .padding(horizontal = BookclubSpace.cardPadding, vertical = BookclubSpace.stackSm)
        .clearAndSetSemantics { contentDescription = copy.clubTransferAccessibility(name, candidate.role, candidate.state, eligibility)
            role = Role.Button; selected = isSelected; if (isEnabled) onClick { select(); true } else disabled() },
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(BookclubSpace.gutter)) {
        BookclubAvatar(name, candidate.user?.avatarID.orEmpty(), candidate.user?.avatarPreset.takeUnless { candidate.user?.isRestricted == true }, BookclubSpace.tapTarget)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
            Text(name, style = BookclubThemeValues.type.bodyLarge, maxLines = 2)
            Row(horizontalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
                Text(copy.clubTransferRole(candidate.role), style = BookclubThemeValues.type.labelSmall, color = BookclubThemeValues.colors.onSurfaceVariant)
                Text(copy.clubTransferState(candidate.state), style = BookclubThemeValues.type.labelSmall, color = BookclubThemeValues.colors.onSurfaceVariant)
            }
        }
        if (isPreviewing) CircularProgressIndicator(Modifier.size(BookclubIconSize.medium), color = BookclubThemeValues.colors.primary)
        else Icon(if (isSelected) Icons.Filled.CheckCircle else Icons.Outlined.RadioButtonUnchecked, null,
            Modifier.size(BookclubIconSize.medium), tint = if (isSelected) BookclubThemeValues.colors.primary else BookclubThemeValues.colors.onSurfaceVariant)
    }
}
