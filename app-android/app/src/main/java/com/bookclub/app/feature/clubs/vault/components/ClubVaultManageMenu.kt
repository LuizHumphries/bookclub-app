package com.bookclub.app.feature.clubs.vault.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.feature.clubs.models.*
import com.bookclub.app.feature.clubs.services.ClubService
import com.bookclub.app.feature.clubs.vault.models.*
import com.bookclub.app.ui.*
import com.bookclub.app.ui.components.*
import com.bookclub.app.ui.theme.*

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.MoreHoriz

@Composable
internal fun ClubVaultManageMenu(book: APIClubBook, copy: BookclubCopy, isSharedReadingBook: Boolean, isWorking: Boolean,
    onFinish: () -> Unit, onExtendGrace: () -> Unit, onArchive: () -> Unit, onUnarchive: () -> Unit, onDelete: () -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        val stateVariant = when (book.state) { "available" -> 1; "archived" -> 2; "past_read" -> 3; else -> 4 }
        val state = copy.text("clubBookManagementStateText", stateVariant)
        BookclubIconButton(Icons.Outlined.MoreHoriz, copy.text("clubBookManagementMenuAccessibility", parameters = mapOf("bookTitle" to book.book.title, "clubBookManagementStateText(state)" to state)),
            { expanded = true }, enabled = !isWorking)
        DropdownMenu(expanded, { expanded = false }) {
            fun action(callback: () -> Unit): () -> Unit = { expanded = false; callback() }
            when (book.state) {
                "available" -> {
                    if (!isSharedReadingBook) {
                        BookclubDropdownMenuItem(copy.text("clubBookFinishAction"), action(onFinish))
                        BookclubDropdownMenuItem(copy.text("clubBookGraceAction"), action(onExtendGrace))
                    }
                    BookclubDropdownMenuItem(copy.text("clubBookArchiveAction"), action(onArchive))
                    BookclubDropdownMenuItem(copy.text("clubBookDeleteAction"), action(onDelete), destructive = true)
                }
                "archived" -> {
                    BookclubDropdownMenuItem(copy.text("clubBookUnarchiveAction"), action(onUnarchive))
                    BookclubDropdownMenuItem(copy.text("clubBookDeleteAction"), action(onDelete), destructive = true)
                }
                "past_read" -> BookclubDropdownMenuItem(copy.text("clubBookDeleteAction"), action(onDelete), destructive = true)
            }
        }
    }
}
