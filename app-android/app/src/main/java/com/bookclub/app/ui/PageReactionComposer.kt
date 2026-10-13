package com.bookclub.app.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Image as ImageIcon
import androidx.compose.material.icons.outlined.Movie as MovieIcon
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.graphics.vector.ImageVector
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.ClubBookAudienceOption
import com.bookclub.app.core.product.ClubSummary
import com.bookclub.app.core.product.PageReactionContentInput
import com.bookclub.app.core.product.PageReactionVisibility
import com.bookclub.app.core.product.takeCodePoints
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonSize
import com.bookclub.app.ui.components.BookclubButtonVariant
import com.bookclub.app.ui.components.BookclubNotice
import com.bookclub.app.ui.components.BookclubTextButton
import com.bookclub.app.ui.components.bookclubSelectable
import com.bookclub.app.ui.theme.BookclubAccent
import com.bookclub.app.ui.theme.BookclubIconSize
import com.bookclub.app.ui.theme.BookclubRadius
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubShadows
import com.bookclub.app.ui.theme.BookclubThemeValues
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.nio.ByteBuffer
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

internal enum class PageReactionComposerStep { Audience, Pages, Compose, Review }
internal enum class PageReactionComposerAudience { OnlyYou, Everyone, Personalized }
internal enum class PageReactionMediaKind { Image, Gif }

/**
 * Stable preview and test seed for the production composer surface. Activity-result launchers are
 * disabled in previews, while the runtime uses the same surface with real pickers.
 */
internal data class PageReactionComposerSeed(
    val step: PageReactionComposerStep = PageReactionComposerStep.Audience,
    val audience: PageReactionComposerAudience = PageReactionComposerAudience.OnlyYou,
    val startPage: String = "",
    val text: String = "",
    val altText: String = "",
    val mediaBytes: ByteArray? = null,
    val mediaMimeType: String = "image/jpeg",
    val mediaIsGif: Boolean = false,
)

internal data class PickedPageReactionMedia(
    val kind: PageReactionMediaKind,
    val mimeType: String,
    val bytes: ByteArray,
    val preview: Bitmap?,
)

internal class PageReactionMediaTooLargeException : IllegalArgumentException()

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

