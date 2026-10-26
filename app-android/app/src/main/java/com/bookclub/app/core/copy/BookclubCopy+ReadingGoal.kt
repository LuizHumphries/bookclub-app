package com.bookclub.app.core.copy

import com.bookclub.app.feature.readinggoal.models.ReadingGoalPace
import java.text.NumberFormat
import java.util.Locale

internal fun ProductCopy.readingGoalTitle(language: ProductLanguage) =
    bookclubCopy(language).readingGoalTitle()

internal fun ProductCopy.readingGoalLoading(language: ProductLanguage) =
    bookclubCopy(language).readingGoalLoading()

internal fun ProductCopy.readingGoalFailedBody(language: ProductLanguage) =
    bookclubCopy(language).readingGoalFailedBody()

internal fun ProductCopy.readingGoalSaveFailed(language: ProductLanguage) =
    bookclubCopy(language).readingGoalSaveFailed()

internal fun ProductCopy.readingGoalReached(language: ProductLanguage) = text("readingGoalReached", language)
internal fun ProductCopy.readingGoalSetAction(language: ProductLanguage) =
    bookclubCopy(language).readingGoalSetAction()

internal fun ProductCopy.readingGoalEditAction(language: ProductLanguage) =
    bookclubCopy(language).readingGoalEditAction()

internal fun ProductCopy.readingGoalSaveAction(language: ProductLanguage) =
    bookclubCopy(language).readingGoalSaveAction()

internal fun ProductCopy.readingGoalRemoveAction(language: ProductLanguage) =
    bookclubCopy(language).readingGoalRemoveAction()

internal fun ProductCopy.readingGoalBooksField(language: ProductLanguage) =
    bookclubCopy(language).readingGoalBooksField()

internal fun ProductCopy.readingGoalPreviousYear(language: ProductLanguage) =
    bookclubCopy(language).readingGoalPreviousYear()

internal fun ProductCopy.readingGoalNextYear(language: ProductLanguage) =
    bookclubCopy(language).readingGoalNextYear()

internal fun ProductCopy.readingGoalShowMore(language: ProductLanguage) =
    bookclubCopy(language).readingGoalShowMore()

internal fun ProductCopy.readingGoalHomeTitle(year: Int, language: ProductLanguage) =
    bookclubCopy(language).readingGoalHomeTitle(year)

internal fun ProductCopy.readingGoalInvitation(year: Int, language: ProductLanguage) =
    bookclubCopy(language).readingGoalInvitation(year)

internal fun ProductCopy.readingGoalNoGoal(year: Int, language: ProductLanguage) =
    bookclubCopy(language).readingGoalNoGoal(year)

internal fun ProductCopy.readingGoalEditorTitle(year: Int, language: ProductLanguage) =
    bookclubCopy(language).readingGoalEditorTitle(year)

internal fun ProductCopy.readingGoalEditorHint(year: Int, language: ProductLanguage) =
    bookclubCopy(language).readingGoalEditorHint(year)

internal fun ProductCopy.readingGoalReadOnly(year: Int, language: ProductLanguage) =
    bookclubCopy(language).readingGoalReadOnly(year)

internal fun ProductCopy.readingGoalReachedBody(books: Int, year: Int, language: ProductLanguage) =
    bookclubCopy(language).readingGoalReachedBody(books, year)

internal fun ProductCopy.readingGoalBooksCount(finished: Int, target: Int, language: ProductLanguage) =
    text("readingGoalBooksCount", language, parameters = mapOf("finished" to finished.toString(), "target" to target.toString()))

internal fun ProductCopy.readingGoalPace(difference: Int, expected: Double, language: ProductLanguage): String =
    bookclubCopy(language).readingGoalPace(difference, expected)

internal fun ProductCopy.readingGoalSummary(
    finished: Int,
    target: Int,
    pace: ReadingGoalPace?,
    reached: Boolean,
    language: ProductLanguage,
): String =
    bookclubCopy(language).readingGoalSummary(finished, target, pace, reached)

internal fun ProductCopy.readingGoalNumber(value: Double, language: ProductLanguage): String =
    NumberFormat.getNumberInstance(Locale.forLanguageTag(language.tag))
        .apply { maximumFractionDigits = 1 }
        .format(value)

internal fun ProductCopy.readingGoalReadIn(year: Int, language: ProductLanguage) =
    bookclubCopy(language).readingGoalReadIn(year)

internal fun ProductCopy.readingGoalPlannedFor(year: Int, language: ProductLanguage) =
    bookclubCopy(language).readingGoalPlannedFor(year)

internal fun ProductCopy.readingGoalNoFinished(year: Int, language: ProductLanguage) =
    bookclubCopy(language).readingGoalNoFinished(year)

internal fun ProductCopy.readingGoalNoPlanned(year: Int, language: ProductLanguage) =
    bookclubCopy(language).readingGoalNoPlanned(year)

internal fun ProductCopy.readingGoalPlannedAndFinished(count: Int, year: Int, language: ProductLanguage) =
    bookclubCopy(language).readingGoalPlannedAndFinished(count, year)

internal fun ProductCopy.readingGoalYearAccessibility(year: Int, isCurrent: Boolean, language: ProductLanguage) =
    bookclubCopy(language).readingGoalYearAccessibility(year, isCurrent)

