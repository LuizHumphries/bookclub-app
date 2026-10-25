package com.bookclub.app.feature.clubs.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.clubs.ClubSnapshot
import com.bookclub.app.feature.clubs.invitations.models.memberCount
import com.bookclub.app.feature.clubs.models.displayName
import com.bookclub.app.feature.sharedreading.*
import com.bookclub.app.ui.components.BookclubAvatar
import com.bookclub.app.ui.components.BookclubNotice
import com.bookclub.app.ui.components.BookclubStatusBadge
import com.bookclub.app.ui.theme.BookclubIconSize
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun ClubIdentityHeader(snapshot: ClubSnapshot, copy: ProductCopy, language: ProductLanguage) {
    val club = snapshot.club
    val memberCount = snapshot.memberships.count { it.state == "active" }
    val displayName = club.displayName(copy, language)
    Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
        BookclubAvatar(displayName, if (club.isRestricted) "" else club.id, club.visibleAvatarPreset, BookclubSpace.clubMarkLarge)
        Text(displayName, style = BookclubThemeValues.type.headlineLarge)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
            Icon(
                if (club.state == "open") Icons.Outlined.LockOpen else Icons.Outlined.Lock,
                contentDescription = null,
                modifier = Modifier.size(BookclubIconSize.extraSmall),
            )
            if (club.state == "closed") BookclubStatusBadge(copy.text("clubClosed", language))
            else Text(
                copy.text(if (club.state == "open") "clubOpen" else "clubStateUnavailable", language),
                style = BookclubThemeValues.type.labelSmall,
            )
            Text("·", style = BookclubThemeValues.type.labelSmall)
            Text(memberCount(copy, language, memberCount), style = BookclubThemeValues.type.labelSmall)
        }
        if (club.isRestricted) {
            BookclubNotice(copy.text("clubRestrictedNotice", language), false)
        } else club.visibleDescription?.takeIf(String::isNotBlank)?.let {
            Text(it, modifier = Modifier.padding(top = BookclubSpace.s1), style = BookclubThemeValues.type.bodyMedium, color = BookclubThemeValues.colors.onSurfaceVariant)
        }
    }
}
