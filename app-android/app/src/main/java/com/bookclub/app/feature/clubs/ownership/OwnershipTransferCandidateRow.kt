package com.bookclub.app.feature.clubs.ownership

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.clubs.ClubMembership
import com.bookclub.app.feature.clubs.models.displayName
import com.bookclub.app.feature.clubs.invitations.models.transferRole
import com.bookclub.app.feature.clubs.invitations.models.transferState
import com.bookclub.app.ui.components.BookclubAvatar
import com.bookclub.app.ui.components.bookclubPress
import com.bookclub.app.ui.theme.BookclubIconSize
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun OwnershipTransferCandidateRow(
    membership: ClubMembership,
    selected: Boolean,
    previewing: Boolean,
    copy: ProductCopy,
    language: ProductLanguage,
    pressInteractionSource: MutableInteractionSource,
    onSelect: () -> Unit,
) {
    val name = membership.user?.displayName(copy, language) ?: copy.text("clubMemberFallback", language)
    Row(
        modifier = Modifier.fillMaxWidth().bookclubPress(
            role = Role.Button,
            interactionSource = pressInteractionSource,
            showIndication = false,
            onClick = onSelect,
        )
            .padding(horizontal = BookclubSpace.cardPadding, vertical = BookclubSpace.stackSm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(BookclubSpace.gutter),
    ) {
        BookclubAvatar(name, if (membership.user?.isRestricted == true) "" else membership.user?.id.orEmpty(), membership.user?.visibleAvatarPreset, size = BookclubSpace.avatarDefault)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
            Text(name, style = BookclubThemeValues.type.bodyLarge)
            Text(
                "${transferRole(copy, language, membership.role)} · ${transferState(copy, language, membership.state)}",
                style = BookclubThemeValues.type.labelSmall,
                color = BookclubThemeValues.colors.onSurfaceVariant,
            )
        }
        if (previewing) CircularProgressIndicator(Modifier.size(BookclubIconSize.large), color = BookclubThemeValues.colors.primary)
        else Icon(
            if (selected) Icons.Filled.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
            contentDescription = null,
            modifier = Modifier.size(BookclubIconSize.medium),
            tint = if (selected) BookclubThemeValues.colors.primary else BookclubThemeValues.colors.onSurfaceVariant,
        )
    }
}
