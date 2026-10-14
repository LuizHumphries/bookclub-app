package com.bookclub.app.ui

import android.animation.ValueAnimator
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.PriorityHigh
import androidx.compose.material.icons.outlined.QuestionMark
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.VolunteerActivism
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.graphics.vector.ImageVector
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.ClubBookAudienceOption
import com.bookclub.app.core.product.ReactionKind
import com.bookclub.app.core.product.ReactionProjection
import com.bookclub.app.core.product.ReactionsPrivacyFilter
import com.bookclub.app.core.product.ReactionsScope
import com.bookclub.app.core.product.ReactionsSort
import com.bookclub.app.core.product.MergedReactionsSection
import com.bookclub.app.core.product.UserBookAnnotationAudience
import com.bookclub.app.core.product.UserBookAnnotationVisibility
import com.bookclub.app.ui.components.BookclubAvatar
import com.bookclub.app.ui.components.BookclubDropdownMenuItem
import com.bookclub.app.ui.components.BookclubTextButton
import com.bookclub.app.ui.components.BookclubSkeletonLine
import com.bookclub.app.ui.components.bookclubSelectable
import com.bookclub.app.ui.components.bookclubPress
import com.bookclub.app.ui.theme.BookclubAccent
import com.bookclub.app.ui.theme.BookclubIconSize
import com.bookclub.app.ui.theme.BookclubMotion
import com.bookclub.app.ui.theme.BookclubRadius
import com.bookclub.app.ui.theme.BookclubReactionsPageMetric
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues
import kotlinx.coroutines.delay

@Composable
internal fun ReactionSparkleBurst(
    trigger: Int,
    modifier: Modifier = Modifier,
) {
    val animatorsEnabled = ValueAnimator.areAnimatorsEnabled()
    var visible by remember { mutableStateOf(false) }

    LaunchedEffect(trigger) {
        visible = false
        if (trigger == 0 || !animatorsEnabled) return@LaunchedEffect
        delay(BookclubMotion.badgeAwardSparklesDelayMillis.toLong())
        visible = true
        delay(BookclubMotion.burstMillis.toLong())
        visible = false
    }

    if (animatorsEnabled) {
        com.bookclub.app.feature.badges.BadgeAwardSparkles(
            visible = visible,
            animate = true,
            modifier = modifier.clearAndSetSemantics { },
        )
    }
}

@Composable
internal fun ReactionsShowAllAction(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BookclubTextButton(
        label = label,
        onClick = onClick,
        modifier = modifier,
    )
}

@Composable
internal fun ReactionsPrivacyControl(
    copy: ProductCopy,
    language: ProductLanguage,
    filter: ReactionsPrivacyFilter,
    enabled: Boolean,
    menuOpen: Boolean,
    onMenuChange: (Boolean) -> Unit,
    onFilter: (ReactionsPrivacyFilter) -> Unit,
) {
    Box {
        ReactionsUtilityControl(
            label = privacyLabel(filter, copy, language),
            icon = privacyIcon(filter),
            accent = privacyAccent(filter),
            enabled = enabled,
            readOnly = !enabled,
            onClick = { onMenuChange(true) },
        )
        if (enabled) {
            DropdownMenu(expanded = menuOpen, onDismissRequest = { onMenuChange(false) }) {
                ReactionsPrivacyFilter.entries.forEach { option ->
                    BookclubDropdownMenuItem(
                        label = privacyLabel(option, copy, language),
                        icon = privacyIcon(option),
                        onClick = { onFilter(option) },
                    )
                }
            }
        }
    }
}

