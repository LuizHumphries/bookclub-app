package com.bookclub.app.feature.account.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.core.copy.accountPerksSectionTitle
import com.bookclub.app.core.copy.libraryImportTitle
import com.bookclub.app.core.copy.retrospectivaTitle
import com.bookclub.app.ui.components.BookclubDivider
import com.bookclub.app.ui.components.BookclubSettingsGroup
import com.bookclub.app.ui.components.BookclubSettingsRow

@Composable
internal fun AccountPerksGroup(
    canOpenRetrospectiva: Boolean,
    canImportLibrary: Boolean,
    copy: BookclubCopy,
    onOpenRetrospectiva: () -> Unit,
    onOpenLibraryImport: () -> Unit,
) {
    if (!canOpenRetrospectiva && !canImportLibrary) return
    BookclubSettingsGroup(copy.accountPerksSectionTitle) {
        if (canOpenRetrospectiva) {
            BookclubSettingsRow(
                title = copy.retrospectivaTitle,
                actionTone = true,
                onClick = onOpenRetrospectiva,
                modifier = Modifier.testTag("account.retrospectiva.open"),
            )
        }
        if (canOpenRetrospectiva && canImportLibrary) BookclubDivider()
        if (canImportLibrary) {
            BookclubSettingsRow(
                title = copy.libraryImportTitle,
                actionTone = true,
                onClick = onOpenLibraryImport,
                modifier = Modifier.testTag("account.import-goodreads.open"),
            )
        }
    }
}
