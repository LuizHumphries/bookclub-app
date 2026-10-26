package com.bookclub.app.feature.clubs.vault.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.feature.clubs.models.*
import com.bookclub.app.feature.clubs.vault.models.*
import com.bookclub.app.feature.library.models.LibraryBook
import com.bookclub.app.ui.components.*
import com.bookclub.app.ui.theme.*

import com.bookclub.app.feature.clubs.vault.ClubVaultVerdictLoading

@Composable
internal fun ClubVaultVerdictSection(isInitialLoad: Boolean, verdicts: ClubVaultVerdicts, copy: BookclubCopy) {
    Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
        BookclubSectionTitle(copy.text("clubVaultVerdictTitle"))
        if (isInitialLoad) ClubVaultVerdictLoading() else ClubVaultVerdict(verdicts, copy)
    }
}
