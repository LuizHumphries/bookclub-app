package com.bookclub.app.feature.clubs.vault

import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material3.DropdownMenu
import androidx.compose.runtime.Composable
import androidx.compose.ui.semantics.contentDescription
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.app.ProductSheet
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.clubs.*
import com.bookclub.app.core.product.reactions.*
import com.bookclub.app.core.product.userbook.*
import com.bookclub.app.ui.components.*
import com.bookclub.app.ui.theme.*

/** Overflow menu in the vault header: finish, grace, archive, unarchive and delete the club book. */
@Composable
internal fun ClubVaultManageMenu(
    clubId: String,
    clubBookId: String,
    bookState: String,
    isSharedReading: Boolean,
    enabled: Boolean,
    expanded: Boolean,
    copy: ProductCopy,
    language: ProductLanguage,
    actions: BookclubActions,
    onExpandedChange: (Boolean) -> Unit,
) {
    Box {
        BookclubIconButton(
            icon = Icons.Outlined.MoreHoriz,
            contentDescription = copy.text("clubMoreActions", language),
            onClick = { onExpandedChange(true) },
            enabled = enabled,
        )
        DropdownMenu(expanded = expanded, onDismissRequest = { onExpandedChange(false) }) {
            if (bookState == "available") {
                if (!isSharedReading) {
                    BookclubDropdownMenuItem(
                        label = copy.text("clubBookFinishAction", language),
                        onClick = {
                            onExpandedChange(false)
                            actions.showSheet(ProductSheet.ClubBookManagement(clubId, clubBookId, "finish"))
                        },
                    )
                    BookclubDropdownMenuItem(
                        label = copy.text("clubBookGraceAction", language),
                        onClick = {
                            onExpandedChange(false)
                            actions.showSheet(ProductSheet.ClubBookManagement(clubId, clubBookId, "grace"))
                        },
                    )
                }
                BookclubDropdownMenuItem(
                    label = copy.text("clubBookArchiveAction", language),
                    onClick = {
                        onExpandedChange(false)
                        actions.showSheet(ProductSheet.ClubBookManagement(clubId, clubBookId, "archive"))
                    },
                )
            } else {
                BookclubDropdownMenuItem(
                    label = copy.text("clubBookUnarchiveAction", language),
                    onClick = {
                        onExpandedChange(false)
                        actions.showSheet(ProductSheet.ClubBookManagement(clubId, clubBookId, "unarchive"))
                    },
                )
            }
            BookclubDropdownMenuItem(
                label = copy.text("clubBookDeleteAction", language),
                icon = Icons.Outlined.Delete,
                destructive = true,
                onClick = {
                    onExpandedChange(false)
                    actions.showSheet(ProductSheet.ClubBookManagement(clubId, clubBookId, "delete"))
                },
            )
        }
    }
}
