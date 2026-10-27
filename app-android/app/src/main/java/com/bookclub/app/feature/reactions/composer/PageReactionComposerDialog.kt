package com.bookclub.app.feature.reactions.composer

import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.selected
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.reactions.*
import com.bookclub.app.feature.clubs.models.ClubBookAudienceOption
import com.bookclub.app.feature.reactions.models.PageReactionComposerAudience
import com.bookclub.app.feature.reactions.models.PageReactionComposerSeed
import com.bookclub.app.feature.reactions.models.PageReactionComposerStep
import com.bookclub.app.feature.reactions.models.pageReactionDraftContent

@Composable
internal fun PageReactionComposerDialog(
    pageCount: Long,
    audienceOptions: List<ClubBookAudienceOption>,
    audienceOptionsLoading: Boolean,
    audienceOptionsLoaded: Boolean,
    audienceOptionsError: String?,
    onRetryAudience: () -> Unit,
    errorMessage: String?,
    isSaving: Boolean,
    copy: ProductCopy,
    language: ProductLanguage,
    onDismiss: () -> Unit,
    onPublish: (Long, PageReactionContentInput, PageReactionVisibility, List<String>) -> Unit,
    seed: PageReactionComposerSeed = PageReactionComposerSeed(),
) {
    val focusManager = LocalFocusManager.current
    val textFocusRequester = remember { FocusRequester() }
    val pageFocusRequester = remember { FocusRequester() }
    var step by remember(seed) { mutableStateOf(seed.step) }
    var audience by remember(seed) { mutableStateOf(seed.audience) }
    var selectedClubBookIDs by remember { mutableStateOf<Set<String>>(emptySet()) }
    var startPage by remember(seed) {
        mutableStateOf(
            seed.startPage.ifEmpty {
                if (seed.step == PageReactionComposerStep.Pages) "1" else ""
            },
        )
    }
    var text by remember(seed) { mutableStateOf(seed.text) }
    var emoji by remember(seed) { mutableStateOf(seed.emoji) }
    var emojiPickerOpen by remember { mutableStateOf(false) }
    var didSubmit by remember { mutableStateOf(false) }
    var personalizedPickerOpen by remember { mutableStateOf(false) }
    var personalizedDraft by remember { mutableStateOf<Set<String>>(emptySet()) }
    val composerScrollState = rememberScrollState()

    fun dismissComposer() {
        if (!isSaving) {
            onDismiss()
        }
    }

    val parsedStart = startPage.toLongOrNull()
    val pagesValid = parsedStart != null && parsedStart > 0L && parsedStart <= pageCount
    // A failed audience load keeps Personalized visible so the user can retry and still choose
    // the private path. Hide that branch only after a successful empty result.
    val personalizedAvailable = !audienceOptionsLoaded || audienceOptions.isNotEmpty() || audienceOptionsError != null
    val eligibleClubBookIDs = audienceOptions.map { it.clubBookID }.toSet()
    val validSelectedClubBookIDs = selectedClubBookIDs.intersect(eligibleClubBookIDs)
    val audienceIsValid = audience != PageReactionComposerAudience.Personalized ||
        (audienceOptionsLoaded && !audienceOptionsLoading && audienceOptionsError == null && validSelectedClubBookIDs.isNotEmpty())
    val content = pageReactionDraftContent(text, emoji)
    val contentValid = content != null
    val canContinue = when (step) {
        PageReactionComposerStep.Audience -> audienceIsValid
        PageReactionComposerStep.Pages -> pagesValid
        PageReactionComposerStep.Compose -> contentValid
        PageReactionComposerStep.Review -> audienceIsValid && pagesValid && contentValid && !isSaving && !didSubmit
    }
    val visibility = when (audience) {
        PageReactionComposerAudience.OnlyYou -> PageReactionVisibility.Private
        PageReactionComposerAudience.Everyone -> PageReactionVisibility.AllClubs
        PageReactionComposerAudience.Personalized -> PageReactionVisibility.Club
    }
    val clubBookIDs = if (audience == PageReactionComposerAudience.Personalized) {
        validSelectedClubBookIDs.sorted()
    } else {
        emptyList()
    }

    LaunchedEffect(isSaving) {
        if (!isSaving) didSubmit = false
    }
    LaunchedEffect(audienceOptionsLoaded, audienceOptions) {
        if (audienceOptionsLoaded && audienceOptions.isEmpty() &&
            audience == PageReactionComposerAudience.Personalized
        ) {
            audience = PageReactionComposerAudience.OnlyYou
            selectedClubBookIDs = emptySet()
        }
        selectedClubBookIDs = selectedClubBookIDs.intersect(audienceOptions.map { it.clubBookID }.toSet())
        personalizedDraft = personalizedDraft.intersect(audienceOptions.map { it.clubBookID }.toSet())
    }
    LaunchedEffect(step) {
        composerScrollState.scrollTo(0)
        if (step == PageReactionComposerStep.Pages) {
            if (startPage.isEmpty()) startPage = "1"
            pageFocusRequester.requestFocus()
        }
    }

    PageReactionComposerFrame(onDismissRequest = ::dismissComposer) {
        PageReactionComposerHeader(
            step = step,
            isSaving = isSaving,
            copy = copy,
            language = language,
            onBack = { step = PageReactionComposerStep.entries[step.ordinal - 1] },
            onClose = ::dismissComposer,
        )
        PageReactionComposerBody(
            scrollState = composerScrollState,
            errorMessage = errorMessage,
        ) {
            when (step) {
                PageReactionComposerStep.Audience -> PageReactionComposerAudienceStep(
                    audience = audience,
                    audienceOptions = audienceOptions,
                    audienceOptionsLoading = audienceOptionsLoading,
                    audienceOptionsLoaded = audienceOptionsLoaded,
                    audienceOptionsError = audienceOptionsError,
                    personalizedAvailable = personalizedAvailable,
                    validSelectedClubBookIDs = validSelectedClubBookIDs,
                    enabled = !isSaving,
                    copy = copy,
                    language = language,
                    onSelectOnlyYou = {
                        audience = PageReactionComposerAudience.OnlyYou
                        selectedClubBookIDs = emptySet()
                    },
                    onSelectEveryone = {
                        audience = PageReactionComposerAudience.Everyone
                        selectedClubBookIDs = emptySet()
                    },
                    onChoosePersonalized = {
                        personalizedDraft = validSelectedClubBookIDs
                        personalizedPickerOpen = true
                    },
                    onRetryAudience = onRetryAudience,
                )
                PageReactionComposerStep.Pages -> PageReactionComposerPagesStep(
                    pageCount = pageCount,
                    startPage = startPage,
                    parsedStart = parsedStart,
                    pagesValid = pagesValid,
                    enabled = !isSaving,
                    focusRequester = pageFocusRequester,
                    copy = copy,
                    language = language,
                    onStartPageChange = { startPage = it },
                )
                PageReactionComposerStep.Compose -> PageReactionComposerComposeStep(
                    text = text,
                    emoji = emoji,
                    characterCount = pageReactionCharacterCount(text, emoji),
                    enabled = !isSaving,
                    textFocusRequester = textFocusRequester,
                    copy = copy,
                    language = language,
                    onTextChange = { text = it },
                    onOpenEmoji = { emojiPickerOpen = true },
                )
                PageReactionComposerStep.Review -> PageReactionComposerReviewStep(
                    audience = audience,
                    selectedClubBookIDs = selectedClubBookIDs,
                    audienceOptions = audienceOptions,
                    parsedStart = parsedStart,
                    content = content,
                    enabled = !isSaving,
                    copy = copy,
                    language = language,
                    onEdit = { step = it },
                )
            }
        }
        PageReactionComposerFooter(
            step = step,
            enabled = canContinue,
            isSaving = isSaving,
            copy = copy,
            language = language,
            onClick = {
                if (step == PageReactionComposerStep.Review) {
                    val start = parsedStart
                    val draft = content
                    if (canContinue && start != null && draft != null && !didSubmit) {
                        didSubmit = true
                        onPublish(start, draft, visibility, clubBookIDs)
                    }
                } else {
                    step = PageReactionComposerStep.entries[step.ordinal + 1]
                }
            },
        )
    }

    if (emojiPickerOpen) {
        PageReactionComposerEmojiPicker(
            copy = copy,
            language = language,
            selected = emoji,
            onSelect = { chosen ->
                emoji = chosen
                text = limitedPageReactionText(text, chosen)
                emojiPickerOpen = false
            },
            onClear = {
                emoji = null
                emojiPickerOpen = false
            },
            onDismiss = { emojiPickerOpen = false },
        )
    }

    if (personalizedPickerOpen) {
        PageReactionPersonalizedClubPickerDialog(
            options = audienceOptions,
            initialSelection = personalizedDraft,
            isLoading = audienceOptionsLoading,
            loaded = audienceOptionsLoaded,
            errorMessage = audienceOptionsError,
            onRetry = onRetryAudience,
            copy = copy,
            language = language,
            onDismiss = { personalizedPickerOpen = false },
            onDone = { selected ->
                selectedClubBookIDs = selected.intersect(audienceOptions.map { it.clubBookID }.toSet())
                audience = PageReactionComposerAudience.Personalized
                personalizedPickerOpen = false
            },
        )
    }
}
