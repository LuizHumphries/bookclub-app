package com.bookclub.app.feature.userbook.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.clubs.Club
import com.bookclub.app.core.product.library.LibraryEntry
import com.bookclub.app.core.product.userbook.ReadingStatus
import com.bookclub.app.feature.clubs.models.displayName
import com.bookclub.app.feature.userbook.models.BookMenuAction
import com.bookclub.app.ui.components.BookclubClubTape
import com.bookclub.app.ui.theme.BookclubSpace

/** Club tape when a club reads the book too, the back/menu bar and the cover-and-title summary. */
@Composable
internal fun PersonalBookHeader(
    entry: LibraryEntry,
    club: Club?,
    menuActions: List<BookMenuAction>,
    isWorking: Boolean,
    copy: ProductCopy,
    language: ProductLanguage,
    actions: BookclubActions,
    onCorrect: () -> Unit,
) {
    var menuOpen by remember(entry.id) { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
        club?.let {
            val displayName = it.displayName(copy, language)
            BookclubClubTape(
                clubName = displayName,
                active = entry.status == ReadingStatus.Reading,
                accessibilityLabel = copy.text(
                    "bookReadingWithClubAccessibility",
                    language,
                    parameters = mapOf("clubName" to displayName),
                ),
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
            PersonalBookTopBar(
                backLabel = copy.text("backAction", language),
                onBack = actions.closeDetail,
                menu = {
                    PersonalBookMenu(
                        entry = entry,
                        menuActions = menuActions,
                        isWorking = isWorking,
                        expanded = menuOpen,
                        copy = copy,
                        language = language,
                        actions = actions,
                        onExpandedChange = { menuOpen = it },
                        onCorrect = onCorrect,
                    )
                },
            )

            PersonalBookSummary(entry, copy, language, actions)
        }
    }
}
