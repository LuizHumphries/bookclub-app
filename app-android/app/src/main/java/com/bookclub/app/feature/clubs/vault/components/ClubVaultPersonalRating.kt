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

@Composable
internal fun ClubVaultPersonalRating(rating: Double?, isSaving: Boolean, copy: BookclubCopy, onChange: (Double?) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
        BookclubSectionTitle(copy.text("clubVaultPersonalRatingTitle"))
        BookclubRating(rating, copy.text("clubVaultPersonalRatingTitle"), if (isSaving) null else onChange)
    }
}
