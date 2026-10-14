package com.bookclub.app.feature.reactions.components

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.clubs.Club
import com.bookclub.app.core.product.reactions.ReactionProjection
import com.bookclub.app.core.product.reactions.ReactionsScope
import com.bookclub.app.feature.reactions.models.audienceIcon
import com.bookclub.app.feature.reactions.models.reactionName
import com.bookclub.app.feature.reactions.models.reactionRowAccessibilityLabel
import com.bookclub.app.feature.reactions.models.reactionRowAccessibilityValue
import com.bookclub.app.ui.components.BookclubAvatar
import com.bookclub.app.ui.components.BookclubDropdownMenuItem
import com.bookclub.app.ui.theme.BookclubRadius
import com.bookclub.app.ui.theme.BookclubReactionsPageMetric
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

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
