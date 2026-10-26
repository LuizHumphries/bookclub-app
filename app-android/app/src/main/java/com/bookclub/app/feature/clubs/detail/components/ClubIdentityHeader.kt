package com.bookclub.app.feature.clubs.detail.components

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
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.feature.clubs.models.APIClub
import com.bookclub.app.feature.clubs.models.ClubState
import com.bookclub.app.feature.sharedreading.*
import com.bookclub.app.ui.components.BookclubAvatar
import com.bookclub.app.ui.components.BookclubNotice
import com.bookclub.app.ui.components.BookclubStatusBadge
import com.bookclub.app.ui.theme.BookclubIconSize
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun ClubIdentityHeader(club: APIClub, copy: BookclubCopy, memberCount: Int) {
    val displayName = if (club.isRestricted) copy.text("clubRestrictedFallback") else club.name
    Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
        BookclubAvatar(displayName, club.id, club.avatarPreset.takeUnless { club.isRestricted }, BookclubSpace.clubMarkLarge)
        Text(displayName, style = BookclubThemeValues.type.headlineLarge)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
            Icon(
                if (club.state == ClubState.Open) Icons.Outlined.LockOpen else Icons.Outlined.Lock,
                contentDescription = null,
                modifier = Modifier.size(BookclubIconSize.extraSmall),
            )
            if (club.state == ClubState.Closed) BookclubStatusBadge(copy.text("clubClosed"))
            else Text(
                copy.text(if (club.state == ClubState.Open) "clubOpen" else "clubStateUnavailable"),
                style = BookclubThemeValues.type.labelSmall,
            )
            Text("·", style = BookclubThemeValues.type.labelSmall)
            Text(copy.text("clubMemberCount", if (memberCount == 1) 1 else 2, mapOf("count" to memberCount.toString())), style = BookclubThemeValues.type.labelSmall)
        }
        if (club.isRestricted) {
            BookclubNotice(copy.text("clubRestrictedNotice"), false)
        } else club.description?.takeIf(String::isNotBlank)?.let {
            Text(it, modifier = Modifier.padding(top = BookclubSpace.s1), style = BookclubThemeValues.type.bodyMedium, color = BookclubThemeValues.colors.onSurfaceVariant)
        }
    }
}
