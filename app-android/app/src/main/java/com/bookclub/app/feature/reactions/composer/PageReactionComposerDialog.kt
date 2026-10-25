package com.bookclub.app.feature.reactions.composer

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.selected
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.clubs.*
import com.bookclub.app.core.product.reactions.*
import com.bookclub.app.feature.reactions.models.PageReactionComposerAudience
import com.bookclub.app.feature.reactions.models.PageReactionComposerSeed
import com.bookclub.app.feature.reactions.models.PageReactionComposerStep
import com.bookclub.app.feature.reactions.models.PageReactionMediaKind
import com.bookclub.app.feature.reactions.models.PickedPageReactionMedia
import com.bookclub.app.feature.reactions.models.beginPageReactionMediaImport
import com.bookclub.app.feature.reactions.models.pageReactionDraftContent
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

@Composable
internal fun PageReactionComposerDialog(
    pageCount: Int,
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
    onPublish: (Int, PageReactionContentInput, PageReactionVisibility, List<String>) -> Unit,
    seed: PageReactionComposerSeed = PageReactionComposerSeed(),
    // Reaction media was removed from the contract (API 2.5A); 2.5C deletes the media code.
    enableMediaPickers: Boolean = false,
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val textFocusRequester = remember { FocusRequester() }
    val pageFocusRequester = remember { FocusRequester() }
    val coroutineScope = rememberCoroutineScope()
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
    var altText by remember(seed) { mutableStateOf(seed.altText) }
    var media by remember(seed) {
        mutableStateOf(
            seed.mediaBytes?.let { bytes ->
                PickedPageReactionMedia(
                    kind = if (seed.mediaIsGif) PageReactionMediaKind.Gif else PageReactionMediaKind.Image,
                    mimeType = seed.mediaMimeType,
                    bytes = bytes,
                    preview = null,
                )
            }
        )
    }
    var mediaError by remember { mutableStateOf<String?>(null) }
    var isImportingMedia by remember { mutableStateOf(false) }
    var importGeneration by remember { mutableIntStateOf(0) }
    var importJob by remember { mutableStateOf<Job?>(null) }
    var didSubmit by remember { mutableStateOf(false) }
    var personalizedPickerOpen by remember { mutableStateOf(false) }
    var personalizedDraft by remember { mutableStateOf<Set<String>>(emptySet()) }
    val composerScrollState = rememberScrollState()

    val imagePicker = if (enableMediaPickers) {
        rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            uri?.let { beginPageReactionMediaImport(
                context = context,
                uri = it,
                requestedKind = PageReactionMediaKind.Image,
                copy = copy,
                language = language,
                generation = importGeneration + 1,
                currentGeneration = { importGeneration },
                setGeneration = { importGeneration = it },
                currentJob = { importJob },
                setJob = { importJob = it },
                scope = coroutineScope,
                setMedia = { media = it },
                setError = { mediaError = it },
                setLoading = { isImportingMedia = it },
                clearText = {},
            ) }
        }
    } else {
        null
    }
    val gifPicker = if (enableMediaPickers) {
        rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            uri?.let { beginPageReactionMediaImport(
                context = context,
                uri = it,
                requestedKind = PageReactionMediaKind.Gif,
                copy = copy,
                language = language,
                generation = importGeneration + 1,
                currentGeneration = { importGeneration },
                setGeneration = { importGeneration = it },
                currentJob = { importJob },
                setJob = { importJob = it },
                scope = coroutineScope,
                setMedia = { media = it },
                setError = { mediaError = it },
                setLoading = { isImportingMedia = it },
                clearText = {},
            ) }
        }
    } else {
        null
    }

    fun invalidateMediaImport() {
        importGeneration += 1
        importJob?.cancel()
        importJob = null
        isImportingMedia = false
        media = null
        mediaError = null
    }

    fun dismissComposer() {
        if (!isSaving) {
            invalidateMediaImport()
            onDismiss()
        }
    }

    val parsedStart = startPage.toIntOrNull()
    val pagesValid = parsedStart != null && parsedStart > 0 && parsedStart <= pageCount
    // A failed audience load keeps Personalized visible so the user can retry and still choose
    // the private path. Hide that branch only after a successful empty result.
    val personalizedAvailable = !audienceOptionsLoaded || audienceOptions.isNotEmpty() || audienceOptionsError != null
    val eligibleClubBookIDs = audienceOptions.map { it.clubBookId }.toSet()
    val validSelectedClubBookIDs = selectedClubBookIDs.intersect(eligibleClubBookIDs)
    val audienceIsValid = audience != PageReactionComposerAudience.Personalized ||
        (audienceOptionsLoaded && !audienceOptionsLoading && audienceOptionsError == null && validSelectedClubBookIDs.isNotEmpty())
    val content = pageReactionDraftContent(media, text, altText)
    val contentValid = content != null && !isImportingMedia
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
        selectedClubBookIDs = selectedClubBookIDs.intersect(audienceOptions.map { it.clubBookId }.toSet())
        personalizedDraft = personalizedDraft.intersect(audienceOptions.map { it.clubBookId }.toSet())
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
            mediaError = mediaError,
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
                    altText = altText,
                    media = media,
                    isImportingMedia = isImportingMedia,
                    enabled = !isSaving,
                    textFocusRequester = textFocusRequester,
                    copy = copy,
                    language = language,
                    onTextChange = { text = it },
                    onAltTextChange = { altText = it },
                    showMediaPickers = enableMediaPickers,
                    onPickImage = { imagePicker?.launch("image/*") },
                    onPickGif = { gifPicker?.launch("image/gif") },
                    onRemoveMedia = {
                        invalidateMediaImport()
                        altText = ""
                    },
                )
                PageReactionComposerStep.Review -> PageReactionComposerReviewStep(
                    audience = audience,
                    selectedClubBookIDs = selectedClubBookIDs,
                    audienceOptions = audienceOptions,
                    parsedStart = parsedStart,
                    content = content,
                    media = media,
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
                selectedClubBookIDs = selected.intersect(audienceOptions.map { it.clubBookId }.toSet())
                audience = PageReactionComposerAudience.Personalized
                personalizedPickerOpen = false
            },
        )
    }
}