@Composable
internal fun ReactionsSortControl(
    copy: ProductCopy,
    language: ProductLanguage,
    sort: ReactionsSort,
    menuOpen: Boolean,
    onMenuChange: (Boolean) -> Unit,
    onSort: (ReactionsSort) -> Unit,
) {
    Box {
        ReactionsUtilityControl(
            label = if (sort == ReactionsSort.BookOrder) {
                copy.text("reactionsBookOrder", language)
            } else {
                copy.text("reactionsLatestFirst", language)
            },
            icon = Icons.Outlined.SwapVert,
            onClick = { onMenuChange(true) },
        )
        DropdownMenu(menuOpen, { onMenuChange(false) }) {
            BookclubDropdownMenuItem(
                label = copy.text("reactionsBookOrder", language),
                icon = Icons.Outlined.SwapVert,
                onClick = {
                    onSort(ReactionsSort.BookOrder)
                    onMenuChange(false)
                },
            )
            BookclubDropdownMenuItem(
                label = copy.text("reactionsLatestFirst", language),
                icon = Icons.Outlined.SwapVert,
                onClick = {
                    onSort(ReactionsSort.LatestFirst)
                    onMenuChange(false)
                },
            )
        }
    }
}

@Composable
internal fun ReactionsJumpControl(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    ReactionsUtilityControl(
        label = label,
        icon = Icons.Outlined.Search,
        enabled = enabled,
        onClick = onClick,
    )
}

@Composable
internal fun ReactionsUtilityControl(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: BookclubAccent? = null,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    onClick: () -> Unit,
) {
    val containerColor = accent?.fill ?: BookclubThemeValues.colors.surfaceContainerLow
    val contentColor = accent?.ink ?: BookclubThemeValues.colors.onSurfaceVariant
    val outlineColor = accent?.ink ?: BookclubThemeValues.colors.outlineVariant
    OutlinedButton(
        onClick = { if (!readOnly) onClick() },
        // Material's disabled OutlinedButton makes the entire row nearly disappear. A
        // read-only Club privacy value must remain visible for stable geometry and TalkBack.
        enabled = enabled || readOnly,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = BookclubSpace.minimumTouchTarget)
            .then(if (readOnly) Modifier.semantics { disabled() } else Modifier),
        shape = RoundedCornerShape(BookclubRadius.pill),
        border = BorderStroke(BookclubRadius.hairline, outlineColor),
        contentPadding = PaddingValues(horizontal = BookclubSpace.s2),
        colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(
            containerColor = containerColor,
            contentColor = contentColor,
        ),
    ) {
        Icon(
            icon,
            contentDescription = null,
            modifier = Modifier.padding(end = BookclubSpace.stackSm).size(BookclubIconSize.medium),
        )
        Text(
            label,
            modifier = Modifier.weight(1f),
            maxLines = 2,
            overflow = TextOverflow.Clip,
            style = BookclubThemeValues.type.labelSmall,
        )
        if (!readOnly) {
            Icon(
                Icons.Outlined.KeyboardArrowDown,
                contentDescription = null,
                modifier = Modifier.size(BookclubIconSize.small),
            )
        }
    }
}

@Composable
internal fun ReactionScopeTab(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .bookclubSelectable(selected = selected, role = Role.Tab, onClick = onClick)
            .semantics { this.selected = selected },
        shape = RoundedCornerShape(BookclubRadius.pill),
        color = if (selected) BookclubThemeValues.colors.primary else BookclubThemeValues.colors.surfaceContainerLowest,
        contentColor = if (selected) BookclubThemeValues.colors.onPrimary else BookclubThemeValues.colors.onSurface,
    ) {
        Box(
            modifier = Modifier
                .heightIn(min = BookclubSpace.minimumTouchTarget)
                .padding(horizontal = BookclubSpace.s2),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                label,
                style = BookclubThemeValues.type.labelBold,
            )
        }
    }
}

