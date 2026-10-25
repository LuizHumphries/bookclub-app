package com.bookclub.app.feature.reactions.models

import androidx.compose.material3.Text
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.clubs.ClubBookAudienceOption
import com.bookclub.app.core.product.clubs.ClubSummary
import com.bookclub.app.core.product.reactions.PAGE_REACTION_CHARACTER_LIMIT
import com.bookclub.app.core.product.reactions.PageReactionContentInput
import com.bookclub.app.core.product.reactions.pageReactionCharacterCount

internal fun pageReactionAudienceRows(
    allClubs: List<ClubSummary>,
    options: List<ClubBookAudienceOption>,
): List<PageReactionAudienceClubRow> {
    val optionByClub = options.associateBy { it.clubId }
    val summaryRows = allClubs.map { summary ->
        PageReactionAudienceClubRow(
            id = summary.club.id,
            name = summary.club.visibleName ?: summary.club.name,
            isRestricted = summary.club.isRestricted,
            option = optionByClub[summary.club.id],
        )
    }
    val knownIDs = summaryRows.mapTo(mutableSetOf(), PageReactionAudienceClubRow::id)
    val optionRows = options.filterNot { it.clubId in knownIDs }.map { option ->
        PageReactionAudienceClubRow(
            id = option.clubId,
            name = option.clubName,
            isRestricted = false,
            option = option,
        )
    }
    return (summaryRows + optionRows).sortedBy { it.name.lowercase() }
}

internal fun pageReactionAudienceSummary(
    audience: PageReactionComposerAudience,
    selectedIDs: Set<String>,
    options: List<ClubBookAudienceOption>,
    copy: ProductCopy,
    language: ProductLanguage,
): String = when (audience) {
    PageReactionComposerAudience.OnlyYou -> copy.text("reactionsAudienceOnlyYou", language)
    PageReactionComposerAudience.Everyone -> copy.text("reactionsAudienceEveryone", language)
    PageReactionComposerAudience.Personalized -> {
        val names = options.filter { it.clubBookId in selectedIDs }.map { it.clubName }
        if (names.isEmpty()) copy.text("reactionsAudiencePersonalized", language)
        else "${copy.text("reactionsAudiencePersonalized", language)}: ${names.joinToString(", ")}"
    }
}

/** Text plus at most one emoji, or a lone emoji; 200 code points in all (matches iOS). */
internal fun pageReactionDraftContent(text: String, emoji: String?): PageReactionContentInput? {
    val value = text.trim()
    val chosen = emoji?.takeIf(String::isNotEmpty)
    if (pageReactionCharacterCount(value, chosen) > PAGE_REACTION_CHARACTER_LIMIT) return null
    return when {
        value.isEmpty() && chosen == null -> null
        value.isEmpty() -> PageReactionContentInput.Emoji(chosen!!)
        else -> PageReactionContentInput.Text(value, chosen)
    }
}
