package com.bookclub.app.feature.clubs.settings.components

import com.bookclub.app.feature.library.store.insert
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.core.copy.localizedAPIErrorMessage
import com.bookclub.app.feature.clubs.models.*
import com.bookclub.app.feature.clubs.services.*
import com.bookclub.app.feature.clubs.services.ClubReadingSelection
import com.bookclub.app.feature.library.store.LibraryStore
import com.bookclub.app.feature.search.services.BookSearchService
import com.bookclub.app.feature.userbook.models.ReadingStatus
import com.bookclub.app.ui.LocalDismiss
import com.bookclub.app.ui.components.*
import com.bookclub.app.ui.theme.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ClubReadingSetupSheet(
    clubID: String, book: APIClubBook, service: ClubService,
    bookSearchService: BookSearchService, store: LibraryStore, copy: BookclubCopy,
    canStartReading: Boolean, allowsReadingImport: Boolean, onStarted: (APIClubReading) -> Unit,
) {
    val library by store.state.collectAsState()
    val currentBook = library.books.firstOrNull { it.book.id == book.book.id || (it.book.externalId != null && it.book.externalId == book.book.externalId) }
    val importRecords = if (!allowsReadingImport) emptyList() else currentBook?.let {
        (listOfNotNull(it.record) + it.history).filter { row -> row.status in setOf(ReadingStatus.reading, ReadingStatus.paused, ReadingStatus.completed) }
            .distinctBy { row -> row.id }.sortedByDescending { row -> runCatching { Instant.parse(row.updatedAt) }.getOrDefault(Instant.MIN) }
    }.orEmpty()
    var isSaving by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    val dismiss = LocalDismiss.current
    suspend fun start(selection: ClubReadingSelection, readingRecordID: String?) {
        if (!canStartReading || isSaving) return
        isSaving = true; errorMessage = null
        try {
            if (currentBook == null && selection == ClubReadingSelection.StartNew && !book.book.externalId.isNullOrEmpty()) {
                try { store.insert(bookSearchService.addToLibrary(book.book.source, book.book.externalId!!, UUID.randomUUID().toString())) }
                catch (_: CancellationException) { return }
                catch (_: Throwable) { /* The reading command is the authoritative requirement. */ }
            }
            val reading = service.createClubReading(clubID, book.id, selection, readingRecordID)
            onStarted(reading); dismiss()
        } catch (_: CancellationException) { return }
        catch (error: Throwable) { errorMessage = localizedAPIErrorMessage(error, copy, copy.text("clubReadingSetupFailed")) }
        finally { isSaving = false }
    }
    Scaffold(topBar = { CenterAlignedTopAppBar(title = { Text(copy.text("clubReadingSetupTitle"), style = BookclubThemeValues.type.labelBold) },
        actions = { TextButton(onClick = dismiss) { Text(copy.cancelAction, style = BookclubThemeValues.type.labelBold) } }) }) { insets ->
        Box(Modifier.padding(insets)) {
        BookclubPage(flow = BookclubPageFlow.Form, backdrop = PageBackdrop.None, topPadding = BookclubSpace.s2) {
            if (!canStartReading) BookclubNotice(copy.text("clubClosedNotice"), false)
            Row(horizontalArrangement = Arrangement.spacedBy(BookclubSpace.gutter), verticalAlignment = Alignment.Top) {
                BookclubCover(book.book.title, book.book.coverURL, width = BookclubCoverMetric.largeWidth)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
                    Text(book.book.title, style = BookclubThemeValues.type.headlineMedium)
                    Text(book.book.authorLine, style = BookclubThemeValues.type.bodyMedium, color = BookclubThemeValues.colors.onSurfaceVariant, maxLines = 2)
                }
            }
            Text(copy.text(if (importRecords.isEmpty()) "clubReadingSetupFreshSubtitle" else "clubReadingSetupImportSubtitle"),
                style = BookclubThemeValues.type.bodyLarge, color = BookclubThemeValues.colors.onSurfaceVariant)
            errorMessage?.let { BookclubNotice(it, true) }
            if (canStartReading) {
                BookclubButton(copy.text("clubStartFresh"), { service.scope.launch { start(ClubReadingSelection.StartNew, null) } }, enabled = !isSaving)
                if (importRecords.isNotEmpty()) {
                    Text(copy.text("sharedReadingImportTitle"), style = BookclubThemeValues.type.labelSmall, color = BookclubThemeValues.colors.onSurfaceVariant)
                    val locale = Locale.forLanguageTag(if (copy.language.name == "Portuguese") "pt-BR" else "en")
                    val formatter = DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT).withLocale(locale).withZone(ZoneId.systemDefault())
                    importRecords.forEach { record ->
                        val status = copy.text(when (record.status) { ReadingStatus.reading -> "bookStatusReading"; ReadingStatus.paused -> "bookStatusPaused"; ReadingStatus.completed -> "clubReadingFinished"; else -> "clubReadingUnavailable" })
                        val date = runCatching { formatter.format(Instant.parse(record.updatedAt)) }.getOrDefault(record.updatedAt)
                        BookclubButton(copy.text("sharedReadingImportRecord", parameters = mapOf("status" to status, "date" to date)),
                            { service.scope.launch { start(ClubReadingSelection.ImportExisting, record.id) } },
                            variant = BookclubButtonVariant.Ghost, size = BookclubButtonSize.Medium, enabled = !isSaving)
                    }
                }
            }
        }
    }
    }
}