// BookclubCopy is the product-facing localized input; ProductCopy remains its catalog adapter.
internal fun BookclubCopy.readingGoalTitle() = text("readingGoalTitle")
internal fun BookclubCopy.readingGoalLoading() = text("readingGoalLoading")
internal fun BookclubCopy.readingGoalFailedBody() = text("readingGoalFailedBody")
internal fun BookclubCopy.readingGoalSaveFailed() = text("readingGoalSaveFailed")
internal fun BookclubCopy.readingGoalSetAction() = text("readingGoalSetAction")
internal fun BookclubCopy.readingGoalEditAction() = text("readingGoalEditAction")
internal fun BookclubCopy.readingGoalSaveAction() = text("readingGoalSaveAction")
internal fun BookclubCopy.readingGoalRemoveAction() = text("readingGoalRemoveAction")
internal fun BookclubCopy.readingGoalBooksField() = text("readingGoalBooksField")
internal fun BookclubCopy.readingGoalPreviousYear() = text("readingGoalPreviousYear")
internal fun BookclubCopy.readingGoalNextYear() = text("readingGoalNextYear")
internal fun BookclubCopy.readingGoalShowMore() = text("readingGoalShowMore")

internal fun BookclubCopy.readingGoalHomeTitle(year: Int) =
    text("readingGoalHomeTitle", parameters = mapOf("year" to year.toString()))

internal fun BookclubCopy.readingGoalInvitation(year: Int) =
    text("readingGoalInvitation", parameters = mapOf("year" to year.toString()))

internal fun BookclubCopy.readingGoalNoGoal(year: Int) =
    text("readingGoalNoGoal", parameters = mapOf("year" to year.toString()))

internal fun BookclubCopy.readingGoalEditorTitle(year: Int) =
    text("readingGoalEditorTitle", parameters = mapOf("year" to year.toString()))

internal fun BookclubCopy.readingGoalEditorHint(year: Int) =
    text("readingGoalEditorHint", parameters = mapOf("year" to year.toString()))

internal fun BookclubCopy.readingGoalReadOnly(year: Int) =
    text("readingGoalReadOnly", parameters = mapOf("year" to year.toString()))

internal fun BookclubCopy.readingGoalReachedBody(books: Int, year: Int) =
    text("readingGoalReachedBody", parameters = mapOf("books" to books.toString(), "year" to year.toString()))

internal fun BookclubCopy.readingGoalPace(difference: Int, expected: Double): String = when {
    difference > 0 -> text("readingGoalPace", variant = 1, parameters = mapOf("difference" to difference.toString()))
    difference == 0 -> text("readingGoalPace", variant = 2)
    else -> text("readingGoalPace", variant = 3, parameters = mapOf("value" to readingGoalNumber(expected)))
}

internal fun BookclubCopy.readingGoalSummary(
    finished: Int,
    target: Int,
    pace: ReadingGoalPace?,
    reached: Boolean,
): String {
    val count = readingGoalBooksCount(finished, target)
    return if (!reached && pace != null) "$count, ${readingGoalPace(pace.difference, pace.expectedBooks)}" else count
}

internal fun BookclubCopy.readingGoalReadIn(year: Int) =
    text("readingGoalReadIn", parameters = mapOf("year" to year.toString()))

internal fun BookclubCopy.readingGoalPlannedFor(year: Int) =
    text("readingGoalPlannedFor", parameters = mapOf("year" to year.toString()))

internal fun BookclubCopy.readingGoalNoFinished(year: Int) =
    text("readingGoalNoFinished", parameters = mapOf("year" to year.toString()))

internal fun BookclubCopy.readingGoalNoPlanned(year: Int) =
    text("readingGoalNoPlanned", parameters = mapOf("year" to year.toString()))

internal fun BookclubCopy.readingGoalPlannedAndFinished(count: Int, year: Int) =
    text("readingGoalPlannedAndFinished", parameters = mapOf("count" to count.toString(), "year" to year.toString()))

internal fun BookclubCopy.readingGoalYearAccessibility(year: Int, isCurrent: Boolean) =
    if (isCurrent) text("readingGoalYearAccessibility", parameters = mapOf("year" to year.toString())) else year.toString()

internal fun ProductCopy.plannedYearAction(language: ProductLanguage) = text("plannedYearAction", language)
internal fun ProductCopy.plannedYearPickerTitle(language: ProductLanguage) = text("plannedYearPickerTitle", language)
internal fun ProductCopy.plannedYearClearAction(language: ProductLanguage) = text("plannedYearClearAction", language)
internal fun ProductCopy.plannedYearFailed(language: ProductLanguage) = text("plannedYearFailed", language)
internal fun ProductCopy.plannedYearFilterLabel(language: ProductLanguage) = text("plannedYearFilterLabel", language)
internal fun ProductCopy.plannedYearFilterAll(language: ProductLanguage) = text("plannedYearFilterAll", language)
internal fun ProductCopy.plannedYearFilterNone(language: ProductLanguage) = text("plannedYearFilterNone", language)
internal fun ProductCopy.plannedYearBadge(year: Int, language: ProductLanguage) =
    text("plannedYearBadge", language, parameters = mapOf("year" to year.toString()))
internal fun ProductCopy.plannedYearOption(year: Int) = year.toString()

internal fun ProductCopy.apiErrorReadingGoalYearReadOnly(language: ProductLanguage) =
    text("apiErrorReadingGoalYearReadOnly", language)
internal fun ProductCopy.apiErrorPlannedYearOutOfRange(language: ProductLanguage) =
    text("apiErrorPlannedYearOutOfRange", language)
internal fun ProductCopy.apiErrorUserBookNotWantToRead(language: ProductLanguage) =
    text("apiErrorUserBookNotWantToRead", language)
