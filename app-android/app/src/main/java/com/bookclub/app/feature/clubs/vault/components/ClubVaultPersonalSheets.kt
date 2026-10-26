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

import com.bookclub.app.core.product.PartialDate
import com.bookclub.app.feature.library.models.LibraryBook
import com.bookclub.app.feature.userbook.components.BookPageSheet

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ClubVaultPersonalSheets(localBook: LibraryBook?, copy: BookclubCopy, isEditingPage: MutableState<Boolean>,
    onSavePage: suspend (LibraryBook, Long, Boolean, PartialDate?) -> Boolean, content: @Composable () -> Unit) {
    content()
    if (isEditingPage.value && localBook != null) ModalBottomSheet(onDismissRequest = { isEditingPage.value = false }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        com.bookclub.app.ui.NativeSheetPresentationEffect()

        CompositionLocalProvider(LocalDismiss provides { isEditingPage.value = false }) {
            BookPageSheet(localBook, copy) { page, finish, date -> onSavePage(localBook, page, finish, date) }
        }
    }
}
