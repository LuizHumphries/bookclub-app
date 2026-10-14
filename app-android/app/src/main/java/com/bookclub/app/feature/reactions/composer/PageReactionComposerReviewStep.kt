package com.bookclub.app.feature.reactions.composer

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.clubs.*
import com.bookclub.app.core.product.reactions.*
import com.bookclub.app.feature.reactions.models.PageReactionComposerAudience
import com.bookclub.app.feature.reactions.models.PageReactionComposerStep
import com.bookclub.app.feature.reactions.models.PickedPageReactionMedia
import com.bookclub.app.feature.reactions.models.pageReactionAudienceSummary
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun PageReactionComposerReviewStep(
    audience: PageReactionComposerAudience,
    selectedClubBookIDs: Set<String>,
    audienceOptions: List<ClubBookAudienceOption>,
    parsedStart: Int?,
    content: PageReactionContentInput?,
    media: PickedPageReactionMedia?,
    enabled: Boolean,
    copy: ProductCopy,
    language: ProductLanguage,
    onEdit: (PageReactionComposerStep) -> Unit,
) {
    Text(copy.text("reactionsReviewStep", language), style = BookclubThemeValues.type.headlineSmall)
    PageReactionReviewCard(
        label = copy.text("reactionsAudienceStep", language),
        editLabel = copy.text("reactionsEdit", language),
        enabled = enabled,
        centerEditWithSummary = true,
        onEdit = { onEdit(PageReactionComposerStep.Audience) },
    ) {
        Text(
            pageReactionAudienceSummary(audience, selectedClubBookIDs, audienceOptions, copy, language),
            style = BookclubThemeValues.type.bodyLarge,
        )
    }
    PageReactionReviewCard(
        label = copy.text("reactionsPagesStep", language),
        editLabel = copy.text("reactionsEdit", language),
        enabled = enabled,
        centerEditWithSummary = true,
        onEdit = { onEdit(PageReactionComposerStep.Pages) },
    ) {
        parsedStart?.let { start ->
            Text(
                copy.text("reactionsPage", language, parameters = mapOf("page" to start.toString())),
                style = BookclubThemeValues.type.bodyLarge,
            )
        }
    }
    PageReactionReviewCard(
        label = copy.text("reactionsComposeStep", language),
        editLabel = copy.text("reactionsEdit", language),
        enabled = enabled,
        onEdit = { onEdit(PageReactionComposerStep.Compose) },
    ) {
        content?.let { draft ->
            PageReactionDraftSummary(
                content = draft,
                media = media,
                copy = copy,
                language = language,
            )
        }
    }
}
