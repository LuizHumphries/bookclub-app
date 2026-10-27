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
import androidx.compose.material.icons.automirrored.outlined.ArrowBack

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ClubVaultToolbar(book: APIClubBook?, canManage: Boolean, copy: BookclubCopy, isSharedReadingBook: Boolean, isWorking: Boolean,
    onFinish: () -> Unit, onExtendGrace: () -> Unit, onArchive: (APIClubBook) -> Unit, onUnarchive: (APIClubBook) -> Unit, onDelete: (APIClubBook) -> Unit) {
    val dismiss = LocalDismiss.current
    CenterAlignedTopAppBar(title = {}, navigationIcon = { BookclubIconButton(Icons.AutoMirrored.Outlined.ArrowBack, copy.text("backAction"), dismiss) }, actions = {
        if (book != null && canManage && book.state in setOf("available", "archived", "past_read")) ClubVaultManageMenu(book, copy, isSharedReadingBook, isWorking,
            onFinish, onExtendGrace, { onArchive(book) }, { onUnarchive(book) }, { onDelete(book) })
    })
}
