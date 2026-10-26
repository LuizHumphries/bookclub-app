package com.bookclub.app.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.History
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.testTagsAsResourceId
import com.bookclub.app.ui.theme.BookclubIconSize
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.feature.userbook.models.APIProgressEntry
import com.bookclub.app.feature.userbook.models.APIProgressHistory
import com.bookclub.app.feature.library.store.LibraryStore
import com.bookclub.app.feature.library.store.progressHistory
import com.bookclub.app.core.product.locale
import com.bookclub.app.core.settings.ProgressHistorySort
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubChevron
import com.bookclub.app.ui.components.BookclubButtonSize
import com.bookclub.app.ui.components.BookclubButtonVariant
import com.bookclub.app.ui.components.BookclubCard
import com.bookclub.app.ui.components.BookclubNotice
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

private enum class HistoryPhase { Loading, Loaded, Failed }

/** Request identity for the app-level history section's paged read. */
internal data class ProgressHistoryLoadKey(
    val recordID: String,
    val order: ProgressHistorySort,
    val token: String,
)

/** Local paging state owned beside the matching app-level progress-history section. */
internal data class ProgressHistoryPages(
    val entries: List<APIProgressEntry> = emptyList(),
    val hasMore: Boolean = false,
    val nextPage: Int = 1,
) {
    fun applying(
        result: APIProgressHistory,
        page: Int,
        reset: Boolean,
        requestKey: ProgressHistoryLoadKey,
        currentKey: ProgressHistoryLoadKey,
    ): ProgressHistoryPages? {
        if (requestKey != currentKey) return null
        return ProgressHistoryPages(
            entries = if (reset) result.progressEntries else entries + result.progressEntries,
            hasMore = result.hasMoreProgress,
            nextPage = page + 1,
        )
    }
}

/**
 * The pages recorded on the current reading. The API orders them; this view only asks
 * and shows. A response lands only if the record, sort and refresh token it was
 * requested for are still the ones on screen.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProgressHistorySection(
    recordId: String,
    refreshToken: String,
    store: LibraryStore,
    copy: ProductCopy,
    language: ProductLanguage,
) {
    val currentKey = ProgressHistoryLoadKey(recordId, ProgressHistorySort.Recorded, refreshToken)
    val latestKey by rememberUpdatedState(currentKey)
    var pages by remember { mutableStateOf(ProgressHistoryPages()) }
    var phase by remember { mutableStateOf(HistoryPhase.Loading) }
    var isOpen by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    suspend fun load(reset: Boolean) {
        val requestKey = latestKey
        val page = if (reset) 1 else pages.nextPage
        phase = HistoryPhase.Loading
        try {
            val result = store.progressHistory(requestKey.recordID, requestKey.order, page)
            pages.applying(result, page, reset, requestKey, latestKey)?.let {
                pages = it
                phase = HistoryPhase.Loaded
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: Exception) {
            if (requestKey != latestKey) return
            if (reset) pages = ProgressHistoryPages()
            phase = HistoryPhase.Failed
        }
    }

    LaunchedEffect(currentKey) { load(reset = true) }

    // A small record feature, closed by default: a quiet row opens the full list in a sheet.
    val title = copy.text("bookProgressHistoryTitle", language)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = BookclubSpace.minimumTouchTarget)
            .testTag("reading.history.open")
            .clickable(role = Role.Button) { isOpen = true },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
    ) {
        Icon(
            Icons.Outlined.History,
            contentDescription = null,
            tint = BookclubThemeValues.colors.onSurfaceVariant,
            modifier = Modifier.size(BookclubIconSize.medium),
        )
        Text(
            title,
            modifier = Modifier.weight(1f),
            style = BookclubThemeValues.type.labelBold,
            color = BookclubThemeValues.colors.onSurfaceVariant,
        )
        BookclubChevron(size = BookclubIconSize.small, tint = BookclubThemeValues.colors.onSurfaceVariant)
    }
    if (!isOpen) return

    ModalBottomSheet(
        onDismissRequest = { isOpen = false },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false),
        modifier = Modifier.semantics { testTagsAsResourceId = true }.testTag("reading.history.sheet"),
    ) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = BookclubSpace.containerMargin)
            .padding(bottom = BookclubSpace.containerMargin),
        verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
    ) {
        Text(
            title,
            modifier = Modifier.semantics { heading() },
            style = BookclubThemeValues.type.headlineSmall,
        )
        val entries = pages.entries
        when {
            entries.isEmpty() && phase == HistoryPhase.Loading ->
                BookclubNotice(copy.text("bookProgressHistoryLoading", language), false)
            entries.isEmpty() && phase == HistoryPhase.Failed -> {
                BookclubNotice(copy.text("bookProgressHistoryFailed", language), true)
                BookclubButton(
                    copy.text("retryAction", language),
                    onClick = { scope.launch { load(reset = true) } },
                    variant = BookclubButtonVariant.Text,
                    size = BookclubButtonSize.Medium,
                    modifier = Modifier.heightIn(min = BookclubSpace.minimumTouchTarget),
                )
            }
            entries.isEmpty() -> BookclubNotice(copy.text("bookProgressHistoryEmpty", language), false)
            else -> {
                BookclubCard(
                    contentPadding = BookclubSpace.zero,
                    contentSpacing = BookclubSpace.zero,
                    modifier = Modifier.testTag("reading.history.list"),
                ) {
                    entries.forEachIndexed { index, entry ->
                        ProgressHistoryRow(entry, copy, language)
                        if (index != entries.lastIndex) {
                            HorizontalDivider(
                                modifier = Modifier.padding(start = BookclubSpace.cardPadding),
                                color = BookclubThemeValues.colors.outlineVariant,
                            )
                        }
                    }
                }
                if (phase == HistoryPhase.Failed) {
                    BookclubNotice(copy.text("bookProgressHistoryFailed", language), true)
                }
                if (pages.hasMore) {
                    BookclubButton(
                        copy.text("bookProgressHistoryMore", language),
                        onClick = { scope.launch { load(reset = false) } },
                        modifier = Modifier.testTag("reading.history.more"),
                        variant = BookclubButtonVariant.Ghost,
                        enabled = phase != HistoryPhase.Loading,
                    )
                }
            }
        }
    }
    }
}

@Composable
private fun ProgressHistoryRow(entry: APIProgressEntry, copy: ProductCopy, language: ProductLanguage) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = BookclubSpace.cardPadding, vertical = BookclubSpace.stackSm)
            .semantics(mergeDescendants = true) {},
        verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1),
    ) {
        Text(
            copy.text("bookProgressEntryPage", language, parameters = mapOf("page" to entry.page.toString())),
            style = BookclubThemeValues.type.labelBold,
        )
        entry.readDate?.let { readDate ->
            Text(
                copy.text("bookProgressReadOn", language, parameters = mapOf("label" to readDate.displayText(language))),
                style = BookclubThemeValues.type.labelSmall,
            )
        }
        recordedOnText(entry.recordedAt, language)?.let { formatted ->
            Text(
                copy.text("bookProgressRecordedOn", language, parameters = mapOf("formatted" to formatted)),
                style = BookclubThemeValues.type.labelSmall,
                color = BookclubThemeValues.colors.onSurfaceVariant,
            )
        }
    }
}

internal fun recordedOnText(recordedAt: String, language: ProductLanguage, zone: ZoneId = ZoneId.systemDefault()): String? {
    val instant = runCatching { Instant.parse(recordedAt) }.getOrNull() ?: return null
    return DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(language.locale)
        .format(instant.atZone(zone))
}
