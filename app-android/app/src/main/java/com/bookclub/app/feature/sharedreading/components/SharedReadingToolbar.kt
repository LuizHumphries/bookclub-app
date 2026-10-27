package com.bookclub.app.feature.sharedreading.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.LibraryBooks
import androidx.compose.runtime.Composable
import com.bookclub.app.app.AppRoute
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.ui.LocalNavigation
import com.bookclub.app.ui.components.BookclubIconButton

@Composable
internal fun SharedReadingToolbar(libraryBookID: String?, copy: BookclubCopy) {
    val navigate = LocalNavigation.current
    if (libraryBookID != null) BookclubIconButton(Icons.AutoMirrored.Outlined.LibraryBooks,
        copy.text("clubVaultOpenLibrary"), { navigate(AppRoute.PersonalBook(libraryBookID)) })
}
