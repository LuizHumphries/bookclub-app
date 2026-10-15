package com.bookclub.app.feature.auth

import androidx.activity.compose.BackHandler
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.runtime.Composable
import com.bookclub.app.ui.components.BookclubIconButton
import com.bookclub.app.ui.components.BookclubPage
import com.bookclub.app.ui.theme.BookclubPageDecoration
import com.bookclub.app.ui.theme.BookclubPageFlow
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues
import com.bookclub.app.ui.theme.PageBackdrop

@Composable
internal fun AuthPageWithBack(
    onBack: () -> Unit,
    backLabel: String,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit,
) {
    BackHandler(onBack = onBack)
    BookclubPage(
        flow = BookclubPageFlow.Form,
        backdrop = PageBackdrop.None,
        decoration = BookclubPageDecoration.AuthPattern,
        topPadding = BookclubSpace.s2,
    ) {
        BookclubIconButton(
            icon = Icons.AutoMirrored.Outlined.ArrowBack,
            contentDescription = backLabel,
            onClick = onBack,
            tint = BookclubThemeValues.colors.primary,
        )
        content()
    }
}
