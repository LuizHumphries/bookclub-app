package com.bookclub.app.feature.badges

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.HourglassBottom
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.setValue
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.badges.BadgeDefinition
import com.bookclub.app.core.product.badges.BadgeFamily
import com.bookclub.app.core.product.badges.BadgeFamilyProgress
import com.bookclub.app.ui.theme.BookclubMotion
import com.bookclub.app.ui.theme.BookclubThemeValues
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

internal enum class BadgeDisplayState {
    Earned,
    InProgress,
    Locked,
}

internal fun BadgeDefinition.displayState(familyProgress: BadgeFamilyProgress?): BadgeDisplayState {
    if (earnedAt != null) return BadgeDisplayState.Earned
    val current = familyProgress?.current
    val thresholdValue = threshold
    return if (
        family.wireValue in setOf("library_milestones", "reading_milestones", "streak_milestones") &&
        familyProgress?.family == family &&
        current != null && current > 0L &&
        familyProgress.nextBadgeId == id &&
        familyProgress.nextThreshold != null &&
        thresholdValue != null && thresholdValue == familyProgress.nextThreshold &&
        current < thresholdValue
    ) {
        BadgeDisplayState.InProgress
    } else {
        BadgeDisplayState.Locked
    }
}

/** Saturation and opacity for a badge's art by state; shared by raster and vector medallions (iOS `coinArt`). */
internal fun badgeArtTreatment(state: BadgeDisplayState): Pair<Float, Float> = when (state) {
    BadgeDisplayState.Locked -> 0f to BookclubMotion.badgeLockedOpacity
    BadgeDisplayState.InProgress -> BookclubMotion.badgeInProgressSaturation to BookclubMotion.badgeInProgressOpacity
    else -> 1f to 1f
}

private val badgeCopyIndices = mapOf(
    "first_book_added" to 1,
    "first_club_created" to 2,
    "first_club_joined" to 3,
    "first_book_completed" to 4,
    "first_club_book_completed" to 5,
    "first_reaction" to 6,
    "first_annotation" to 7,
    "library_books_2" to 8,
    "library_books_5" to 9,
    "library_books_10" to 10,
    "library_books_15" to 11,
    "library_books_25" to 12,
    "library_books_50" to 13,
    "library_books_100" to 14,
    "library_books_150" to 15,
    "library_books_200" to 16,
    "library_books_250" to 17,
    "library_books_500" to 18,
    "library_books_1000" to 19,
    "reading_books_2" to 20,
    "reading_books_5" to 21,
    "reading_books_10" to 22,
    "reading_books_15" to 23,
    "reading_books_25" to 24,
    "reading_books_50" to 25,
    "reading_books_100" to 26,
    "reading_books_150" to 27,
    "reading_books_200" to 28,
    "reading_books_250" to 29,
    "reading_books_500" to 30,
    "reading_books_1000" to 31,
    "duration_under_1_day" to 32,
    "duration_under_2_days" to 33,
    "duration_under_7_days" to 34,
    "duration_under_30_days" to 35,
    "duration_over_100_through_200_days" to 36,
    "duration_over_200_through_365_days" to 37,
    "duration_over_365_days" to 38,
    "streak_days_3" to 39,
    "streak_days_5" to 40,
    "streak_days_7" to 41,
    "streak_days_14" to 42,
    "streak_days_21" to 43,
    "streak_days_30" to 44,
    "streak_days_50" to 45,
    "streak_days_100" to 46,
    "streak_days_200" to 47,
    "streak_days_365" to 48,
    "alpha_tester" to 49,
)

internal fun badgeTitle(copy: ProductCopy, language: ProductLanguage, item: BadgeDefinition): String =
    badgeCopyIndices[item.id]?.let { copy.text("badgeTitle", language, variant = it) } ?: item.title