@Composable
internal fun PageReactionPersonalizedClubPickerDialog(
    options: List<ClubBookAudienceOption>,
    initialSelection: Set<String>,
    isLoading: Boolean,
    loaded: Boolean,
    errorMessage: String?,
    onRetry: () -> Unit,
    copy: ProductCopy,
    language: ProductLanguage,
    onDismiss: () -> Unit,
    onDone: (Set<String>) -> Unit,
) {
    var selection by remember(initialSelection) {
        mutableStateOf(initialSelection.intersect(options.map { it.clubBookId }.toSet()))
    }
    val validSelection = selection.intersect(options.map { it.clubBookId }.toSet())
    val canApply = loaded && !isLoading && errorMessage == null && validSelection.isNotEmpty()

    LaunchedEffect(options) {
        selection = selection.intersect(options.map { it.clubBookId }.toSet())
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = true,
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        Box(
            modifier = Modifier.fillMaxSize().safeDrawingPadding(),
            contentAlignment = Alignment.BottomCenter,
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = BookclubSpace.s6 * 8, max = BookclubSpace.s6 * 14)
                    .imePadding(),
                shape = RoundedCornerShape(topStart = BookclubRadius.card, topEnd = BookclubRadius.card),
                color = BookclubThemeValues.colors.surface,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = BookclubSpace.pageHorizontalInset, vertical = BookclubSpace.stackMd),
                    verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(BookclubSpace.micro)) {
                            Text(
                                copy.text("reactionsAudiencePersonalized", language),
                                style = BookclubThemeValues.type.headlineMedium,
                            )
                            Text(
                                copy.text("reactionsAudiencePersonalizedBody", language),
                                style = BookclubThemeValues.type.bodyMedium,
                                color = BookclubThemeValues.colors.onSurfaceVariant,
                            )
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Outlined.Close, contentDescription = copy.text("bookCancel", language))
                        }
                    }
                    when {
                        isLoading -> Text(
                            copy.text("bookNoteAudienceLoading", language),
                            style = BookclubThemeValues.type.bodyMedium,
                        )
                        errorMessage != null -> {
                            BookclubNotice(text = errorMessage, isError = true)
                            BookclubTextButton(
                                label = copy.text("reactionsAudienceRetry", language),
                                onClick = onRetry,
                            )
                        }
                        loaded && options.isEmpty() -> BookclubNotice(
                            text = copy.text("reactionsAudienceNoEligibleClubs", language),
                        )
                        else -> options.sortedBy { it.clubName.lowercase() }.forEach { option ->
                            val isSelected = option.clubBookId in validSelection
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = BookclubSpace.minimumTouchTarget)
                                    .bookclubSelectable(
                                        selected = isSelected,
                                        enabled = true,
                                        role = Role.Checkbox,
                                        onClick = {
                                            selection = if (isSelected) validSelection - option.clubBookId
                                            else validSelection + option.clubBookId
                                        },
                                    ),
                                shape = RoundedCornerShape(BookclubRadius.small),
                                color = if (isSelected) BookclubThemeValues.accents.amber.fill else BookclubThemeValues.colors.surfaceContainerLowest,
                                border = BorderStroke(
                                    BookclubRadius.hairline,
                                    if (isSelected) BookclubThemeValues.accents.amber.ink else BookclubThemeValues.colors.outlineVariant,
                                ),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(BookclubSpace.s2),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
                                ) {
                                    Icon(
                                        Icons.Outlined.Groups,
                                        contentDescription = null,
                                        tint = if (isSelected) BookclubThemeValues.accents.amber.ink else BookclubThemeValues.colors.onSurfaceVariant,
                                        modifier = Modifier.size(BookclubIconSize.medium),
                                    )
                                    Text(
                                        option.clubName,
                                        modifier = Modifier.weight(1f),
                                        style = BookclubThemeValues.type.bodyMedium,
                                    )
                                    Icon(
                                        if (isSelected) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                                        contentDescription = null,
                                        tint = if (isSelected) BookclubThemeValues.accents.amber.ink else BookclubThemeValues.colors.outline,
                                        modifier = Modifier.size(BookclubIconSize.medium),
                                    )
                                }
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
                    ) {
                        BookclubButton(
                            label = copy.text("bookCancel", language),
                            onClick = onDismiss,
                            modifier = Modifier.weight(1f),
                            variant = BookclubButtonVariant.Ghost,
                            size = BookclubButtonSize.Medium,
                        )
                        BookclubButton(
                            label = copy.text("bookNoteAudienceDone", language),
                            onClick = { if (canApply) onDone(validSelection) },
                            modifier = Modifier.weight(1f),
                            variant = BookclubButtonVariant.Solid,
                            size = BookclubButtonSize.Medium,
                            enabled = canApply,
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun PageReactionComposerAudienceChoice(
    label: String,
    body: String,
    testTag: String,
    icon: ImageVector,
    selected: Boolean,
    enabled: Boolean,
    accent: BookclubAccent,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .testTag(testTag)
            .fillMaxWidth()
            .heightIn(min = BookclubSpace.minimumTouchTarget)
            .bookclubSelectable(selected = selected, enabled = enabled, role = Role.RadioButton, onClick = onClick),
        shape = RoundedCornerShape(BookclubRadius.small),
        color = if (selected) accent.fill else BookclubThemeValues.colors.surfaceContainerLowest,
        contentColor = BookclubThemeValues.colors.onSurface,
        border = BorderStroke(
            BookclubRadius.hairline,
            if (selected) accent.ink else BookclubThemeValues.colors.outlineVariant,
        ),
        tonalElevation = if (selected) BookclubSpace.micro else BookclubSpace.zero,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(BookclubSpace.s2),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = if (selected) accent.ink else BookclubThemeValues.colors.onSurfaceVariant,
                modifier = Modifier.size(BookclubIconSize.medium),
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(BookclubSpace.micro)) {
                Text(label, style = BookclubThemeValues.type.bodyMedium, fontWeight = FontWeight.Medium)
                Text(body, style = BookclubThemeValues.type.labelSmall, color = BookclubThemeValues.colors.onSurfaceVariant)
            }
            Icon(
                if (selected) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                contentDescription = null,
                tint = if (selected) accent.ink else BookclubThemeValues.colors.outline,
                modifier = Modifier.size(BookclubIconSize.medium),
            )
        }
    }
}

