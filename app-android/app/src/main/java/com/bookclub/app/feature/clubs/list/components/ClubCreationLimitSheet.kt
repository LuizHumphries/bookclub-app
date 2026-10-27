package com.bookclub.app.feature.clubs.list.components

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.ui.LocalDismiss
import com.bookclub.app.core.copy.clubLimitSheetBody
import com.bookclub.app.core.entitlements.models.AccountCapacityLimits
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonSize
import com.bookclub.app.ui.components.BookclubButtonVariant
import com.bookclub.app.ui.components.BookclubPage
import com.bookclub.app.ui.theme.BookclubPageFlow
import com.bookclub.app.ui.theme.BookclubThemeValues
import com.bookclub.app.ui.theme.PageBackdrop

@Composable
internal fun ClubCreationLimitSheet(
    copy: BookclubCopy,
    limits: AccountCapacityLimits? = null,
) {
    val dismiss = LocalDismiss.current
    BookclubPage(flow = BookclubPageFlow.Form, backdrop = PageBackdrop.None) {
        Text(
            copy.text("clubLimitSheetTitle"),
            style = BookclubThemeValues.type.headlineMedium,
            color = BookclubThemeValues.colors.onSurface,
        )
        Text(
            limits?.let {
                copy.clubLimitSheetBody(it.maxOpenOwnedClubs, it.maxTotalMemberships)
            } ?: copy.text("clubLimitSheetBody"),
            style = BookclubThemeValues.type.bodyMedium,
            color = BookclubThemeValues.colors.onSurface,
        )
        Text(
            copy.text("clubLimitSheetTiming"),
            style = BookclubThemeValues.type.bodyMedium,
            color = BookclubThemeValues.colors.onSurfaceVariant,
        )
        BookclubButton(
            label = copy.text("clubLimitSheetCTA"),
            onClick = dismiss,
            variant = BookclubButtonVariant.Solid,
            size = BookclubButtonSize.Large,
        )
    }
}