internal fun badgeDescription(copy: ProductCopy, language: ProductLanguage, item: BadgeDefinition): String =
    badgeCopyIndices[item.id]?.let { copy.text("badgeDescription", language, variant = it) } ?: item.description

internal fun badgeCriterion(copy: ProductCopy, language: ProductLanguage, item: BadgeDefinition): String? = when (item.id) {
    "duration_under_1_day" -> copy.text("badgeCriterion", language, variant = 1)
    "duration_under_2_days" -> copy.text("badgeCriterion", language, variant = 2)
    "duration_under_7_days" -> copy.text("badgeCriterion", language, variant = 3)
    "duration_under_30_days" -> copy.text("badgeCriterion", language, variant = 4)
    "duration_over_100_through_200_days" -> copy.text("badgeCriterion", language, variant = 5)
    "duration_over_200_through_365_days" -> copy.text("badgeCriterion", language, variant = 6)
    "duration_over_365_days" -> copy.text("badgeCriterion", language, variant = 7)
    else -> null
}

private val BadgeDisplayState.icon
    get() = when (this) {
        BadgeDisplayState.Earned -> Icons.Outlined.CheckCircle
        BadgeDisplayState.InProgress -> Icons.Outlined.HourglassBottom
        BadgeDisplayState.Locked -> Icons.Outlined.Lock
    }

private val BadgeDisplayState.labelKey
    get() = when (this) {
        BadgeDisplayState.Earned -> "badgeEarned"
        BadgeDisplayState.InProgress -> "badgeInProgress"
        BadgeDisplayState.Locked -> "badgeLocked"
    }

internal fun BadgeDisplayState.label(copy: ProductCopy, language: ProductLanguage): String =
    copy.text(labelKey, language)

@Composable
internal fun BadgeDisplayState.color() =
    when (this) {
        BadgeDisplayState.Earned -> BookclubThemeValues.colors.tertiary
        BadgeDisplayState.InProgress -> BookclubThemeValues.colors.primary
        BadgeDisplayState.Locked -> BookclubThemeValues.colors.onSurfaceVariant
    }

internal fun badgeAccessibilityLabel(
    copy: ProductCopy,
    language: ProductLanguage,
    item: BadgeDefinition,
    familyProgress: BadgeFamilyProgress? = null,
): String {
    val displayState = item.displayState(familyProgress)
    val details = mutableListOf(
        badgeTitle(copy, language, item),
        displayState.label(copy, language),
        badgeDescription(copy, language, item),
    )
    badgeCriterion(copy, language, item)?.let(details::add)
    badgeDetailProgress(copy, language, item, familyProgress)?.let(details::add)
    item.earnedAt?.let { badgeEarnedDate(copy, language, it)?.let(details::add) }
    return details.joinToString(". ")
}

internal fun badgeEarnedSummary(copy: ProductCopy, language: ProductLanguage, earned: Number, total: Number): String =
    copy.text("badgeEarnedSummary", language, parameters = mapOf("earned" to earned.toString(), "total" to total.toString()))

internal fun badgeCollectionHeader(copy: ProductCopy, language: ProductLanguage, earned: Int, total: Int): String {
    if (earned == 0) {
        return copy.text("badgeCollectionHeader", language, parameters = mapOf("earned" to "0", "total" to total.toString(), "remaining" to total.toString()))
    }
    val remaining = (total - earned).coerceAtLeast(0)
    return copy.text("badgeCollectionHeader", language, parameters = mapOf("earned" to earned.toString(), "total" to total.toString(), "remaining" to remaining.toString()))
}

internal fun badgeFamilyTitle(copy: ProductCopy, language: ProductLanguage, family: BadgeFamily): String =
    when (family.wireValue.trim().lowercase(Locale.ROOT)) {
        "first_events" -> copy.text("badgeFamilyTitle", language, variant = 1)
        "special", "specials" -> copy.text("badgeSpecialsTitle", language)
        "library_milestones" -> copy.text("badgeFamilyTitle", language, variant = 2)
        "reading_milestones" -> copy.text("badgeFamilyTitle", language, variant = 3)
        "duration" -> copy.text("badgeFamilyTitle", language, variant = 4)
        "streak_milestones" -> copy.text("badgeFamilyTitle", language, variant = 5)
        else -> family.wireValue
    }

