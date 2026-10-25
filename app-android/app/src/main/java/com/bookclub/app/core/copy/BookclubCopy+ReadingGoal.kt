package com.bookclub.app.core.copy

import com.bookclub.app.feature.readinggoal.models.ReadingGoalPace
import java.text.NumberFormat
import java.util.Locale

internal fun ProductCopy.readingGoalTitle(language: ProductLanguage) = text("readingGoalTitle", language)
internal fun ProductCopy.readingGoalLoading(language: ProductLanguage) = text("readingGoalLoading", language)
internal fun ProductCopy.readingGoalFailedBody(language: ProductLanguage) = text("readingGoalFailedBody", language)
internal fun ProductCopy.readingGoalSaveFailed(language: ProductLanguage) = text("readingGoalSaveFailed", language)
internal fun ProductCopy.readingGoalReached(language: ProductLanguage) = text("readingGoalReached", language)
internal fun ProductCopy.readingGoalSetAction(language: ProductLanguage) = text("readingGoalSetAction", language)
internal fun ProductCopy.readingGoalEditAction(language: ProductLanguage) = text("readingGoalEditAction", language)
internal fun ProductCopy.readingGoalSaveAction(language: ProductLanguage) = text("readingGoalSaveAction", language)
internal fun ProductCopy.readingGoalRemoveAction(language: ProductLanguage) = text("readingGoalRemoveAction", language)
internal fun ProductCopy.readingGoalBooksField(language: ProductLanguage) = text("readingGoalBooksField", language)
internal fun ProductCopy.readingGoalPreviousYear(language: ProductLanguage) = text("readingGoalPreviousYear", language)
internal fun ProductCopy.readingGoalNextYear(language: ProductLanguage) = text("readingGoalNextYear", language)
internal fun ProductCopy.readingGoalShowMore(language: ProductLanguage) = text("readingGoalShowMore", language)

internal fun ProductCopy.readingGoalHomeTitle(year: Int, language: ProductLanguage) =
    text("readingGoalHomeTitle", language, parameters = mapOf("year" to year.toString()))

internal fun ProductCopy.readingGoalInvitation(year: Int, language: ProductLanguage) =
    text("readingGoalInvitation", language, parameters = mapOf("year" to year.toString()))

internal fun ProductCopy.readingGoalNoGoal(year: Int, language: ProductLanguage) =
    text("readingGoalNoGoal", language, parameters = mapOf("year" to year.toString()))

internal fun ProductCopy.readingGoalEditorTitle(year: Int, language: ProductLanguage) =
    text("readingGoalEditorTitle", language, parameters = mapOf("year" to year.toString()))

internal fun ProductCopy.readingGoalEditorHint(year: Int, language: ProductLanguage) =
    text("readingGoalEditorHint", language, parameters = mapOf("year" to year.toString()))

internal fun ProductCopy.readingGoalReadOnly(year: Int, language: ProductLanguage) =
    text("readingGoalReadOnly", language, parameters = mapOf("year" to year.toString()))

internal fun ProductCopy.readingGoalReachedBody(books: Int, year: Int, language: ProductLanguage) =
    text("readingGoalReachedBody", language, parameters = mapOf("books" to books.toString(), "year" to year.toString()))

internal fun ProductCopy.readingGoalBooksCount(finished: Int, target: Int, language: ProductLanguage) =
    text("readingGoalBooksCount", language, parameters = mapOf("finished" to finished.toString(), "target" to target.toString()))

internal fun ProductCopy.readingGoalPace(difference: Int, expected: Double, language: ProductLanguage): String = when {
    difference > 0 -> text("readingGoalPace", language, variant = 1, parameters = mapOf("difference" to difference.toString()))
    difference == 0 -> text("readingGoalPace", language, variant = 2)
    else -> text("readingGoalPace", language, variant = 3, parameters = mapOf("value" to readingGoalNumber(expected, language)))
}

internal fun ProductCopy.readingGoalSummary(
    finished: Int,
    target: Int,
    pace: ReadingGoalPace?,
    reached: Boolean,
    language: ProductLanguage,
): String {
    val count = readingGoalBooksCount(finished, target, language)
    return if (!reached && pace != null) "$count, ${readingGoalPace(pace.difference, pace.expectedBooks, language)}" else count
}

internal fun ProductCopy.readingGoalNumber(value: Double, language: ProductLanguage): String =
    NumberFormat.getNumberInstance(Locale.forLanguageTag(language.tag))
        .apply { maximumFractionDigits = 1 }
        .format(value)

internal fun ProductCopy.readingGoalReadIn(year: Int, language: ProductLanguage) =
    text("readingGoalReadIn", language, parameters = mapOf("year" to year.toString()))

internal fun ProductCopy.readingGoalPlannedFor(year: Int, language: ProductLanguage) =
    text("readingGoalPlannedFor", language, parameters = mapOf("year" to year.toString()))

internal fun ProductCopy.readingGoalNoFinished(year: Int, language: ProductLanguage) =
    text("readingGoalNoFinished", language, parameters = mapOf("year" to year.toString()))

internal fun ProductCopy.readingGoalNoPlanned(year: Int, language: ProductLanguage) =
    text("readingGoalNoPlanned", language, parameters = mapOf("year" to year.toString()))

internal fun ProductCopy.readingGoalPlannedAndFinished(count: Int, year: Int, language: ProductLanguage) =
    text("readingGoalPlannedAndFinished", language, parameters = mapOf("count" to count.toString(), "year" to year.toString()))

internal fun ProductCopy.readingGoalYearAccessibility(year: Int, isCurrent: Boolean, language: ProductLanguage) =
    if (isCurrent) text("readingGoalYearAccessibility", language, parameters = mapOf("year" to year.toString())) else year.toString()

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