@Composable
internal fun MergedReactionSectionHeader(
    section: MergedReactionsSection,
    expanded: Boolean,
    copy: ProductCopy,
    language: ProductLanguage,
    modifier: Modifier = Modifier,
    onToggle: () -> Unit,
) {
    val title = when {
        section.page == null -> copy.text("reactionsWholeBook", language)
        section.pageEnd == null -> copy.text("reactionsPage", language, parameters = mapOf("page" to section.page.toString()))
        else -> copy.text(
            "reactionsPageRange",
            language,
            variant = 2,
            parameters = mapOf("start" to section.page.toString(), "end" to section.pageEnd.toString()),
        )
    }
    Column(modifier = modifier) {
        HorizontalDivider(color = BookclubThemeValues.colors.outlineVariant)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = BookclubReactionsPageMetric.groupHeaderMinHeight)
                .bookclubPress(role = Role.Button, onClick = onToggle)
                .semantics {
                    this.role = Role.Button
                    stateDescription = listOf(
                        reactionsCountLabel(section.count, copy, language),
                        copy.text("reactionsGroupAccessibility", language, variant = if (expanded) 1 else 2),
                    ).joinToString(", ")
                }
                .padding(vertical = BookclubSpace.stackSm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    title,
                    modifier = Modifier.semantics { heading() },
                    style = BookclubThemeValues.type.headlineLarge,
                )
                Text(
                    reactionsCountLabel(section.count, copy, language),
                    style = BookclubThemeValues.type.bodyMedium,
                    color = BookclubThemeValues.colors.onSurfaceVariant,
                )
            }
            Box(
                modifier = Modifier.size(BookclubReactionsPageMetric.rowActionBox),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    if (expanded) Icons.Outlined.KeyboardArrowUp else Icons.Outlined.KeyboardArrowDown,
                    contentDescription = null,
                    modifier = Modifier.size(BookclubIconSize.medium),
                    tint = BookclubThemeValues.colors.onSurfaceVariant,
                )
            }
        }
        HorizontalDivider(color = BookclubThemeValues.colors.outlineVariant)
    }
}

internal fun reactionsCountLabel(count: Int, copy: ProductCopy, language: ProductLanguage): String {
    val noun = copy.text(
        "reactionsCount",
        language,
        variant = if (count == 1) 1 else 2,
    )
    return "$count $noun"
}

@Composable
internal fun ReactionRow(
    row: ReactionProjection,
    scope: ReactionsScope,
    copy: ProductCopy,
    language: ProductLanguage,
    onAudience: () -> Unit,
    onDelete: () -> Unit,
    onHide: () -> Unit,
    onReport: () -> Unit,
    canMutateViewer: Boolean,
    viewerIdentityKnown: Boolean,
    viewerName: String?,
    viewerImage: String?,
) {
    var menuOpen by remember(row.annotationId, scope) { mutableStateOf(false) }
    val viewerCanMutate = canMutateViewer &&
        (scope != ReactionsScope.Club || (row.isViewer && row.viewerIdentityKnown && row.audience != null))
    val authorName = when {
        scope == ReactionsScope.Yours -> copy.text("reactionsYou", language)
        row.profileRestricted -> copy.text("clubMemberRestrictedFallback", language)
        row.isViewer -> copy.text("reactionsYou", language)
        else -> row.authorName ?: copy.text("clubMemberFallback", language)
    }
    val isOwned = scope == ReactionsScope.Yours || row.isViewer
    val memberIdentityName = when {
        scope == ReactionsScope.Yours -> viewerName ?: authorName
        scope == ReactionsScope.Club && row.isViewer && !row.profileRestricted -> row.authorName ?: viewerName ?: authorName
        scope == ReactionsScope.Club && row.isViewer -> authorName
        else -> authorName
    }
    val accent = BookclubThemeValues.accents.forKey(memberIdentityName)
    val rowMinHeight = if (scope == ReactionsScope.Club) {
        BookclubReactionsPageMetric.clubRowMinHeight
    } else {
        BookclubReactionsPageMetric.yoursRowMinHeight
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = rowMinHeight)
            .padding(vertical = BookclubSpace.s1)
            .then(if (viewerCanMutate) Modifier.clickable { menuOpen = true } else Modifier)
            .semantics(mergeDescendants = true) {
                contentDescription = reactionRowAccessibilityLabel(row, scope, authorName, copy, language)
                stateDescription = reactionRowAccessibilityValue(row, scope, copy, language)
            },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(accent.messageFill, RoundedCornerShape(BookclubRadius.reactionMessage))
                .padding(BookclubReactionsPageMetric.messageCardInset),
            verticalArrangement = Arrangement.spacedBy(
                if (scope == ReactionsScope.Club) BookclubSpace.s1 else BookclubSpace.stackSm,
            ),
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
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
                    if (viewerIdentityKnown && row.membershipId != null) {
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
                Row(
                    modifier = if (isOwned) Modifier.wrapContentWidth(Alignment.End) else Modifier.weight(1f),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
                ) {
                    ReactionGlyph(row.reaction)
                    Column(
                        verticalArrangement = Arrangement.spacedBy(BookclubSpace.micro),
                        horizontalAlignment = if (isOwned) Alignment.End else Alignment.Start,
                    ) {
                        Text(
                            reactionName(row.reaction, copy, language),
                            style = BookclubThemeValues.type.headlineSmall,
                            color = accent.ink,
                            textAlign = if (isOwned) androidx.compose.ui.text.style.TextAlign.End else androidx.compose.ui.text.style.TextAlign.Start,
                        )
                        row.text?.takeIf(String::isNotBlank)?.let {
                            Text(
                                it,
                                style = BookclubThemeValues.type.bodyMedium,
                                color = accent.ink,
                                textAlign = if (isOwned) androidx.compose.ui.text.style.TextAlign.End else androidx.compose.ui.text.style.TextAlign.Start,
                            )
                        }
                    }
                }
            }
        }
        if (menuOpen) {
            DropdownMenu(
                expanded = true,
                onDismissRequest = { menuOpen = false },
            ) {
                if (scope == ReactionsScope.Yours && row.audience != null) {
                    BookclubDropdownMenuItem(
                        label = copy.text("reactionsChangePrivacy", language),
                        icon = audienceIcon(row.audience),
                        onClick = { menuOpen = false; onAudience() },
                    )
                }
                if (scope == ReactionsScope.Club && row.isViewer) {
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

@Composable
internal fun ReactionActionButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    tint: androidx.compose.ui.graphics.Color = BookclubThemeValues.colors.onSurfaceVariant,
    background: androidx.compose.ui.graphics.Color,
) {
    Box(
        modifier = Modifier
            .size(BookclubReactionsPageMetric.rowActionBox)
            .bookclubPress(shape = CircleShape, onClick = onClick)
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(BookclubReactionsPageMetric.rowActionPaint)
                .background(background, CircleShape),
        )
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(BookclubIconSize.medium),
            tint = tint,
        )
    }
}

