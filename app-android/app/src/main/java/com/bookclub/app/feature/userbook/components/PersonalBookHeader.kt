package com.bookclub.app.feature.userbook.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.bookclub.app.app.AppRoute
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.feature.library.models.LibraryBook
import com.bookclub.app.feature.userbook.models.BookMenuAction
import com.bookclub.app.feature.userbook.models.PersonalBookMenuItem
import com.bookclub.app.feature.userbook.models.ReadingStatus
import com.bookclub.app.feature.userbook.models.bookCategory
import com.bookclub.app.feature.userbook.models.bookMenuActions
import com.bookclub.app.feature.userbook.models.bookMenuLabel
import com.bookclub.app.feature.userbook.models.bookMenuSymbol
import com.bookclub.app.feature.userbook.models.statusLabel
import com.bookclub.app.feature.userbook.state.UserBookModel
import com.bookclub.app.ui.LocalBookclubTaskScope
import com.bookclub.app.ui.components.BookclubClubTape
import com.bookclub.app.ui.components.BookclubCover
import com.bookclub.app.ui.components.BookclubZoomScope
import com.bookclub.app.ui.components.bookclubZoomSource
import com.bookclub.app.ui.theme.BookclubSpace
import kotlinx.coroutines.launch

/** Club tape, back/menu row, and the book summary. */
@Composable
internal fun PersonalBookHeader(
    entry: LibraryBook,
    clubName: String?,
    hasPendingCompletionCorrection: Boolean,
    copy: BookclubCopy,
    language: ProductLanguage,
    namespace: BookclubZoomScope? = null,
    model: UserBookModel,
) {
    val taskScope = LocalBookclubTaskScope.current
    Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
        clubName?.let { name ->
            BookclubClubTape(
                clubName = name,
                active = entry.status == ReadingStatus.reading,
                accessibilityLabel = copy.text(
                    "bookReadingWithClubAccessibility",
                    parameters = mapOf("clubName" to name),
                ),
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
            PersonalBookTopBar(
                backLabel = copy.text("backAction"),
                onBack = model::leave,
                menu = {
                    val items = bookMenuActions(entry, hasPendingCompletionCorrection).map { action ->
                        PersonalBookMenuItem(
                            action = action,
                            label = bookMenuLabel(action, copy),
                            symbol = bookMenuSymbol(action),
                        )
                    }
                    PersonalBookMenu(
                        items = items,
                        isWorking = model.isWorking,
                        moreLabel = copy.text("bookMoreActions"),
                        removeLabel = copy.text("bookRemove"),
                        onAction = { action -> taskScope.launch { model.performMenuAction(action) } },
                        onRemove = { model.isConfirmingRemove = true },
                    )
                },
            )

            PersonalBookSummary(
                title = entry.book.title,
                author = entry.book.authorLine,
                publisher = entry.book.publisher,
                detailsLabel = copy.text("bookViewMoreDetails"),
                detailsRoute = AppRoute.BookDetails(entry.id),
                cover = {
                    BookclubCover(
                        entry.book.title,
                        entry.book.coverURL,
                        modifier = Modifier.bookclubZoomSource(entry.id, namespace),
                        width = com.bookclub.app.ui.theme.BookclubCoverMetric.largeWidth,
                    )
                },
                badges = {
                    PersonalBookBadges(
                        statusLabel = statusLabel(entry, copy),
                        isProgress = entry.status == ReadingStatus.reading || entry.status == ReadingStatus.completed,
                        category = bookCategory(entry, copy),
                    )
                },
            )
        }
    }
}