@Composable
internal fun PageReactionNumberField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    isError: Boolean,
    enabled: Boolean,
    accent: BookclubAccent,
    prominent: Boolean = false,
    focusRequester: FocusRequester,
    modifier: Modifier = Modifier,
) {
    var isFocused by remember { mutableStateOf(false) }
    val colors = BookclubThemeValues.colors
    val cardShape = RoundedCornerShape(BookclubRadius.card)
    val cardShadow = BookclubShadows.clubReactionCard()
    Column(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                shadowElevation = cardShadow.elevation.toPx()
                ambientShadowColor = cardShadow.color
                spotShadowColor = cardShadow.color
                shape = cardShape
            }
            .clip(cardShape)
            .background(accent.fill)
            .padding(BookclubSpace.s2),
        verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(BookclubSpace.micro),
        ) {
            Icon(
                Icons.AutoMirrored.Outlined.MenuBook,
                contentDescription = null,
                modifier = Modifier.size(BookclubIconSize.small),
                tint = accent.ink,
            )
            Text(label, style = BookclubThemeValues.type.labelBold, color = accent.ink)
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            enabled = enabled,
            singleLine = true,
            textStyle = (if (prominent) BookclubThemeValues.type.displayLarge else BookclubThemeValues.type.headlineLarge)
                .copy(color = colors.onSurface),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = if (prominent) BookclubSpace.s6 * 2 else BookclubSpace.s6 + BookclubSpace.s2)
                .focusRequester(focusRequester)
                .onFocusChanged { isFocused = it.isFocused }
                .padding(horizontal = BookclubSpace.s3, vertical = BookclubSpace.s2)
                .testTag("reactions.page")
                .semantics { contentDescription = label },
        )
    }
}

@Composable
internal fun PageReactionReviewCard(
    label: String,
    editLabel: String,
    enabled: Boolean,
    centerEditWithSummary: Boolean = false,
    onEdit: () -> Unit,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(BookclubRadius.small),
        color = BookclubThemeValues.colors.surfaceContainer,
    ) {
        Column(
            modifier = Modifier.padding(BookclubSpace.s2),
            verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1),
        ) {
            if (centerEditWithSummary) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1),
                    ) {
                        Text(
                            label,
                            style = BookclubThemeValues.type.labelBold,
                            color = BookclubThemeValues.colors.onSurfaceVariant,
                        )
                        content()
                    }
                    TextButton(
                        enabled = enabled,
                        onClick = onEdit,
                        modifier = Modifier.heightIn(min = BookclubSpace.minimumTouchTarget),
                        contentPadding = PaddingValues(horizontal = BookclubSpace.stackSm),
                    ) {
                        Text(editLabel)
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        label,
                        modifier = Modifier.weight(1f),
                        style = BookclubThemeValues.type.labelBold,
                        color = BookclubThemeValues.colors.onSurfaceVariant,
                    )
                    TextButton(
                        enabled = enabled,
                        onClick = onEdit,
                        modifier = Modifier.heightIn(min = BookclubSpace.minimumTouchTarget),
                        contentPadding = PaddingValues(horizontal = BookclubSpace.stackSm),
                    ) {
                        Text(editLabel)
                    }
                }
                content()
            }
        }
    }
}

