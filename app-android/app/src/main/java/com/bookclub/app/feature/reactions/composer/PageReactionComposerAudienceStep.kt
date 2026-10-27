package com.bookclub.app.feature.reactions.composer

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.style.TextOverflow
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.reactions.*
import com.bookclub.app.feature.clubs.models.ClubBookAudienceOption
import com.bookclub.app.feature.reactions.models.PageReactionComposerAudience
import com.bookclub.app.ui.components.BookclubNotice
import com.bookclub.app.ui.components.BookclubTextButton
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun PageReactionComposerAudienceStep(
    audience: PageReactionComposerAudience,
    audienceOptions: List<ClubBookAudienceOption>,
    audienceOptionsLoading: Boolean,
    audienceOptionsLoaded: Boolean,
    audienceOptionsError: String?,
    personalizedAvailable: Boolean,
    validSelectedClubBookIDs: Set<String>,
    enabled: Boolean,
    copy: ProductCopy,
    language: ProductLanguage,
    onSelectOnlyYou: () -> Unit,
    onSelectEveryone: () -> Unit,
    onChoosePersonalized: () -> Unit,
    onRetryAudience: () -> Unit,
) {
    Text(copy.text("reactionsAudienceStep", language), style = BookclubThemeValues.type.headlineSmall)
    PageReactionComposerAudienceChoice(
        label = copy.text("reactionsAudienceOnlyYou", language),
        body = copy.text("reactionsAudienceOnlyYouBody", language),
        testTag = "reactions.audience.only-you",
        icon = Icons.Outlined.Lock,
        selected = audience == PageReactionComposerAudience.OnlyYou,
        enabled = enabled,
        accent = BookclubThemeValues.accents.clay,
        onClick = onSelectOnlyYou,
    )
    PageReactionComposerAudienceChoice(
        label = copy.text("reactionsAudienceEveryone", language),
        body = copy.text("reactionsAudienceEveryoneBody", language),
        testTag = "reactions.audience.everyone",
        icon = Icons.Outlined.Public,
        selected = audience == PageReactionComposerAudience.Everyone,
        enabled = enabled,
        accent = BookclubThemeValues.accents.moss,
        onClick = onSelectEveryone,
    )
    if (personalizedAvailable) {
        PageReactionComposerAudienceChoice(
            label = copy.text("reactionsAudiencePersonalized", language),
            body = copy.text("reactionsAudiencePersonalizedBody", language),
            testTag = "reactions.audience.personalized",
            icon = Icons.Outlined.Groups,
            selected = audience == PageReactionComposerAudience.Personalized,
            enabled = enabled,
            accent = BookclubThemeValues.accents.amber,
            onClick = onChoosePersonalized,
        )
    }
    when {
        audienceOptionsLoading -> Text(
            copy.text("bookNoteAudienceLoading", language),
            style = BookclubThemeValues.type.bodyMedium,
        )
        audienceOptionsError != null -> {
            BookclubNotice(text = audienceOptionsError, isError = true)
            BookclubTextButton(
                label = copy.text("reactionsAudienceRetry", language),
                onClick = onRetryAudience,
            )
        }
        audienceOptionsLoaded && audienceOptions.isEmpty() -> BookclubNotice(
            text = copy.text("reactionsAudienceNoEligibleClubs", language),
            isError = false,
        )
    }
    if (audience == PageReactionComposerAudience.Personalized && validSelectedClubBookIDs.isNotEmpty()) {
        Text(
            audienceOptions.filter { it.clubBookID in validSelectedClubBookIDs }
                .joinToString { it.clubName },
            style = BookclubThemeValues.type.labelSmall,
            color = BookclubThemeValues.accents.amber.ink,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
