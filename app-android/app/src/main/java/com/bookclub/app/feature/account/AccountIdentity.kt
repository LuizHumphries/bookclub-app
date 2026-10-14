package com.bookclub.app.feature.account

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.LineBreak
import com.bookclub.app.core.auth.AuthUser
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.feature.clubs.displayName
import com.bookclub.app.ui.components.BookclubIdentityName
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun AccountIdentity(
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
            Text(
                user.email,
                style = BookclubThemeValues.type.bodyMedium.copy(lineBreak = LineBreak.Paragraph),
                color = BookclubThemeValues.colors.onSurfaceVariant,
            )
        }
        AccountVerificationBadge(user.emailVerified == true, copy, language)
    }
}