@Composable
internal fun ReactionGlyph(reaction: ReactionKind) {
    val accent = reactionAccent(reaction)
    Box(
        modifier = Modifier
            .size(BookclubReactionsPageMetric.reactionGlyphBox)
            .clearAndSetSemantics { },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = reactionGlyph(reaction),
            contentDescription = null,
            modifier = Modifier.size(BookclubReactionsPageMetric.reactionGlyphMark),
            tint = accent.ink,
        )
    }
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

@Composable
internal fun ReactionAudienceDialog(
    annotation: com.bookclub.app.core.product.UserBookAnnotation?,
    options: List<ClubBookAudienceOption>,
    isLoading: Boolean,
    copy: ProductCopy,
    language: ProductLanguage,
    onDismiss: () -> Unit,
    onApply: (UserBookAnnotationAudience) -> Unit,
) {
    if (annotation == null) return
    var visibility by remember(annotation.annotationId) {
        mutableStateOf(annotation.audience?.visibility ?: UserBookAnnotationVisibility.Private)
    }
    var selectedIDs by remember(annotation.annotationId) {
        mutableStateOf(annotation.audience?.canonicalClubBookIds?.toSet().orEmpty())
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(copy.text("bookNoteAudienceTitle", language)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.micro)) {
                AudienceChoice(
                    label = copy.text("bookNoteAudienceAllClubs", language),
                    selected = visibility == UserBookAnnotationVisibility.AllClubs,
                    onClick = { visibility = UserBookAnnotationVisibility.AllClubs },
                    icon = Icons.Outlined.Public,
                )
                AudienceChoice(
                    label = copy.text("bookNoteAudiencePrivate", language),
                    selected = visibility == UserBookAnnotationVisibility.Private,
                    onClick = { visibility = UserBookAnnotationVisibility.Private },
                    icon = Icons.Outlined.Lock,
                )
                AudienceChoice(
                    label = copy.text("bookNoteAudiencePerClub", language),
                    selected = visibility == UserBookAnnotationVisibility.Club,
                    onClick = { visibility = UserBookAnnotationVisibility.Club },
                    icon = Icons.Outlined.Groups,
                )
                if (visibility == UserBookAnnotationVisibility.Club) {
                    if (isLoading) {
                        Text(copy.text("bookNoteAudienceLoading", language), style = BookclubThemeValues.type.bodyMedium)
                    } else if (options.isEmpty()) {
                        Text(copy.text("bookNoteAudienceNoClubs", language), style = BookclubThemeValues.type.bodyMedium)
                    } else {
                        options.forEach { option ->
                            AudienceChoice(
                                label = option.clubName,
                                selected = option.clubBookId in selectedIDs,
                                onClick = {
                                    selectedIDs = if (option.clubBookId in selectedIDs) {
                                        selectedIDs - option.clubBookId
                                    } else {
                                        selectedIDs + option.clubBookId
                                    }
                                },
                                icon = Icons.Outlined.Groups,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = !isLoading && (visibility != UserBookAnnotationVisibility.Club || selectedIDs.isNotEmpty()),
                onClick = {
                    val audience = when (visibility) {
                        UserBookAnnotationVisibility.AllClubs -> UserBookAnnotationAudience.AllClubs
                        UserBookAnnotationVisibility.Private -> UserBookAnnotationAudience.Private
                        UserBookAnnotationVisibility.Club -> UserBookAnnotationAudience.selectedClubs(selectedIDs.toList())
                        UserBookAnnotationVisibility.Unknown -> UserBookAnnotationAudience.Private
                    }
                    onApply(audience)
                },
            ) { Text(copy.text("bookNoteAudienceDone", language)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(copy.text("bookCancel", language)) } },
    )
}

@Composable
internal fun AudienceChoice(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = BookclubSpace.minimumTouchTarget)
            .clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(BookclubIconSize.medium))
        Text(label, modifier = Modifier.weight(1f).padding(start = BookclubSpace.stackSm), style = BookclubThemeValues.type.bodyMedium)
        RadioButton(selected = selected, onClick = onClick)
    }
}