internal data class PageReactionAudienceClubRow(
    val id: String,
    val name: String,
    val isRestricted: Boolean,
    val option: ClubBookAudienceOption?,
)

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

@Composable
internal fun PageReactionPickedMediaPreview(
    media: PickedPageReactionMedia,
    altText: String,
    copy: ProductCopy,
    language: ProductLanguage,
    onRemove: () -> Unit,
    showRemoveAction: Boolean = true,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
    ) {
        Surface(
            modifier = Modifier
                .weight(1f)
                .heightIn(min = BookclubSpace.s6 * 3),
            shape = RoundedCornerShape(BookclubRadius.small),
            color = BookclubThemeValues.colors.surfaceContainer,
        ) {
            PageReactionMediaView(
                source = PageReactionMediaSource.Picked(
                    bytes = media.bytes,
                    isGif = media.kind == PageReactionMediaKind.Gif,
                ),
                altText = altText.ifBlank { copy.text("reactionsMediaAltText", language) },
                loadingCopy = copy.text("reactionsMediaLoading", language),
                errorCopy = copy.text("reactionsMediaLoadFailed", language),
                retryCopy = copy.text("retryAction", language),
                modifier = Modifier.fillMaxWidth(),
                maxPreviewHeight = BookclubSpace.s6 * 5,
            )
        }
        if (showRemoveAction) {
            ReactionActionButton(
                icon = Icons.Outlined.Delete,
                contentDescription = copy.text("reactionsRemoveMedia", language),
                onClick = onRemove,
                background = BookclubThemeValues.colors.surfaceContainer,
                tint = BookclubThemeValues.colors.error,
            )
        }
    }
}

@Composable
internal fun PageReactionDraftSummary(
    content: PageReactionContentInput,
    media: PickedPageReactionMedia?,
    copy: ProductCopy,
    language: ProductLanguage,
) {
    when (content) {
        is PageReactionContentInput.Text -> Text(content.value, style = BookclubThemeValues.type.bodyLarge)
        is PageReactionContentInput.Emoji -> Text(content.value, style = BookclubThemeValues.type.headlineLarge)
        is PageReactionContentInput.Image -> PageReactionDraftMediaSummary(
            altText = content.altText,
            caption = content.caption,
            media = media,
            copy = copy,
            language = language,
        )
        is PageReactionContentInput.Gif -> PageReactionDraftMediaSummary(
            altText = content.altText,
            caption = content.caption,
            media = media,
            copy = copy,
            language = language,
        )
    }
}

@Composable
internal fun PageReactionDraftMediaSummary(
    altText: String,
    caption: String?,
    media: PickedPageReactionMedia?,
    copy: ProductCopy,
    language: ProductLanguage,
) {
    Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
        media?.let {
            PageReactionPickedMediaPreview(
                media = it,
                altText = altText,
                copy = copy,
                language = language,
                onRemove = {},
                showRemoveAction = false,
            )
        }
        caption?.takeIf(String::isNotBlank)?.let {
            Text(it, style = BookclubThemeValues.type.bodyMedium)
        }
        Text(
            copy.text("reactionsMediaAltText", language),
            style = BookclubThemeValues.type.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = BookclubThemeValues.colors.onSurfaceVariant,
        )
        Text(altText, style = BookclubThemeValues.type.labelSmall, color = BookclubThemeValues.colors.onSurfaceVariant)
    }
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

