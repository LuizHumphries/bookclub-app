package com.bookclub.app.feature.reactions.state

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import com.bookclub.app.core.product.reactions.ReactionsScope

/** Falls back to the personal scope when the Club choice disappears. */
@Composable
internal fun ReactionsScopeFallbackEffect(
    hasClubChoice: Boolean,
    userBookId: String?,
    scope: ReactionsScope,
    hasPersonalScope: Boolean,
    onFallbackToYours: () -> Unit,
) {
    LaunchedEffect(hasClubChoice, userBookId) {
        if (!hasClubChoice && scope == ReactionsScope.Club && hasPersonalScope) {
            onFallbackToYours()
        }
    }
}

/** Closes the legacy reaction composer after an observed successful save. */
@Composable
internal fun ReactionComposerSubmissionEffects(
    composer: ReactionsSubmissionState,
    isSaving: Boolean,
    error: String?,
    onSaved: () -> Unit,
) {
    LaunchedEffect(composer.open, isSaving, error) {
        if (!composer.open || !composer.submissionStarted || isSaving) return@LaunchedEffect
        if (composer.observedSaving) {
            composer.submissionStarted = false
            composer.observedSaving = false
            if (error == null) {
                composer.open = false
                onSaved()
            }
        }
    }

    LaunchedEffect(composer.open, composer.submissionStarted, isSaving) {
        if (composer.open && composer.submissionStarted && isSaving) {
            composer.observedSaving = true
        }
    }
}

/** Closes the PageReaction composer after an observed successful save. */
@Composable
internal fun PageReactionComposerSubmissionEffects(
    composer: ReactionsSubmissionState,
    isSaving: Boolean,
    error: String?,
    onSaved: () -> Unit,
) {
    LaunchedEffect(composer.open, composer.submissionStarted, isSaving, error) {
        if (composer.open && composer.submissionStarted && isSaving) {
            composer.observedSaving = true
        } else if (composer.open && composer.submissionStarted && composer.observedSaving &&
            !isSaving
        ) {
            composer.submissionStarted = false
            composer.observedSaving = false
            if (error == null) {
                composer.open = false
                onSaved()
            }
        }
    }
}