internal fun badgeFamilyProgress(
    copy: ProductCopy,
    language: ProductLanguage,
    family: BadgeFamily,
    progress: BadgeFamilyProgress,
    itemCount: Int,
): String {
    if (family.wireValue == "first_events" && progress.current != null) {
        return badgeEarnedSummary(copy, language, progress.current, itemCount)
    }
    return when {
        progress.current == null -> copy.text("badgeFamilyProgress", language, variant = 1)
        progress.nextThreshold != null -> copy.text(
            "badgeFamilyProgress",
            language,
            parameters = mapOf("current" to progress.current.toString(), "next" to progress.nextThreshold.toString()),
        )
        else -> copy.text("badgeFamilyProgress", language, variant = 3, parameters = mapOf("current" to progress.current.toString()))
    }
}

internal fun badgeDetailProgress(
    copy: ProductCopy,
    language: ProductLanguage,
    item: BadgeDefinition,
    familyProgress: BadgeFamilyProgress?,
): String? {
    if (item.earnedAt?.let { runCatching { Instant.parse(it) }.getOrNull() } != null) {
        return badgeEarnedDate(copy, language, item.earnedAt)
    }
    if (item.displayState(familyProgress) != BadgeDisplayState.InProgress) return null
    val current = familyProgress?.current
    val threshold = item.threshold
    return if (current != null && threshold != null && threshold > current) {
        copy.text("badgeProgress", language, parameters = mapOf("current" to current.toString(), "threshold" to threshold.toString()))
    } else {
        null
    }
}

internal fun badgeEarnedDate(copy: ProductCopy, language: ProductLanguage, earnedAt: String?): String? {
    val instant = earnedAt?.let { runCatching { Instant.parse(it) }.getOrNull() } ?: return null
    val locale = if (language == ProductLanguage.PortugueseBR) Locale.forLanguageTag("pt-BR") else Locale.US
    val date = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)
        .withLocale(locale)
        .format(instant.atZone(ZoneId.systemDefault()))
    return copy.text(
        "badgeEarnedDate",
        language,
        parameters = mapOf("formatter.string(from: date)" to date),
    )
}

internal fun List<BadgeDefinition>.groupedByFamily(): List<Pair<BadgeFamily, List<BadgeDefinition>>> {
    val groups = linkedMapOf<BadgeFamily, MutableList<BadgeDefinition>>()
    for (item in this) {
        val family = BadgeFamily.fromWire(item.family.wireValue)
        groups.getOrPut(family) { mutableListOf() }.add(item)
    }
    fun order(family: BadgeFamily): Int = when (family) {
        BadgeFamily.FirstEvents -> 0
        BadgeFamily.Specials -> 1
        BadgeFamily.LibraryMilestones -> 2
        BadgeFamily.ReadingMilestones -> 3
        BadgeFamily.Duration -> 4
        BadgeFamily.StreakMilestones -> 5
        else -> 6
    }
    return groups.entries
        .mapIndexed { index, entry -> index to (entry.key to entry.value) }
        .sortedWith(compareBy({ order(it.second.first) }, { it.first }))
        .map { it.second }
}

internal fun List<BadgeDefinition>.earned(): List<BadgeDefinition> =
    withIndex()
        .filter { it.value.earnedAt != null }
        .sortedWith(
            compareByDescending<IndexedValue<BadgeDefinition>> {
                it.value.earnedAt?.let { value -> runCatching { Instant.parse(value) }.getOrNull() }
            }.thenBy { it.index }.thenBy { it.value.id }
        )
        .map { it.value }
