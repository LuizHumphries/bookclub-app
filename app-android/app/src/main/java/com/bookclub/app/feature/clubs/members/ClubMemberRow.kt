package com.bookclub.app.feature.clubs.members

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.clubs.ClubMembership
import com.bookclub.app.feature.clubs.detail.models.membershipRole
import com.bookclub.app.feature.clubs.models.displayName
import com.bookclub.app.ui.components.BookclubAvatar
import com.bookclub.app.ui.components.BookclubStatusBadge
import com.bookclub.app.ui.components.BookclubStatusBadgeTone
import com.bookclub.app.ui.components.bookclubPress
import com.bookclub.app.ui.theme.BookclubIconSize
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

/** One roster row: avatar, name, blocked state and role badge; selectable when it has actions or can be reported. */
@Composable
internal fun ClubMemberRow(
    membership: ClubMembership,
    copy: ProductCopy,
    language: ProductLanguage,
    isManageable: Boolean,
    canReport: Boolean,
    pressInteractionSource: MutableInteractionSource,
    onSelect: () -> Unit,
) {
    val name = membership.user?.displayName(copy, language) ?: copy.text("clubMemberFallback", language)
    val hasActions = isManageable && membership.availableActions.orEmpty().any {
        it in setOf("promote", "demote", "block", "unblock", "remove")
    }
    val isSelectable = hasActions || canReport
    Row(
        modifier = Modifier.fillMaxWidth().then(
            if (isSelectable) {
                Modifier.bookclubPress(
                    role = Role.Button,
                    interactionSource = pressInteractionSource,
                    showIndication = false,
                    onClick = onSelect,
                )
            } else Modifier
        ).heightIn(min = BookclubSpace.s6 + BookclubSpace.stackSm).padding(
            horizontal = BookclubSpace.cardPaddingLg,
            vertical = BookclubSpace.stackSm,
        ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(BookclubSpace.gutter),
    ) {
        BookclubAvatar(name, null, membership.user?.visibleImage, size = BookclubSpace.avatarDefault)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
            Text(
                name,
                style = BookclubThemeValues.type.bodyMedium.copy(fontWeight = FontWeight.Medium),
            )
            if (membership.state != "active") {
                Text(
                    copy.text("clubMemberBlocked", language),
                    style = BookclubThemeValues.type.labelSmall,
                    color = BookclubThemeValues.colors.onSurfaceVariant,
                )
            }
        }
        BookclubStatusBadge(
            membershipRole(copy, language, membership.role),
            tone = BookclubStatusBadgeTone.Primary,
        )
        if (isSelectable) {
            Icon(
                Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                contentDescription = null,
                modifier = Modifier.size(BookclubIconSize.extraSmall),
                tint = BookclubThemeValues.colors.outline,
            )
        }
    }
}