@Composable
internal fun ReactionsLoadingState(
    label: String,
    isClub: Boolean,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(BookclubSpace.zero),
    ) {
        Text(
            label,
            modifier = Modifier.padding(bottom = BookclubSpace.stackSm),
            style = BookclubThemeValues.type.bodyMedium,
            color = BookclubThemeValues.colors.onSurfaceVariant,
        )
        repeat(2) {
            HorizontalDivider(color = BookclubThemeValues.colors.outlineVariant)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = BookclubReactionsPageMetric.groupHeaderMinHeight)
                    .padding(vertical = BookclubSpace.stackSm),
                verticalArrangement = Arrangement.spacedBy(BookclubSpace.micro),
            ) {
                BookclubSkeletonLine(BookclubThemeValues.type.headlineLarge)
                BookclubSkeletonLine(BookclubThemeValues.type.bodyMedium, width = BookclubSpace.s6 * 2)
            }
            repeat(2) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(
                            min = if (isClub) BookclubReactionsPageMetric.clubRowMinHeight
                            else BookclubReactionsPageMetric.yoursRowMinHeight,
                        ),
                    verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
                ) {
                    if (isClub) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(Modifier.size(BookclubSpace.avatarDefault).background(BookclubThemeValues.colors.surfaceContainerHigh, CircleShape))
                            BookclubSkeletonLine(BookclubThemeValues.type.bodyMedium, width = BookclubSpace.s6 * 2)
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
                    ) {
                        Box(Modifier.size(BookclubReactionsPageMetric.reactionGlyphBox).background(BookclubThemeValues.colors.surfaceContainerHigh, CircleShape))
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(BookclubSpace.micro),
                        ) {
                            BookclubSkeletonLine(BookclubThemeValues.type.headlineSmall)
                            BookclubSkeletonLine(BookclubThemeValues.type.bodyMedium, width = BookclubSpace.s6 * 2)
                        }
                    }
                }
            }
        }
    }
}
