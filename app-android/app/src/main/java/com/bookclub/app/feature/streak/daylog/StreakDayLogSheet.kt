package com.bookclub.app.feature.streak.daylog

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.ui.*
import com.bookclub.app.ui.components.*
import com.bookclub.app.ui.theme.*
import kotlinx.coroutines.launch

@Composable
internal fun StreakDayLogSheet(model: StreakDayLogModel, copy: BookclubCopy, dateLabel: String) {
    val heldModel = remember { model }
    val dismiss = LocalDismiss.current; val scope = LocalBookclubTaskScope.current
    val dismissAllowed = LocalBookclubSheetDismissAllowed.current
    SideEffect { dismissAllowed?.value = !heldModel.isSaving }
    DisposableEffect(dismissAllowed) { onDispose { dismissAllowed?.value = true } }
    val input = remember(heldModel) {
        object : MutableState<String> {
            override var value get() = heldModel.input; set(value) { heldModel.input = value }
            override fun component1() = value
            override fun component2(): (String) -> Unit = { value = it }
        }
    }
    Column(Modifier.fillMaxWidth().fillMaxHeight(BookclubLayout.sheetMaxHeightFraction)
        .semantics { testTagsAsResourceId = true }.testTag("home.streak.daylog.sheet")) {
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(BookclubSpace.containerMargin),
            verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackMd)) {
            Text(copy.text("streakDayLogTitle", parameters = mapOf("date" to dateLabel)), style = BookclubThemeValues.type.headlineSmall,
                color = BookclubThemeValues.colors.onSurface, modifier = Modifier.semantics { heading() })
            when {
                heldModel.books.isEmpty() -> Text(copy.text("streakDayLogNoBooks"), style = BookclubThemeValues.type.bodyMedium,
                    color = BookclubThemeValues.colors.onSurfaceVariant, modifier = Modifier.testTag("home.streak.daylog.empty"))
                heldModel.isFinished -> (heldModel.phase as? StreakDayLogModel.Phase.Done)?.let { result ->
                    val variant = when (result.reason) {
                        ActivityDayReason.Counted -> 1
                        ActivityDayReason.NotAdjacent -> 2
                        ActivityDayReason.OutsideWindow -> 3
                        ActivityDayReason.NoAdvancement -> 4
                        ActivityDayReason.PartialDate -> 5
                        ActivityDayReason.Unknown, null -> 6
                    }
                    BookclubNotice(copy.text("streakDayLogResult", variant),
                        tone = if (result.reason == ActivityDayReason.NoAdvancement) BookclubNoticeTone.Info else BookclubNoticeTone.Success,
                        modifier = Modifier.testTag("home.streak.daylog.result"))
                }
                else -> {
                    val note = when (heldModel.kind) { StreakDayKind.CatchUp -> "streakDayLogCatchUpNote"; StreakDayKind.TooOld -> "streakDayLogTooOldNote"; else -> null }
                    note?.let { Text(copy.text(it), style = BookclubThemeValues.type.bodyMedium, color = BookclubThemeValues.colors.onSurfaceVariant,
                        modifier = Modifier.testTag("home.streak.daylog.note")) }
                    Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
                        Text(copy.text("streakDayLogBookLabel"), style = BookclubThemeValues.type.labelBold, color = BookclubThemeValues.colors.onSurfaceVariant)
                        heldModel.books.forEach { book -> StreakDayLogBookRow(book, book.id == heldModel.selectedBookID,
                            { heldModel.select(book.id) }, enabled = !heldModel.isSaving) }
                    }
                    heldModel.selectedBook?.let { book ->
                        Text(copy.text("streakDayLogCurrent", parameters = mapOf("page" to book.currentPage.toString(), "total" to book.pageCount.toString())),
                            style = BookclubThemeValues.type.labelSmall, color = BookclubThemeValues.colors.onSurfaceVariant,
                            modifier = Modifier.testTag("home.streak.daylog.current"))
                        val error = when (val validation = heldModel.visibleError) {
                            is StreakDayLogValidation.NotHigher -> copy.text("streakDayLogErrorNotHigher", parameters = mapOf("current" to validation.current.toString()))
                            is StreakDayLogValidation.TooHigh -> copy.text("streakDayLogErrorTooHigh", parameters = mapOf("total" to validation.total.toString()))
                            StreakDayLogValidation.Invalid -> copy.text("streakDayLogErrorNotHigher", parameters = mapOf("current" to book.currentPage.toString()))
                            else -> null
                        }
                        StreakDayLogPagesStepper(copy, book, input, error, enabled = !heldModel.isSaving)
                        heldModel.validation.page?.let { StreakDayLogPreviewCard(copy, book.currentPage.toLong(), it) }
                    }
                    if (heldModel.phase == StreakDayLogModel.Phase.Failed) BookclubNotice(copy.text("bookUpdateFailed"), true,
                        modifier = Modifier.testTag("home.streak.daylog.error"))
                }
            }
        }
        if (heldModel.books.isNotEmpty()) Box(Modifier.fillMaxWidth().background(BookclubThemeValues.colors.surface)
            .padding(horizontal = BookclubSpace.containerMargin, vertical = BookclubSpace.s1)) {
            if (heldModel.isFinished) BookclubButton(copy.text("doneAction"), dismiss, Modifier.testTag("home.streak.daylog.done"))
            else BookclubButton(copy.text("streakDayLogConfirm"), { scope.launch { heldModel.confirm() } },
                Modifier.testTag("home.streak.daylog.confirm"), isLoading = heldModel.isSaving, enabled = heldModel.canConfirm)
        }
    }
}
