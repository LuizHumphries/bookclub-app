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
import androidx.compose.material.icons.outlined.AutoStories

@Composable
internal fun ClubVaultLoadError(copy: BookclubCopy, message: String, onRetry: () -> Unit) {
    BookclubEmptyState(copy.text("clubLoadFailedTitle"), message, Icons.Outlined.AutoStories,
        accent = BookclubThemeValues.accents.lagoon, action = copy.text("clubRetry"), onAction = onRetry)
}
