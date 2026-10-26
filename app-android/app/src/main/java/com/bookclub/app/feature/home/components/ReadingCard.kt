package com.bookclub.app.feature.home.components

import com.bookclub.app.feature.home.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.graphics.RectangleShape
import com.bookclub.app.ui.components.rememberBookclubPressIndication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import com.bookclub.app.ui.components.BookclubZoomScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.copy.bookclubCopy
import com.bookclub.app.core.network.ApiCallException
import com.bookclub.app.core.network.ApiFailure
import com.bookclub.app.feature.library.models.LibraryBook
import com.bookclub.app.feature.library.store.LibraryStore
import com.bookclub.app.feature.library.store.setPage
import com.bookclub.app.feature.library.store.transition
import com.bookclub.app.feature.userbook.models.ReadingTransition
import com.bookclub.app.feature.userbook.models.finishStatsFor
import com.bookclub.app.feature.userbook.components.BookPageSheet
import com.bookclub.app.feature.userbook.components.PersonalBookSheetFrame
import com.bookclub.app.ui.LocalBookclubToasts
import com.bookclub.app.ui.components.BookclubCard
import com.bookclub.app.ui.components.bookclubZoomSource
import com.bookclub.app.ui.components.BookclubCover
import com.bookclub.app.ui.components.BookclubNotice
import com.bookclub.app.ui.components.BookclubProgressDial
import com.bookclub.app.ui.components.bookclubPress
import com.bookclub.app.ui.theme.BookclubCoverMetric
import com.bookclub.app.ui.theme.BookclubRadius
import com.bookclub.app.ui.theme.BookclubShadows
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
internal fun ReadingCard(
    reading: LibraryBook,
    store: LibraryStore,
    copy: BookclubCopy,
    namespace: BookclubZoomScope? = null,
    onOpen: () -> Unit,
    onFinish: (com.bookclub.app.ui.components.BookclubCompletionStats) -> Unit,
) {
    val accent = BookclubThemeValues.accents.forKey(reading.book.title)
    val pressIndication = rememberBookclubPressIndication(RectangleShape, null, null)
    val scope = rememberCoroutineScope()
    val toasts = LocalBookclubToasts.current
    var isEditingPage by remember(reading.id) { mutableStateOf(false) }
    var errorMessage by remember(reading.id) { mutableStateOf<String?>(null) }
    BookclubCard(
        contentPadding = BookclubSpace.zero,
        contentSpacing = BookclubSpace.zero,
        restingShadow = BookclubShadows.level2(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = pressIndication, role = Role.Button) { onOpen() }
                .padding(BookclubSpace.cardPaddingLg),
            horizontalArrangement = Arrangement.spacedBy(BookclubSpace.gutter),
            verticalAlignment = Alignment.Top,
        ) {
            BookclubCover(
                reading.book.title,
                reading.book.coverURL,
                modifier = Modifier.bookclubZoomSource(reading.id, namespace),
                width = BookclubCoverMetric.heroWidth,
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(BookclubSpace.micro)) {
                Text(reading.book.title, style = BookclubThemeValues.type.headlineSmall)
                Text(
                    reading.book.authorLine,
                    style = BookclubThemeValues.type.bodyMedium,
                    color = BookclubThemeValues.colors.onSurfaceVariant,
                )
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(accent.fill.copy(alpha = BookclubThemeValues.colors.primaryTint16Opacity))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = pressIndication, role = Role.Button) { isEditingPage = true }
                .padding(horizontal = BookclubSpace.cardPaddingLg, vertical = BookclubSpace.stackSm),
            horizontalArrangement = Arrangement.spacedBy(BookclubSpace.gutter),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(BookclubSpace.micro)) {
                Text(
                    copy.text(if (reading.record != null) "bookUpdatePrompt" else "bookStartPrompt"),
                    style = BookclubThemeValues.type.headlineSmall,
                    color = accent.ink,
                )
                Text(
                    if (reading.record == null) {
                        copy.text(
                            "searchPageCount",
                            parameters = mapOf("pages" to reading.pageCount.toString()),
                        )
                    } else {
                        pageLine(copy, copy.language, reading.currentPage, reading.pageCount)
                    },
                    style = BookclubThemeValues.type.labelSmall,
                    color = BookclubThemeValues.colors.onSurfaceVariant,
                )
            }
            BookclubProgressDial(
                fraction = reading.fraction,
                text = reading.record?.let { "${(reading.fraction * 100).toInt()}%" },
                diameter = BookclubSpace.readingDial,
            )
        }
        errorMessage?.let {
            BookclubNotice(it, isError = true)
        }
    }

    if (isEditingPage) {
        PersonalBookSheetFrame(
            onDismiss = { isEditingPage = false },
            tag = "reading.progress.sheet",
            verticalSpacing = BookclubSpace.stackSm,
            fillMaxHeight = true,
            imePadding = true,
        ) {
            BookPageSheet(reading, copy) { page, finish, readAt ->
                errorMessage = null
                try {
                    var updated = store.setPage(page, readAt, forID = reading.id)
                    if (finish && updated?.isFinished != true) {
                        updated = store.transition(reading.id, ReadingTransition.complete)
                    }
                    if (updated?.isFinished == true) {
                        onFinish(finishStatsFor(updated))
                    } else {
                        toasts.show(copy.text("savedToast"))
                    }
                    isEditingPage = false
                    true
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (failure: Throwable) {
                    val code = ((failure as? ApiCallException)?.failure as? ApiFailure.UnexpectedStatus)
                        ?.code?.rawValue
                    errorMessage = com.bookclub.app.core.copy.localizedAPIErrorMessage(failure, copy, copy.text("bookUpdateFailed"))
                    false
                }
            }
        }
    }
}
