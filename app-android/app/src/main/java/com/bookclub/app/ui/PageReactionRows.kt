package com.bookclub.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.Image as ImageIcon
import androidx.compose.material.icons.outlined.Movie as MovieIcon
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.Icon
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.graphics.vector.ImageVector
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.ClubBookAudienceOption
import com.bookclub.app.core.product.ClubSummary
import com.bookclub.app.core.product.PageReactionMediaRequest
import com.bookclub.app.core.product.PageReactionRow
import com.bookclub.app.core.product.PageReactionTarget
import com.bookclub.app.core.product.PageReactionVisibility
import com.bookclub.app.core.product.ReactionsScope
import com.bookclub.app.ui.components.BookclubAvatar
import com.bookclub.app.ui.components.BookclubDropdownMenuItem
import com.bookclub.app.ui.components.bookclubSelectable
import com.bookclub.app.ui.theme.BookclubAccent
import com.bookclub.app.ui.theme.BookclubIconSize
import com.bookclub.app.ui.theme.BookclubRadius
import com.bookclub.app.ui.theme.BookclubReactionsPageMetric
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun PageReactionRowView(
    row: PageReactionRow,
    scope: ReactionsScope,
    copy: ProductCopy,
    language: ProductLanguage,
    onDelete: () -> Unit,
    onAudience: () -> Unit,
    mediaSource: PageReactionMediaSource?,
    onHide: (() -> Unit)?,
    onReport: () -> Unit,
    canMutateViewer: Boolean,
    viewerIdentityKnown: Boolean,
    viewerName: String?,
    viewerImage: String?,
) {
    val authorName = when {
        scope == ReactionsScope.Yours -> copy.text("reactionsYou", language)
        row.profileRestricted || row.authorName.isNullOrBlank() -> copy.text("clubMemberRestrictedFallback", language)
        row.isViewer -> copy.text("reactionsYou", language)
        else -> row.authorName
    }
    val isOwned = scope == ReactionsScope.Yours || row.isViewer
    val memberIdentityName = when {
        scope == ReactionsScope.Yours -> viewerName ?: authorName
        scope == ReactionsScope.Club && row.isViewer && !row.profileRestricted -> row.authorName ?: viewerName ?: authorName
        scope == ReactionsScope.Club && row.isViewer -> authorName
        else -> authorName
    }
    val accent = BookclubThemeValues.accents.forKey(memberIdentityName)
    val canManage = canMutateViewer && isOwned && row.content != null && !row.contentRestricted &&
        (scope != ReactionsScope.Club || !row.profileRestricted)
    var menuOpen by remember(row.reactionId, scope) { mutableStateOf(false) }
    val pageLabel = if (row.bookPageEnd == null) {
        copy.text("reactionsPage", language, parameters = mapOf("page" to row.bookPage.toString()))
    } else {
        copy.text(
            "reactionsPageRange",
            language,
            variant = 2,
            parameters = mapOf("start" to row.bookPage.toString(), "end" to row.bookPageEnd.toString()),
        )
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = if (scope == ReactionsScope.Club) {
                BookclubReactionsPageMetric.clubRowMinHeight
            } else {
                BookclubReactionsPageMetric.yoursRowMinHeight
            })
            .padding(vertical = BookclubSpace.s1)
            .then(if (canManage) Modifier.clickable { menuOpen = true } else Modifier)
            .semantics(mergeDescendants = true) {
                contentDescription = listOf(authorName, pageLabel).joinToString(", ")
                stateDescription = when {
                    row.contentRestricted -> copy.text("reactionsContentRestricted", language)
                    row.content == null -> copy.text("reactionsContentRestricted", language)
                    else -> pageLabel
                }
            },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(accent.messageFill, RoundedCornerShape(BookclubRadius.reactionMessage))
                .padding(BookclubReactionsPageMetric.messageCardInset),
            verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1),
        ) {
            if (row.isViewer || scope == ReactionsScope.Yours) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
                ) {
                    Spacer(Modifier.weight(1f))
                    Text(
                        authorName,
                        modifier = Modifier.weight(1f),
                        style = BookclubThemeValues.type.bodyMedium,
                        color = accent.ink,
                        textAlign = androidx.compose.ui.text.style.TextAlign.End,
                    )
                    BookclubAvatar(
                        name = memberIdentityName,
                        localPath = null,
                        remoteReference = if (row.profileRestricted) null else if (row.isViewer || scope == ReactionsScope.Yours) viewerImage ?: row.authorImage else row.authorImage,
                        size = BookclubSpace.avatarDefault,
                    )
                }
            } else if (scope == ReactionsScope.Club) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    BookclubAvatar(
                        name = memberIdentityName,
                        localPath = null,
                        remoteReference = row.authorImage,
                        size = BookclubSpace.avatarDefault,
                    )
                    Text(
                        authorName,
                        modifier = Modifier.weight(1f).padding(start = BookclubSpace.stackSm),
                        style = BookclubThemeValues.type.bodyMedium,
                        color = accent.ink,
                    )
                    if (viewerIdentityKnown && row.membershipId != null && !row.profileRestricted && !row.contentRestricted && row.content != null) {
                        ReactionActionButton(
                            icon = Icons.Outlined.Flag,
                            contentDescription = copy.text("reactionsReport", language),
                            onClick = onReport,
                            tint = accent.ink,
                            background = accent.messageFill,
                        )
                    }
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = BookclubReactionsPageMetric.reactionGlyphBox),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
            ) {
                if (isOwned) Spacer(Modifier.weight(1f))
                Column(
                    modifier = if (isOwned) Modifier.wrapContentWidth(Alignment.End) else Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(BookclubSpace.micro),
                    horizontalAlignment = if (isOwned) Alignment.End else Alignment.Start,
                ) {
                    PageReactionContentView(
                        content = row.content,
                        restricted = row.contentRestricted,
                        mediaSource = mediaSource,
                        copy = copy,
                        language = language,
                        owned = isOwned,
                    )
                }
            }
        }
        if (menuOpen) {
            DropdownMenu(
                expanded = true,
                onDismissRequest = { menuOpen = false },
            ) {
                if (scope == ReactionsScope.Yours) {
                    BookclubDropdownMenuItem(
                        label = copy.text("reactionsChangePrivacy", language),
                        icon = pageReactionAudienceIcon(row.visibility),
                        onClick = { menuOpen = false; onAudience() },
                    )
                }
                if (scope == ReactionsScope.Club && onHide != null) {
                    BookclubDropdownMenuItem(
                        label = copy.text("reactionsHide", language),
                        icon = Icons.Outlined.VisibilityOff,
                        onClick = { menuOpen = false; onHide() },
                    )
                }
                BookclubDropdownMenuItem(
                    label = copy.text("reactionsDeleteAction", language),
                    icon = Icons.Outlined.Delete,
                    destructive = true,
                    onClick = { menuOpen = false; onDelete() },
                )
            }
        }
    }
}

