package com.bookclub.app.feature.account

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import com.bookclub.app.core.auth.AuthUser
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.feature.clubs.models.displayName
import com.bookclub.app.ui.components.BookclubAvatar
import com.bookclub.app.ui.components.BookclubIdentityName
import com.bookclub.app.ui.components.bookclubTrailingFade
import com.bookclub.app.ui.theme.BookclubLayout
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

/** Avatar, name, email, and whether the address is confirmed: the screen's heading. */
@Composable
internal fun IdentityHeader(
    user: AuthUser,
    copy: ProductCopy,
    language: ProductLanguage,
) {
    val stackIdentity = LocalDensity.current.fontScale >= BookclubLayout.accessibilityStackFontScale
    if (stackIdentity) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(BookclubSpace.relatedSiblings),
        ) {
            BookclubAvatar(
                name = user.displayName,
                id = user.id.orEmpty(),
                preset = user.avatarPreset,
                size = BookclubSpace.avatarProfile,
            )
            IdentityDetails(user, copy, language)
        }
    } else Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(BookclubSpace.gutter),
        verticalAlignment = Alignment.Top,
    ) {
        BookclubAvatar(
            name = user.displayName,
            id = user.id.orEmpty(),
            preset = user.avatarPreset,
            size = BookclubSpace.avatarProfile,
        )
        IdentityDetails(user, copy, language, Modifier.weight(1f))
    }
}

@Composable
private fun IdentityDetails(
    user: AuthUser,
    copy: ProductCopy,
    language: ProductLanguage,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(BookclubSpace.inlineIconLabel),
    ) {
        BookclubIdentityName(
            name = user.displayName,
            color = BookclubThemeValues.colors.onSurface,
            standardStyle = BookclubThemeValues.type.headlineLarge,
        )
        if (!user.email.isNullOrBlank() && user.email != user.displayName) {
            var overflows by remember(user.email) { mutableStateOf(false) }
            Text(
                user.email,
                onTextLayout = { result -> overflows = result.hasVisualOverflow },
                style = BookclubThemeValues.type.bodyMedium,
                color = BookclubThemeValues.colors.onSurfaceVariant,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Clip,
                modifier = Modifier.fillMaxWidth().then(
                    if (overflows) Modifier.bookclubTrailingFade(BookclubSpace.s3) else Modifier,
                ),
            )
        }
        VerificationBadge(user.emailVerified == true, copy, language)
    }
}
