package com.bookclub.app.feature.reactions.models

import android.util.Base64
import androidx.compose.material3.Text
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.clubs.ClubBookAudienceOption
import com.bookclub.app.core.product.clubs.ClubSummary
import com.bookclub.app.core.product.reactions.PageReactionContentInput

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

internal fun pageReactionDraftContent(
    media: PickedPageReactionMedia?,
    text: String,
    altText: String,
): PageReactionContentInput? {
    if (media != null) {
        val trimmedAlt = altText.trim()
        if (trimmedAlt.isEmpty() || trimmedAlt.codePointCount(0, trimmedAlt.length) > 300) return null
        val trimmedCaption = text.trim().takeIf(String::isNotEmpty)
        if (trimmedCaption != null && trimmedCaption.codePointCount(0, trimmedCaption.length) > 280) return null
        val dataUrl = "data:${media.mimeType};base64,${Base64.encodeToString(media.bytes, Base64.NO_WRAP)}"
        return when (media.kind) {
            PageReactionMediaKind.Image -> PageReactionContentInput.Image(dataUrl, trimmedAlt, trimmedCaption)
            PageReactionMediaKind.Gif -> PageReactionContentInput.Gif(dataUrl, trimmedAlt, trimmedCaption)
        }
    }
    val value = text.trim()
    if (value.isEmpty() || value.codePointCount(0, value.length) > 280) return null
    return if (isSingleRGIEmoji(value)) PageReactionContentInput.Emoji(value)
    else PageReactionContentInput.Text(value)
}

internal fun isSingleRGIEmoji(value: String): Boolean {
    if (value.codePointCount(0, value.length) != 1) return false
    val codePoint = value.codePointAt(0)
    return android.icu.lang.UCharacter.hasBinaryProperty(
        codePoint,
        android.icu.lang.UProperty.EMOJI_PRESENTATION,
    )
}