internal fun pageReactionMediaSource(
    row: PageReactionRow,
    target: PageReactionTarget,
    loadMedia: suspend (PageReactionMediaRequest) -> ByteArray?,
): PageReactionMediaSource? {
    val content = row.content as? com.bookclub.app.core.product.PageReactionContent.Media ?: return null
    return PageReactionMediaSource.Protected(
        target = PageReactionMediaTarget(
            targetKey = target.key,
            reactionId = row.reactionId,
        ),
        isGif = content.kind == com.bookclub.app.core.product.PageReactionContent.Media.Kind.Gif,
        load = {
            loadMedia(
                PageReactionMediaRequest(
                    target = target,
                    bookPage = row.bookPage,
                    reactionId = row.reactionId,
                )
            )
        },
    )
}

internal fun pageReactionAudienceIcon(visibility: PageReactionVisibility): ImageVector = when (visibility) {
    PageReactionVisibility.AllClubs -> Icons.Outlined.Public
    PageReactionVisibility.Private -> Icons.Outlined.Lock
    PageReactionVisibility.Club -> Icons.Outlined.Groups
}

@Composable
internal fun pageReactionAudienceAccent(visibility: PageReactionVisibility): BookclubAccent = when (visibility) {
    PageReactionVisibility.AllClubs -> BookclubThemeValues.accents.moss
    PageReactionVisibility.Private -> BookclubThemeValues.accents.cobalt
    PageReactionVisibility.Club -> BookclubThemeValues.accents.amber
}

