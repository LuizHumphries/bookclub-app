package com.bookclub.app.feature.reactions.models

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PriorityHigh
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.QuestionMark
import androidx.compose.material.icons.outlined.VolunteerActivism
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.reactions.ReactionKind
import com.bookclub.app.core.product.reactions.ReactionProjection
import com.bookclub.app.core.product.reactions.ReactionsPrivacyFilter
import com.bookclub.app.core.product.reactions.ReactionsScope
import com.bookclub.app.core.product.userbook.UserBookAnnotationAudience
import com.bookclub.app.core.product.userbook.UserBookAnnotationVisibility
import com.bookclub.app.ui.theme.BookclubAccent
import com.bookclub.app.ui.theme.BookclubThemeValues

internal fun reactionsCountLabel(count: Int, copy: ProductCopy, language: ProductLanguage): String {
    val noun = copy.text(
        "reactionsCount",
        language,
        variant = if (count == 1) 1 else 2,
    )
    return "$count $noun"
}

internal fun reactionGlyph(reaction: ReactionKind): ImageVector = when (reaction) {
    ReactionKind.Excited -> Icons.Outlined.AutoAwesome
    ReactionKind.Moved -> Icons.Outlined.VolunteerActivism
    ReactionKind.Surprised -> Icons.Outlined.PriorityHigh
    ReactionKind.Confused -> Icons.Outlined.QuestionMark
    ReactionKind.Sad -> Icons.Outlined.Cloud
    is ReactionKind.Unknown -> Icons.Outlined.ChatBubbleOutline
}

@Composable
internal fun reactionAccent(reaction: ReactionKind): BookclubAccent = when (reaction) {
    ReactionKind.Excited -> BookclubThemeValues.accents.amber
    ReactionKind.Moved -> BookclubThemeValues.accents.clay
    ReactionKind.Surprised -> BookclubThemeValues.accents.sunset
    ReactionKind.Confused -> BookclubThemeValues.accents.lagoon
    ReactionKind.Sad -> BookclubThemeValues.accents.cobalt
    is ReactionKind.Unknown -> BookclubAccent(
        fill = BookclubThemeValues.colors.surfaceContainerHigh,
        ink = BookclubThemeValues.colors.onSurfaceVariant,
    )
}

internal fun reactionName(reaction: ReactionKind, copy: ProductCopy, language: ProductLanguage): String = when (reaction) {
    ReactionKind.Excited -> copy.text("reactionExcited", language)
    ReactionKind.Moved -> copy.text("reactionMoved", language)
    ReactionKind.Surprised -> copy.text("reactionSurprised", language)
    ReactionKind.Confused -> copy.text("reactionConfused", language)
    ReactionKind.Sad -> copy.text("reactionSad", language)
    is ReactionKind.Unknown -> copy.text("reactionUnknown", language)
}

internal fun reactionRowAccessibilityLabel(
    row: ReactionProjection,
    scope: ReactionsScope,
    author: String,
    copy: ProductCopy,
    language: ProductLanguage,
): String {
    val page = row.page?.let { copy.text("reactionsPage", language, parameters = mapOf("page" to it.toString())) }
        ?: copy.text("reactionsWholeBook", language)
    val visibleAuthor = if (scope == ReactionsScope.Club) author else copy.text("reactionsYou", language)
    return listOf(visibleAuthor, reactionName(row.reaction, copy, language), page).joinToString(", ")
}

internal fun reactionRowAccessibilityValue(
    row: ReactionProjection,
    scope: ReactionsScope,
    copy: ProductCopy,
    language: ProductLanguage,
): String {
    val values = mutableListOf(
        copy.text(
            if (row.text.isNullOrBlank()) "reactionsCommentaryAbsent" else "reactionsCommentaryPresent",
            language,
        ),
    )
    if (scope == ReactionsScope.Club) {
        row.audience?.let { audience -> values += audienceLabel(audience, copy, language) }
    } else {
        row.audience?.let { audience -> values += audienceLabel(audience, copy, language) }
    }
    return values.joinToString(", ")
}

internal fun audienceLabel(
    audience: UserBookAnnotationAudience,
    copy: ProductCopy,
    language: ProductLanguage,
): String = when (audience.visibility) {
    UserBookAnnotationVisibility.AllClubs -> copy.text("bookNoteAudienceAllClubs", language)
    UserBookAnnotationVisibility.Club -> copy.text("bookNoteAudiencePerClub", language)
    UserBookAnnotationVisibility.Private,
    UserBookAnnotationVisibility.Unknown -> copy.text("bookNoteAudiencePrivate", language)
}

internal fun audienceIcon(audience: UserBookAnnotationAudience) = when (audience.visibility) {
    UserBookAnnotationVisibility.AllClubs -> Icons.Outlined.Public
    UserBookAnnotationVisibility.Club -> Icons.Outlined.Groups
    UserBookAnnotationVisibility.Private, UserBookAnnotationVisibility.Unknown -> Icons.Outlined.Lock
}

@Composable
internal fun audienceAccent(audience: UserBookAnnotationAudience): BookclubAccent = when (audience.visibility) {
    UserBookAnnotationVisibility.AllClubs -> BookclubThemeValues.accents.moss
    UserBookAnnotationVisibility.Club -> BookclubThemeValues.accents.amber
    UserBookAnnotationVisibility.Private, UserBookAnnotationVisibility.Unknown -> BookclubThemeValues.accents.cobalt
}

internal fun privacyIcon(filter: ReactionsPrivacyFilter) = when (filter) {
    ReactionsPrivacyFilter.All -> Icons.Outlined.Public
    ReactionsPrivacyFilter.Shared -> Icons.Outlined.Groups
    ReactionsPrivacyFilter.Private -> Icons.Outlined.Lock
}

@Composable
internal fun privacyAccent(filter: ReactionsPrivacyFilter): BookclubAccent? = when (filter) {
    ReactionsPrivacyFilter.All -> BookclubThemeValues.accents.amber
    ReactionsPrivacyFilter.Shared -> BookclubThemeValues.accents.moss
    ReactionsPrivacyFilter.Private -> BookclubThemeValues.accents.cobalt
}

internal fun privacyLabel(filter: ReactionsPrivacyFilter, copy: ProductCopy, language: ProductLanguage): String = when (filter) {
    ReactionsPrivacyFilter.All -> copy.text("reactionsFilterAll", language)
    ReactionsPrivacyFilter.Shared -> copy.text("reactionsFilterShared", language)
    ReactionsPrivacyFilter.Private -> copy.text("reactionsFilterPrivate", language)
}