internal fun beginPageReactionMediaImport(
    context: Context,
    uri: Uri,
    requestedKind: PageReactionMediaKind,
    copy: ProductCopy,
    language: ProductLanguage,
    generation: Int,
    currentGeneration: () -> Int,
    setGeneration: (Int) -> Unit,
    currentJob: () -> Job?,
    setJob: (Job?) -> Unit,
    scope: kotlinx.coroutines.CoroutineScope,
    setMedia: (PickedPageReactionMedia?) -> Unit,
    setError: (String?) -> Unit,
    setLoading: (Boolean) -> Unit,
    clearText: () -> Unit,
) {
    currentJob()?.cancel()
    setGeneration(generation)
    setMedia(null)
    setError(null)
    setLoading(true)
    clearText()
    val job = scope.launch {
        val result = withContext(Dispatchers.IO) {
            runCatching { loadPageReactionMedia(context, uri, requestedKind) }
        }
        if (currentGeneration() != generation) return@launch
        setLoading(false)
        setJob(null)
        result.onSuccess {
            setMedia(it)
        }.onFailure { error ->
            setError(
                if (error is PageReactionMediaTooLargeException) {
                    copy.text("reactionsMediaTooLarge", language)
                } else {
                    copy.text("reactionsMediaLoadFailed", language)
                },
            )
        }
    }
    setJob(job)
}

internal fun loadPageReactionMedia(
    context: Context,
    uri: Uri,
    requestedKind: PageReactionMediaKind,
): PickedPageReactionMedia {
    val resolver = context.contentResolver
    val detectedMime = resolver.getType(uri)?.lowercase()
    val declaredGif = detectedMime == "image/gif" ||
        uri.toString().substringBefore('?').lowercase().endsWith(".gif")
    // Inspect a small prefix first so a GIF is always read with the strict upload bound. Static
    // photos get a larger, still bounded source allowance because HEIC/camera images commonly
    // need normalization before the final 1 MB payload guard.
    val prefix = resolver.openInputStream(uri)?.use { it.readPrefix(PAGE_REACTION_GIF_SIGNATURE_SIZE) }
        ?: error("media stream unavailable")
    val isGif = declaredGif || hasGifSignature(prefix)
    if (requestedKind == PageReactionMediaKind.Gif && !isGif) {
        error("selected GIF is not a GIF")
    }
    val rawLimit = if (isGif) {
        PAGE_REACTION_MAX_MEDIA_BYTES
    } else {
        PAGE_REACTION_MAX_SOURCE_BYTES
    }
    val raw = resolver.openInputStream(uri)?.use { it.readAtMost(rawLimit) }
        ?: error("media stream unavailable")
    if (isGif) {
        if (raw.size > PAGE_REACTION_MAX_MEDIA_BYTES || !hasGifSignature(raw)) {
            if (raw.size > PAGE_REACTION_MAX_MEDIA_BYTES) throw PageReactionMediaTooLargeException()
            error("GIF signature unavailable")
        }
        val preview = decodePageReactionBitmap(raw)
            ?: error("gif preview unavailable")
        return PickedPageReactionMedia(
            kind = PageReactionMediaKind.Gif,
            mimeType = "image/gif",
            bytes = raw,
            preview = preview,
        )
    }

    val preview = decodePageReactionBitmap(raw) ?: error("image preview unavailable")
    val supportedMime = detectedMime in setOf("image/jpeg", "image/png", "image/webp")
    if (supportedMime && raw.size <= PAGE_REACTION_MAX_MEDIA_BYTES) {
        return PickedPageReactionMedia(
            kind = PageReactionMediaKind.Image,
            mimeType = detectedMime!!,
            bytes = raw,
            preview = preview,
        )
    }

    val normalized = boundedPageReactionJpeg(preview) ?: throw PageReactionMediaTooLargeException()
    if (normalized.size > PAGE_REACTION_MAX_MEDIA_BYTES) throw PageReactionMediaTooLargeException()
    return PickedPageReactionMedia(
        kind = PageReactionMediaKind.Image,
        mimeType = "image/jpeg",
        bytes = normalized,
        preview = preview,
    )
}