@Composable
internal fun PageReactionContentView(
    content: com.bookclub.app.core.product.PageReactionContent?,
    restricted: Boolean,
    mediaSource: PageReactionMediaSource?,
    copy: ProductCopy,
    language: ProductLanguage,
    owned: Boolean,
) {
    if (restricted || content == null) {
        Text(
            copy.text("reactionsContentRestricted", language),
            style = BookclubThemeValues.type.bodyMedium,
            color = BookclubThemeValues.colors.onSurfaceVariant,
            textAlign = if (owned) androidx.compose.ui.text.style.TextAlign.End else androidx.compose.ui.text.style.TextAlign.Start,
        )
        return
    }
    when (content) {
        is com.bookclub.app.core.product.PageReactionContent.Text -> {
            Text(
                content.value,
                style = BookclubThemeValues.type.bodyLarge,
                textAlign = if (owned) androidx.compose.ui.text.style.TextAlign.End else androidx.compose.ui.text.style.TextAlign.Start,
            )
        }
        is com.bookclub.app.core.product.PageReactionContent.Emoji -> {
            Text(
                content.value,
                style = BookclubThemeValues.type.headlineLarge,
                textAlign = if (owned) androidx.compose.ui.text.style.TextAlign.End else androidx.compose.ui.text.style.TextAlign.Start,
            )
        }
        is com.bookclub.app.core.product.PageReactionContent.Media -> {
            Column(
                verticalArrangement = Arrangement.spacedBy(BookclubSpace.micro),
                horizontalAlignment = if (owned) Alignment.End else Alignment.Start,
            ) {
                if (mediaSource != null) {
                    PageReactionMediaView(
                        source = mediaSource,
                        altText = content.altText,
                        loadingCopy = copy.text("reactionsMediaLoading", language),
                        errorCopy = copy.text("reactionsMediaLoadFailed", language),
                        retryCopy = copy.text("retryAction", language),
                        modifier = Modifier.fillMaxWidth(),
                        maxPreviewHeight = BookclubSpace.s6 * 6,
                    )
                } else {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = BookclubSpace.s6 * 3),
                        shape = RoundedCornerShape(BookclubRadius.small),
                        color = BookclubThemeValues.colors.surfaceContainer,
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(BookclubSpace.s2),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
                        ) {
                            Icon(
                                if (content.kind == com.bookclub.app.core.product.PageReactionContent.Media.Kind.Gif) {
                                    Icons.Outlined.MovieIcon
                                } else {
                                    Icons.Outlined.ImageIcon
                                },
                                contentDescription = null,
                                modifier = Modifier.size(BookclubIconSize.large),
                                tint = BookclubThemeValues.colors.primary,
                            )
                            Text(
                                content.altText,
                                style = BookclubThemeValues.type.bodyMedium,
                                color = BookclubThemeValues.colors.onSurfaceVariant,
                                textAlign = if (owned) androidx.compose.ui.text.style.TextAlign.End else androidx.compose.ui.text.style.TextAlign.Start,
                            )
                        }
                    }
                }
                content.text?.takeIf(String::isNotBlank)?.let {
                    Text(
                        it,
                        style = BookclubThemeValues.type.bodyMedium,
                        textAlign = if (owned) androidx.compose.ui.text.style.TextAlign.End else androidx.compose.ui.text.style.TextAlign.Start,
                    )
                }
            }
        }
    }
}

