package com.bookclub.app.feature.streak

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.streak.ActivityDayReason
import com.bookclub.app.feature.library.models.LibraryBook
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubNotice
import com.bookclub.app.ui.components.BookclubNoticeTone
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** Bottom sheet opened by tapping a day of the Home streak calendar. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun StreakDayLogSheet(
    day: LocalDate,
    today: LocalDate,
    entries: List<LibraryBook>,
    copy: ProductCopy,
    language: ProductLanguage,
    actions: BookclubActions,
    profileZone: ZoneId? = null,
    onDismiss: () -> Unit,
) {
    val colors = BookclubThemeValues.colors
    val kind = StreakDayKind.classify(day, today)
    val books = streakDayLogBooks(entries)
    var selectedId by remember { mutableStateOf(books.singleOrNull()?.id) }
    var input by remember { mutableStateOf("") }
    var mode by remember { mutableStateOf(StreakDayLogMode.PagesRead) }
    var phase by remember { mutableStateOf(DayLogPhase.Editing) }
    var verdict by remember { mutableStateOf<ActivityDayReason?>(null) }
    val selected = books.firstOrNull { it.id == selectedId }
    val validation = if (selected == null) {
        StreakDayLogValidation.Empty
    } else {
        StreakDayLogValidation.validate(input, mode, selected.currentPage, selected.pageCount)
    }
    val canConfirm = kind.isLoggable && validation is StreakDayLogValidation.Valid && phase != DayLogPhase.Saving

    // A save in flight keeps the sheet open so a second sheet cannot race it for the same book.
    ModalBottomSheet(
        onDismissRequest = { if (phase != DayLogPhase.Saving) onDismiss() },
        sheetState = rememberModalBottomSheetState(
            skipPartiallyExpanded = true,
            confirmValueChange = { phase != DayLogPhase.Saving },
        ),
        modifier = Modifier
            .semantics { testTagsAsResourceId = true }
            .testTag("home.streak.daylog.sheet"),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .weight(1f, fill = false)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(BookclubSpace.containerMargin),
            verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackMd),
        ) {
            Text(
                copy.text("streakDayLogTitle", language, parameters = mapOf("date" to streakDayLabel(day, language))),
                style = BookclubThemeValues.type.headlineSmall,
                color = colors.onSurface,
                modifier = Modifier.semantics { heading() },
            )
            when {
                books.isEmpty() -> Text(
                    copy.text("streakDayLogNoBooks", language),
                    style = BookclubThemeValues.type.bodyMedium,
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.testTag("home.streak.daylog.empty"),
                )
                phase == DayLogPhase.Done -> {
                    BookclubNotice(
                        text = streakDayResultText(verdict, copy, language),
                        tone = if (verdict == ActivityDayReason.NoAdvancement) BookclubNoticeTone.Info else BookclubNoticeTone.Success,
                        modifier = Modifier.testTag("home.streak.daylog.result"),
                    )
                }
                else -> {
                    val note = when (kind) {
                        StreakDayKind.CatchUp -> "streakDayLogCatchUpNote"
                        StreakDayKind.TooOld -> "streakDayLogTooOldNote"
                        else -> null
                    }
                    note?.let {
                        Text(
                            copy.text(it, language),
                            style = BookclubThemeValues.type.bodyMedium,
                            color = colors.onSurfaceVariant,
                            modifier = Modifier.testTag("home.streak.daylog.note"),
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
                        Text(
                            copy.text("streakDayLogBookLabel", language),
                            style = BookclubThemeValues.type.labelBold,
                            color = colors.onSurfaceVariant,
                        )
                        books.forEach { entry ->
                            StreakDayLogBookRow(
                                entry = entry,
                                isSelected = entry.id == selectedId,
                                enabled = phase != DayLogPhase.Saving,
                                onSelect = {
                                    selectedId = entry.id
                                    input = ""
                                    phase = DayLogPhase.Editing
                                },
                            )
                        }
                    }
                    if (selected != null) {
                        Text(
                            if (selected.pageCount > 0) {
                                copy.text(
                                    "streakDayLogCurrent", language, variant = 1,
                                    parameters = mapOf("page" to selected.currentPage.toString(), "total" to selected.pageCount.toString()),
                                )
                            } else {
                                copy.text(
                                    "streakDayLogCurrent", language, variant = 2,
                                    parameters = mapOf("page" to selected.currentPage.toString()),
                                )
                            },
                            style = BookclubThemeValues.type.labelSmall,
                            color = colors.onSurfaceVariant,
                            modifier = Modifier.testTag("home.streak.daylog.current"),
                        )
                        StreakDayLogPagesStepper(
                            selected = selected,
                            input = input,
                            validation = validation,
                            enabled = phase != DayLogPhase.Saving,
                            copy = copy,
                            language = language,
                            onInputChange = { input = it },
                        )
                        (validation as? StreakDayLogValidation.Valid)?.let {
                            StreakDayLogPreviewCard(selected.currentPage, it.page, copy, language)
                        }
                    }
                    if (phase == DayLogPhase.Failed) {
                        BookclubNotice(
                            text = copy.text("bookUpdateFailed", language),
                            tone = BookclubNoticeTone.Error,
                            modifier = Modifier.testTag("home.streak.daylog.error"),
                        )
                    }
                }
            }
        }
        // The primary action stays pinned below the scrolling form so a long book list
        // or the number keyboard never pushes it off screen (mirrors iOS).
        if (books.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.surface)
                    .padding(horizontal = BookclubSpace.containerMargin, vertical = BookclubSpace.s1),
            ) {
                if (phase == DayLogPhase.Done) {
                    BookclubButton(
                        copy.text("doneAction", language),
                        onClick = onDismiss,
                        modifier = Modifier.testTag("home.streak.daylog.done"),
                    )
                } else {
                    BookclubButton(
                        copy.text("streakDayLogConfirm", language),
                        onClick = {
                            val id = selectedId
                            val page = (validation as? StreakDayLogValidation.Valid)?.page
                            if (id != null && page != null) {
                                phase = DayLogPhase.Saving
                                actions.logStreakDay(id, page, streakDayReadAt(day, streakTodayAtSubmit(today, profileZone, Instant.now()))) { result ->
                                    result.fold(
                                        onSuccess = { verdict = it; phase = DayLogPhase.Done },
                                        onFailure = { phase = DayLogPhase.Failed },
                                    )
                                }
                            }
                        },
                        enabled = canConfirm,
                        isLoading = phase == DayLogPhase.Saving,
                        modifier = Modifier.testTag("home.streak.daylog.confirm"),
                    )
                }
            }
        }
        }
    }
}
