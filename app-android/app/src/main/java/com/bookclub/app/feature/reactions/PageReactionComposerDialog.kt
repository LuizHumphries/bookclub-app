package com.bookclub.app.feature.reactions

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Image as ImageIcon
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Movie as MovieIcon
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.ClubBookAudienceOption
import com.bookclub.app.core.product.PageReactionContentInput
import com.bookclub.app.core.product.PageReactionVisibility
import com.bookclub.app.core.product.takeCodePoints
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonSize
import com.bookclub.app.ui.components.BookclubButtonVariant
import com.bookclub.app.ui.components.BookclubNotice
import com.bookclub.app.ui.components.BookclubTextButton
import com.bookclub.app.ui.theme.BookclubIconSize
import com.bookclub.app.ui.theme.BookclubRadius
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues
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
    enableMediaPickers: Boolean = true,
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

    Dialog(
        onDismissRequest = ::dismissComposer,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = BookclubThemeValues.colors.surface,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .safeDrawingPadding()
                    .imePadding(),
            ) {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = BookclubSpace.pageHorizontalInset)
                        .padding(top = BookclubSpace.s1),
                ) {
                    val stackHeader = maxWidth < BookclubSpace.s6 * 8 ||
                        LocalDensity.current.fontScale > 1f
                    if (stackHeader) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(BookclubSpace.micro),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                if (step != PageReactionComposerStep.Audience) {
                                    IconButton(
                                        enabled = !isSaving,
                                        onClick = { step = PageReactionComposerStep.entries[step.ordinal - 1] },
                                        modifier = Modifier.semantics {
                                            contentDescription = copy.text("reactionsBack", language)
                                        },
                                    ) {
                                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = null)
                                    }
                                }
                                Spacer(Modifier.weight(1f))
                                Text(
                                    "${step.ordinal + 1} / ${PageReactionComposerStep.entries.size}",
                                    style = BookclubThemeValues.type.labelSmall,
                                    color = BookclubThemeValues.colors.onSurfaceVariant,
                                )
                                IconButton(
                                    enabled = !isSaving,
                                    onClick = ::dismissComposer,
                                    modifier = Modifier.semantics {
                                        contentDescription = copy.text("bookCancel", language)
                                    },
                                ) {
                                    Icon(Icons.Outlined.Close, contentDescription = null)
                                }
                            }
                            Text(
                                copy.text("reactionsComposerTitle", language),
                                modifier = Modifier.fillMaxWidth(),
                                style = BookclubThemeValues.type.headlineMedium,
                                color = BookclubThemeValues.colors.onSurface,
                            )
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (step != PageReactionComposerStep.Audience) {
                                IconButton(
                                    enabled = !isSaving,
                                    onClick = { step = PageReactionComposerStep.entries[step.ordinal - 1] },
                                    modifier = Modifier.semantics {
                                        contentDescription = copy.text("reactionsBack", language)
                                    },
                                ) {
                                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = null)
                                }
                            }
                            Text(
                                copy.text("reactionsComposerTitle", language),
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = BookclubSpace.s1),
                                style = BookclubThemeValues.type.headlineMedium,
                                color = BookclubThemeValues.colors.onSurface,
                            )
                            Text(
                                "${step.ordinal + 1} / ${PageReactionComposerStep.entries.size}",
                                style = BookclubThemeValues.type.labelSmall,
                                color = BookclubThemeValues.colors.onSurfaceVariant,
                            )
                            IconButton(
                                enabled = !isSaving,
                                onClick = ::dismissComposer,
                                modifier = Modifier.semantics {
                                    contentDescription = copy.text("bookCancel", language)
                                },
                            ) {
                                Icon(Icons.Outlined.Close, contentDescription = null)
                            }
                        }
                    }
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(composerScrollState)
                        .padding(horizontal = BookclubSpace.pageHorizontalInset)
                        .padding(top = BookclubSpace.stackLg, bottom = BookclubSpace.stackSm),
                    verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
                ) {
                errorMessage?.let { BookclubNotice(text = it, isError = true) }
                mediaError?.let { BookclubNotice(text = it, isError = true) }
                when (step) {
                    PageReactionComposerStep.Audience -> {
                        Text(copy.text("reactionsAudienceStep", language), style = BookclubThemeValues.type.headlineSmall)
                        PageReactionComposerAudienceChoice(
                            label = copy.text("reactionsAudienceOnlyYou", language),
                            body = copy.text("reactionsAudienceOnlyYouBody", language),
                            testTag = "reactions.audience.only-you",
                            icon = Icons.Outlined.Lock,
                            selected = audience == PageReactionComposerAudience.OnlyYou,
                            enabled = !isSaving,
                            accent = BookclubThemeValues.accents.clay,
                            onClick = {
                                audience = PageReactionComposerAudience.OnlyYou
                                selectedClubBookIDs = emptySet()
                            },
                        )
                        PageReactionComposerAudienceChoice(
                            label = copy.text("reactionsAudienceEveryone", language),
                            body = copy.text("reactionsAudienceEveryoneBody", language),
                            testTag = "reactions.audience.everyone",
                            icon = Icons.Outlined.Public,
                            selected = audience == PageReactionComposerAudience.Everyone,
                            enabled = !isSaving,
                            accent = BookclubThemeValues.accents.moss,
                            onClick = {
                                audience = PageReactionComposerAudience.Everyone
                                selectedClubBookIDs = emptySet()
                            },
                        )
                        if (personalizedAvailable) {
                            PageReactionComposerAudienceChoice(
                                label = copy.text("reactionsAudiencePersonalized", language),
                                body = copy.text("reactionsAudiencePersonalizedBody", language),
                                testTag = "reactions.audience.personalized",
                                icon = Icons.Outlined.Groups,
                                selected = audience == PageReactionComposerAudience.Personalized,
                                enabled = !isSaving,
                                accent = BookclubThemeValues.accents.amber,
                                onClick = {
                                    personalizedDraft = validSelectedClubBookIDs
                                    personalizedPickerOpen = true
                                },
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
                                audienceOptions.filter { it.clubBookId in validSelectedClubBookIDs }
                                    .joinToString { it.clubName },
                                style = BookclubThemeValues.type.labelSmall,
                                color = BookclubThemeValues.accents.amber.ink,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    PageReactionComposerStep.Pages -> {
                        Text(copy.text("reactionsPagesStep", language), style = BookclubThemeValues.type.headlineSmall)
                        Text(
                            copy.text(
                                "reactionsPageBounds",
                                language,
                                parameters = mapOf("count" to pageCount.toString()),
                            ),
                            style = BookclubThemeValues.type.bodyMedium,
                            color = BookclubThemeValues.colors.onSurfaceVariant,
                        )
                        PageReactionNumberField(
                            label = copy.text("reactionsPagePlaceholder", language),
                            value = startPage,
                            onValueChange = { startPage = it.filter(Char::isDigit).take(8) },
                            isError = startPage.isNotBlank() && (parsedStart == null || parsedStart !in 1..pageCount),
                            enabled = !isSaving,
                            accent = BookclubThemeValues.accents.amber,
                            prominent = true,
                            focusRequester = pageFocusRequester,
                        )
                        if (startPage.isNotBlank() && !pagesValid) {
                            Text(copy.text("reactionsPageInvalid", language), color = BookclubThemeValues.colors.error)
                        }
                    }
                    PageReactionComposerStep.Compose -> {
                        Text(copy.text("reactionsComposeStep", language), style = BookclubThemeValues.type.headlineSmall)
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(BookclubRadius.small),
                            color = BookclubThemeValues.colors.surfaceContainerLowest,
                            border = BorderStroke(BookclubRadius.hairline, BookclubThemeValues.colors.outlineVariant),
                        ) {
                            Column {
                                BasicTextField(
                                    value = text,
                                    onValueChange = { text = it.takeCodePoints(280) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("reactions.compose.text")
                                        .focusRequester(textFocusRequester),
                                    textStyle = BookclubThemeValues.type.bodyLarge.copy(
                                        color = BookclubThemeValues.colors.onSurface,
                                    ),
                                    enabled = !isSaving && !isImportingMedia,
                                    minLines = 3,
                                    maxLines = 8,
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Default),
                                    keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                                    decorationBox = { innerTextField ->
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = BookclubSpace.s2, vertical = BookclubSpace.s2),
                                        ) {
                                            if (text.isEmpty()) {
                                                Text(
                                                    if (media != null) copy.text("reactionsMediaCaption", language)
                                                    else copy.text("reactionsComposePlaceholder", language),
                                                    style = BookclubThemeValues.type.bodyLarge,
                                                    color = BookclubThemeValues.colors.outline,
                                                )
                                            }
                                            innerTextField()
                                        }
                                    },
                                )
                                HorizontalDivider(color = BookclubThemeValues.colors.outlineVariant)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = BookclubSpace.s1, vertical = BookclubSpace.micro),
                                    horizontalArrangement = Arrangement.spacedBy(BookclubSpace.micro),
                                ) {
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = BookclubSpace.minimumTouchTarget)
                                            .clickable(
                                                enabled = !isSaving && !isImportingMedia,
                                                role = Role.Button,
                                                onClick = { imagePicker?.launch("image/*") },
                                            )
                                            .semantics {
                                                contentDescription = copy.text("reactionsAddImage", language)
                                            },
                                        shape = RoundedCornerShape(BookclubRadius.pill),
                                        color = BookclubThemeValues.accents.lagoon.fill,
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxSize().padding(horizontal = BookclubSpace.s1),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Center,
                                        ) {
                                            Icon(
                                                Icons.Outlined.ImageIcon,
                                                contentDescription = null,
                                                tint = BookclubThemeValues.accents.lagoon.ink,
                                            )
                                            Text(
                                                copy.text("reactionsAddImage", language),
                                                modifier = Modifier.padding(start = BookclubSpace.micro),
                                                style = BookclubThemeValues.type.labelSmall,
                                                color = BookclubThemeValues.accents.lagoon.ink,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = BookclubSpace.minimumTouchTarget)
                                            .clickable(
                                                enabled = !isSaving && !isImportingMedia,
                                                role = Role.Button,
                                                onClick = { gifPicker?.launch("image/gif") },
                                            )
                                            .semantics {
                                                contentDescription = copy.text("reactionsAddGIF", language)
                                            },
                                        shape = RoundedCornerShape(BookclubRadius.pill),
                                        color = BookclubThemeValues.accents.sunset.fill,
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxSize().padding(horizontal = BookclubSpace.s1),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Center,
                                        ) {
                                            Icon(
                                                Icons.Outlined.MovieIcon,
                                                contentDescription = null,
                                                tint = BookclubThemeValues.accents.sunset.ink,
                                            )
                                            Text(
                                                copy.text("reactionsAddGIF", language),
                                                modifier = Modifier.padding(start = BookclubSpace.micro),
                                                style = BookclubThemeValues.type.labelSmall,
                                                color = BookclubThemeValues.accents.sunset.ink,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        if (isImportingMedia) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(BookclubIconSize.medium))
                                Text(copy.text("reactionsMediaLoading", language), style = BookclubThemeValues.type.bodyMedium)
                            }
                        }
                        media?.let { selectedMedia ->
                            PageReactionPickedMediaPreview(
                                media = selectedMedia,
                                altText = altText,
                                copy = copy,
                                language = language,
                                onRemove = {
                                    invalidateMediaImport()
                                    altText = ""
                                },
                            )
                            OutlinedTextField(
                                value = altText,
                                onValueChange = { altText = it.takeCodePoints(300) },
                                modifier = Modifier.fillMaxWidth(),
                                label = { Text(copy.text("reactionsMediaAltText", language)) },
                                enabled = !isSaving && !isImportingMedia,
                                singleLine = true,
                                isError = altText.isNotBlank() && altText.trim().codePointCount(0, altText.trim().length) > 300,
                            )
                        }
                    }
                    PageReactionComposerStep.Review -> {
                        Text(copy.text("reactionsReviewStep", language), style = BookclubThemeValues.type.headlineSmall)
                        PageReactionReviewCard(
                            label = copy.text("reactionsAudienceStep", language),
                            editLabel = copy.text("reactionsEdit", language),
                            enabled = !isSaving,
                            centerEditWithSummary = true,
                            onEdit = { step = PageReactionComposerStep.Audience },
                        ) {
                            Text(
                                pageReactionAudienceSummary(audience, selectedClubBookIDs, audienceOptions, copy, language),
                                style = BookclubThemeValues.type.bodyLarge,
                            )
                        }
                        PageReactionReviewCard(
                            label = copy.text("reactionsPagesStep", language),
                            editLabel = copy.text("reactionsEdit", language),
                            enabled = !isSaving,
                            centerEditWithSummary = true,
                            onEdit = { step = PageReactionComposerStep.Pages },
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
                            enabled = !isSaving,
                            onEdit = { step = PageReactionComposerStep.Compose },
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
                }
                }
                HorizontalDivider(color = BookclubThemeValues.colors.outlineVariant)
                BookclubButton(
                    label = copy.text(
                        if (step == PageReactionComposerStep.Review) "reactionsReviewPublish" else "reactionsContinue",
                        language,
                    ),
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
                    modifier = Modifier.padding(
                        horizontal = BookclubSpace.pageHorizontalInset,
                        vertical = BookclubSpace.s1,
                    ).testTag(if (step == PageReactionComposerStep.Review) "reactions.publish" else "reactions.continue"),
                    variant = BookclubButtonVariant.Solid,
                    size = BookclubButtonSize.Large,
                    fullWidth = true,
                    enabled = canContinue,
                    isLoading = isSaving,
                )
        }
    }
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