@Composable
internal fun PageReactionAudienceDialog(
    row: PageReactionRow,
    options: List<ClubBookAudienceOption>,
    allClubs: List<ClubSummary>,
    isLoading: Boolean,
    isSaving: Boolean,
    copy: ProductCopy,
    language: ProductLanguage,
    onDismiss: () -> Unit,
    onApply: (PageReactionVisibility, List<String>) -> Unit,
) {
    var visibility by remember(row.reactionId) { mutableStateOf(row.visibility) }
    var selectedIDs by remember(row.reactionId) { mutableStateOf(row.clubBookIds.toSet()) }
    val personalizedAvailable = options.isNotEmpty()
    val audienceRows = pageReactionAudienceRows(allClubs, options)
    val valid = visibility != PageReactionVisibility.Club || selectedIDs.isNotEmpty()
    AlertDialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        containerColor = BookclubThemeValues.colors.surfaceContainerLowest,
        titleContentColor = BookclubThemeValues.colors.onSurface,
        textContentColor = BookclubThemeValues.colors.onSurface,
        title = { Text(copy.text("reactionsAudienceStep", language)) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = BookclubSpace.s6 * 10)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(BookclubSpace.micro),
            ) {
                PageReactionAudienceChoice(
                    label = copy.text("reactionsAudienceOnlyYou", language),
                    body = copy.text("reactionsAudienceOnlyYouBody", language),
                    icon = Icons.Outlined.Lock,
                    selected = visibility == PageReactionVisibility.Private,
                    enabled = !isSaving,
                    onClick = { visibility = PageReactionVisibility.Private; selectedIDs = emptySet() },
                )
                PageReactionAudienceChoice(
                    label = copy.text("reactionsAudienceEveryone", language),
                    body = copy.text("reactionsAudienceEveryoneBody", language),
                    icon = Icons.Outlined.Public,
                    selected = visibility == PageReactionVisibility.AllClubs,
                    enabled = !isSaving,
                    onClick = { visibility = PageReactionVisibility.AllClubs; selectedIDs = emptySet() },
                )
                if (personalizedAvailable) {
                    PageReactionAudienceChoice(
                        label = copy.text("reactionsAudiencePersonalized", language),
                        body = copy.text("reactionsAudiencePersonalizedBody", language),
                        icon = Icons.Outlined.Groups,
                        selected = visibility == PageReactionVisibility.Club,
                        enabled = !isSaving,
                        onClick = { visibility = PageReactionVisibility.Club },
                    )
                    if (visibility == PageReactionVisibility.Club) {
                        audienceRows.forEach { audienceRow ->
                            val option = audienceRow.option
                            if (option != null) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = BookclubSpace.minimumTouchTarget)
                                        .clickable(enabled = !isSaving) {
                                            selectedIDs = if (option.clubBookId in selectedIDs) {
                                                selectedIDs - option.clubBookId
                                            } else {
                                                selectedIDs + option.clubBookId
                                            }
                                        },
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(option.clubName, modifier = Modifier.weight(1f), style = BookclubThemeValues.type.bodyMedium)
                                    Checkbox(
                                        checked = option.clubBookId in selectedIDs,
                                        onCheckedChange = if (isSaving) null else { checked ->
                                            selectedIDs = if (checked) selectedIDs + option.clubBookId
                                            else selectedIDs - option.clubBookId
                                        },
                                    )
                                }
                            } else {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = BookclubSpace.minimumTouchTarget)
                                        .padding(vertical = BookclubSpace.micro),
                                    verticalArrangement = Arrangement.spacedBy(BookclubSpace.micro),
                                ) {
                                    Text(
                                        if (audienceRow.isRestricted) copy.text("clubRestrictedFallback", language)
                                        else audienceRow.name,
                                        style = BookclubThemeValues.type.bodyMedium,
                                    )
                                    Text(
                                        copy.text("reactionsAudienceUnavailable", language),
                                        style = BookclubThemeValues.type.labelSmall,
                                        color = BookclubThemeValues.colors.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
                if (isLoading) {
                    Text(copy.text("bookNoteAudienceLoading", language), style = BookclubThemeValues.type.bodyMedium)
                } else if (!personalizedAvailable) {
                    Text(copy.text("reactionsAudienceNoEligibleClubs", language), style = BookclubThemeValues.type.bodyMedium)
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = !isLoading && !isSaving && valid,
                onClick = { onApply(visibility, if (visibility == PageReactionVisibility.Club) selectedIDs.sorted() else emptyList()) },
            ) { Text(copy.text("bookNoteAudienceDone", language)) }
        },
        dismissButton = {
            TextButton(enabled = !isSaving, onClick = onDismiss) { Text(copy.text("bookCancel", language)) }
        },
    )

}

@Composable
internal fun PageReactionAudienceChoice(
    label: String,
    body: String,
    icon: ImageVector,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = BookclubSpace.minimumTouchTarget)
            .bookclubSelectable(selected = selected, enabled = enabled, role = Role.RadioButton, onClick = onClick),
        shape = RoundedCornerShape(BookclubRadius.small),
        color = if (selected) BookclubThemeValues.colors.surfaceContainer else BookclubThemeValues.colors.surfaceContainerLowest,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(BookclubSpace.s2),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(BookclubIconSize.medium))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(BookclubSpace.micro)) {
                Text(label, style = BookclubThemeValues.type.bodyMedium, fontWeight = FontWeight.Medium)
                Text(body, style = BookclubThemeValues.type.labelSmall, color = BookclubThemeValues.colors.onSurfaceVariant)
            }
            RadioButton(selected = selected, onClick = null, enabled = enabled)
        }
    }
}