internal fun decodePageReactionBitmap(raw: ByteArray): Bitmap? = if (Build.VERSION.SDK_INT >= 28) {
    runCatching {
        ImageDecoder.decodeBitmap(ImageDecoder.createSource(ByteBuffer.wrap(raw))) { decoder, info, _ ->
            val largestSide = maxOf(info.size.width, info.size.height)
            if (largestSide > PAGE_REACTION_MAX_PREVIEW_DIMENSION) {
                val scale = PAGE_REACTION_MAX_PREVIEW_DIMENSION.toFloat() / largestSide
                decoder.setTargetSize(
                    (info.size.width * scale).toInt().coerceAtLeast(1),
                    (info.size.height * scale).toInt().coerceAtLeast(1),
                )
            }
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        }
    }.getOrNull()
} else {
    runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(raw, 0, raw.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / sample > PAGE_REACTION_MAX_PREVIEW_DIMENSION) {
            sample *= 2
        }
        BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }.let { options -> BitmapFactory.decodeByteArray(raw, 0, raw.size, options) }
    }.getOrNull()
}

internal fun InputStream.readPrefix(limit: Int): ByteArray {
    val output = ByteArrayOutputStream(limit)
    val buffer = ByteArray(limit)
    val read = read(buffer, 0, limit)
    if (read > 0) output.write(buffer, 0, read)
    return output.toByteArray()
}

/** Reads at most [limit] bytes and includes one extra byte to make overflow observable. */
internal fun InputStream.readAtMost(limit: Int): ByteArray {
    val output = ByteArrayOutputStream(minOf(limit, 64 * 1024))
    val buffer = ByteArray(16 * 1024)
    var total = 0
    while (total <= limit) {
        val requested = minOf(buffer.size, limit + 1 - total)
        if (requested <= 0) break
        val count = read(buffer, 0, requested)
        if (count < 0) break
        if (count == 0) continue
        output.write(buffer, 0, count)
        total += count
    }
    return output.toByteArray()
}

internal fun hasGifSignature(bytes: ByteArray): Boolean =
    bytes.size >= PAGE_REACTION_GIF_SIGNATURE_SIZE &&
        ((bytes[0] == 'G'.code.toByte() && bytes[1] == 'I'.code.toByte() && bytes[2] == 'F'.code.toByte()) &&
            ((bytes[3] == '8'.code.toByte() && bytes[4] == '7'.code.toByte() && bytes[5] == 'a'.code.toByte()) ||
                (bytes[3] == '8'.code.toByte() && bytes[4] == '9'.code.toByte() && bytes[5] == 'a'.code.toByte())))

internal fun boundedPageReactionJpeg(bitmap: Bitmap): ByteArray? {
    val largestSide = maxOf(bitmap.width, bitmap.height)
    val candidate = if (largestSide > PAGE_REACTION_MAX_PREVIEW_DIMENSION) {
        val scale = PAGE_REACTION_MAX_PREVIEW_DIMENSION.toFloat() / largestSide
        Bitmap.createScaledBitmap(
            bitmap,
            (bitmap.width * scale).toInt().coerceAtLeast(1),
            (bitmap.height * scale).toInt().coerceAtLeast(1),
            true,
        )
    } else {
        bitmap
    }
    val output = ByteArrayOutputStream()
    var quality = 88
    while (quality >= 30) {
        output.reset()
        candidate.compress(Bitmap.CompressFormat.JPEG, quality, output)
        if (output.size() <= PAGE_REACTION_MAX_MEDIA_BYTES) {
            if (candidate !== bitmap) candidate.recycle()
            return output.toByteArray()
        }
        quality -= 8
    }
    if (candidate !== bitmap) candidate.recycle()
    return null
}

internal const val PAGE_REACTION_MAX_MEDIA_BYTES = 1_000_000
internal const val PAGE_REACTION_MAX_SOURCE_BYTES = 32_000_000
internal const val PAGE_REACTION_GIF_SIGNATURE_SIZE = 6
internal const val PAGE_REACTION_MAX_PREVIEW_DIMENSION = 2_048
