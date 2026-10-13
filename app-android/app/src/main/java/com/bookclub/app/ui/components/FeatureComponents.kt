package com.bookclub.app.ui.components

import android.animation.ValueAnimator
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import android.util.LruCache
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.indication
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.automirrored.filled.StarHalf
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.IntOffset
import androidx.compose.foundation.Image
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.bookclub.app.ui.theme.BookclubCompletion
import com.bookclub.app.ui.theme.BookclubCoverMetric
import com.bookclub.app.ui.theme.BookclubEmphasis
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.CommunityRating
import com.bookclub.app.ui.theme.BookclubIconSize
import com.bookclub.app.ui.theme.BookclubLayout
import com.bookclub.app.ui.theme.BookclubMotion
import com.bookclub.app.ui.theme.BookclubProgressBarMetric
import com.bookclub.app.ui.theme.BookclubRadius
import com.bookclub.app.ui.theme.BookclubReadingProgress
import com.bookclub.app.ui.theme.BookclubShadow
import com.bookclub.app.ui.theme.BookclubShadows
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues
import java.io.File
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

@Composable
fun BookclubSectionTitle(
    title: String,
    count: Int? = null,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    leadingIconSize: Dp = BookclubIconSize.small,
    leadingIconTint: Color = BookclubThemeValues.colors.onSurfaceVariant,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
    ) {
        leadingIcon?.let { icon ->
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(leadingIconSize),
                tint = leadingIconTint,
            )
        }
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(BookclubSpace.s1),
        ) {
            Text(
                title,
                modifier = Modifier.weight(1f).semantics { heading() },
                style = BookclubThemeValues.type.headlineLarge,
                color = BookclubThemeValues.colors.onSurface,
            )
            count?.let {
                Text(
                    it.toString(),
                    modifier = Modifier.alignByBaseline(),
                    style = BookclubThemeValues.type.labelSmall,
                    color = BookclubThemeValues.colors.onSurface.copy(alpha = BookclubEmphasis.sectionHeaderCountOpacity),
                )
            }
        }
        if (actionLabel != null && onAction != null) {
            BookclubTextButton(
                label = actionLabel,
                onClick = onAction,
                modifier = Modifier,
            )
        }
    }
}

/**
 * Identity names keep their product role at regular sizes and converge on the shared headline
 * role at Android accessibility font scales. The text is deliberately unconstrained vertically:
 * names are content, never a slot to ellipsize.
 */
@Composable
fun BookclubIdentityName(
    name: String,
    modifier: Modifier = Modifier.fillMaxWidth(),
    color: Color = BookclubThemeValues.colors.onSurface,
    standardStyle: TextStyle = BookclubThemeValues.type.displayLarge,
) {
    val style = if (LocalDensity.current.fontScale >= BookclubLayout.accessibilityStackFontScale) {
        BookclubThemeValues.type.headlineLarge
    } else {
        standardStyle
    }
    Text(
        text = name,
        modifier = modifier,
        style = style.copy(lineBreak = LineBreak.Heading),
        color = color,
    )
}

@Composable
fun BookclubCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    onClickLabel: String? = null,
    containerColor: Color = BookclubThemeValues.colors.surfaceContainerLowest,
    contentPadding: Dp = BookclubSpace.cardPaddingLg,
    contentSpacing: Dp = BookclubSpace.stackSm,
    pressInteractionSource: MutableInteractionSource? = null,
    restingShadow: BookclubShadow? = BookclubShadows.level1(),
    enabled: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(BookclubRadius.card)
    val interactionModifier = when {
        onClick != null -> Modifier.bookclubPress(
            enabled = enabled,
            onClickLabel = onClickLabel,
            role = Role.Button,
            shape = shape,
            restingShadow = restingShadow,
            onClick = onClick,
        )
        pressInteractionSource != null -> Modifier.indication(
            interactionSource = pressInteractionSource,
            indication = rememberBookclubPressIndication(shape, restingShadow),
        )
        else -> Modifier
    }
    Surface(
        modifier = modifier.fillMaxWidth().then(interactionModifier),
        shape = shape,
        color = containerColor.compositeOver(BookclubThemeValues.colors.surface),
        shadowElevation = if (onClick == null && pressInteractionSource == null) {
            restingShadow?.elevation ?: 0.dp
        } else {
            0.dp
        },
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            verticalArrangement = Arrangement.spacedBy(contentSpacing),
            content = content,
        )
    }
}

@Composable
fun BookclubSettingsGroup(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(BookclubSpace.sectionContent)) {
        BookclubSectionTitle(title)
        BookclubCard(
            contentPadding = BookclubSpace.zero,
            contentSpacing = BookclubSpace.zero,
            content = content,
        )
    }
}

@Composable
fun BookclubSettingsRow(
    title: String,
    modifier: Modifier = Modifier,
    note: String? = null,
    value: String? = null,
    actionTone: Boolean = false,
    destructive: Boolean = false,
    showsChevron: Boolean = false,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val clickable = if (onClick != null && enabled) {
        Modifier.bookclubPress(role = Role.Button, onClick = onClick)
    } else {
        Modifier
    }
    val stackValue = value != null &&
        LocalDensity.current.fontScale >= BookclubLayout.accessibilityStackFontScale
    @Composable
    fun TitleContent(modifier: Modifier) {
        Column(
            modifier = modifier.then(
                if (note == null) Modifier else Modifier.padding(vertical = BookclubSpace.stackSm),
            ),
            verticalArrangement = Arrangement.spacedBy(BookclubSpace.micro),
        ) {
            Text(
                title,
                style = BookclubThemeValues.type.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = when {
                    destructive -> BookclubThemeValues.colors.error
                    actionTone -> BookclubThemeValues.colors.primary
                    enabled -> BookclubThemeValues.colors.onSurface
                    else -> BookclubThemeValues.colors.onSurfaceVariant
                },
            )
            note?.let {
                Text(
                    it,
                    style = BookclubThemeValues.type.labelSmall,
                    color = if (destructive) BookclubThemeValues.colors.error else BookclubThemeValues.colors.onSurfaceVariant,
                )
            }
        }
    }

    @Composable
    fun Chevron() {
        if (showsChevron && onClick != null) {
            Icon(
                Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                contentDescription = null,
                modifier = Modifier.size(BookclubIconSize.small),
                tint = BookclubThemeValues.colors.outline,
            )
        }
    }

    if (stackValue) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .then(clickable)
                .heightIn(min = BookclubSpace.minimumTouchTarget)
                .padding(horizontal = BookclubSpace.cardPadding, vertical = BookclubSpace.stackSm),
            verticalArrangement = Arrangement.spacedBy(BookclubSpace.labelControl),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TitleContent(Modifier.weight(1f))
                trailing?.invoke()
                Chevron()
            }
            Text(
                text = value.orEmpty(),
                modifier = Modifier.fillMaxWidth(),
                style = BookclubThemeValues.type.bodyMedium.copy(lineBreak = LineBreak.Paragraph),
                color = BookclubThemeValues.colors.onSurfaceVariant,
            )
        }
    } else {
        Row(
            modifier = modifier
                .fillMaxWidth()
                .then(clickable)
                .heightIn(min = BookclubSpace.minimumTouchTarget)
                .padding(horizontal = BookclubSpace.cardPadding),
            horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TitleContent(Modifier.weight(1f))
            value?.let {
                Text(
                    text = it,
                    // Account facts need more room than their short labels. The
                    // 1:2 relationship is the standard row contract; accessibility
                    // sizes move the value below instead of compressing either side.
                    modifier = Modifier.weight(2f),
                    style = BookclubThemeValues.type.bodyMedium.copy(lineBreak = LineBreak.Paragraph),
                    color = BookclubThemeValues.colors.onSurfaceVariant,
                    textAlign = TextAlign.End,
                )
            }
            trailing?.invoke()
            Chevron()
        }
    }
}

@Composable
fun BookclubDivider() {
    Box(
        Modifier
            .fillMaxWidth()
            .padding(start = BookclubSpace.cardPadding)
            .height(BookclubSpace.dividerHeight)
            .background(BookclubThemeValues.colors.outlineVariant)
    )
}

@Composable
fun BookclubStatusBadge(
    text: String,
    positive: Boolean,
    modifier: Modifier = Modifier,
) {
    BookclubStatusBadge(
        label = text,
        modifier = modifier,
        tone = if (positive) BookclubStatusBadgeTone.Primary else BookclubStatusBadgeTone.Error,
    )
}

@Composable
fun BookclubCover(
    title: String,
    imageReference: String?,
    modifier: Modifier = Modifier,
    width: Dp = BookclubCoverMetric.mediumWidth,
    fillsWidth: Boolean = false,
    showsChrome: Boolean = true,
    onClick: (() -> Unit)? = null,
) {
    val accent = BookclubThemeValues.accents.forKey(title)
    val shape = RoundedCornerShape(BookclubRadius.cover)
    val restingShadow = BookclubShadows.level1()
    val interactionModifier = if (onClick == null) {
        Modifier
    } else {
        Modifier.bookclubPress(
            role = Role.Button,
            shape = shape,
            restingShadow = restingShadow,
            onClick = onClick,
        )
    }
    val slotModifier = if (fillsWidth) {
        // Claim the column before applying the caller's inset. This gives aspectRatio an
        // exact inline constraint even when the vertically scrolling parent is unbounded.
        Modifier.fillMaxWidth().then(modifier)
    } else {
        modifier.width(width)
    }
    Surface(
        modifier = slotModifier.aspectRatio(BookclubCoverMetric.widthToHeightRatio)
            .then(interactionModifier),
        shape = if (showsChrome) shape else androidx.compose.ui.graphics.RectangleShape,
        color = accent.fill,
        border = if (showsChrome) BorderStroke(0.5.dp, BookclubThemeValues.colors.onSurfaceTint10) else null,
        shadowElevation = if (showsChrome && onClick == null) restingShadow.elevation else BookclubSpace.zero,
    ) {
        val bitmap = rememberBookclubBitmap(imageReference)
        if (bitmap != null) {
            Image(
                bitmap.asImageBitmap(),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
        } else if (showsChrome) {
            Box(
                modifier = Modifier.padding(
                    if (width <= BookclubCoverMetric.smallWidth) BookclubCoverMetric.compactTitleInset
                    else BookclubCoverMetric.titleInset,
                ),
                contentAlignment = Alignment.TopStart,
            ) {
                Text(
                    title,
                    style = when {
                        width >= BookclubCoverMetric.largeWidth -> BookclubThemeValues.type.headlineSmall
                        width >= BookclubCoverMetric.mediumWidth -> BookclubThemeValues.type.labelBold
                        else -> BookclubThemeValues.type.labelSmall
                    },
                    color = accent.ink,
                    textAlign = TextAlign.Start,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** The neutral slot iOS uses when a club has not chosen a book yet. */
@Composable
fun BookclubCoverPlaceholder(
    modifier: Modifier = Modifier,
    width: Dp = BookclubCoverMetric.smallWidth,
) {
    Surface(
        modifier = modifier.width(width).aspectRatio(BookclubCoverMetric.widthToHeightRatio),
        shape = RoundedCornerShape(BookclubRadius.cover),
        color = BookclubThemeValues.colors.surfaceContainerHigh,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                Icons.Outlined.Book,
                contentDescription = null,
                tint = BookclubThemeValues.colors.outline,
                modifier = Modifier.size(
                    if (width <= BookclubCoverMetric.smallWidth) BookclubIconSize.coverPlaceholderSmall
                    else BookclubIconSize.large,
                ),
            )
        }
    }
}

@Composable
fun BookclubAvatar(
    name: String,
    localPath: String?,
    remoteReference: String?,
    modifier: Modifier = Modifier,
    size: Dp = BookclubSpace.avatarProfile,
) {
    val accent = BookclubThemeValues.accents.forKey(name)
    val bitmap = rememberBookclubBitmap(
        reference = localPath ?: remoteReference,
        identity = bookclubAvatarImageIdentity(localPath, remoteReference),
    )
    val initials = remember(name) {
        name.trim().split(Regex("\\s+"))
            .filter(String::isNotBlank)
            .take(2)
            .mapNotNull { it.firstOrNull()?.uppercase() }
            .joinToString("")
    }
    val initialsSize = with(LocalDensity.current) { (size * 0.36f).toSp() }
    Surface(
        modifier = modifier.size(size),
        shape = CircleShape,
        color = accent.fill,
    ) {
        if (bitmap != null) {
            Image(
                bitmap.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.clip(CircleShape),
            )
        } else {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    initials,
                    style = BookclubThemeValues.type.bodyMedium.copy(
                        fontSize = initialsSize,
                        lineHeight = initialsSize,
                        fontWeight = FontWeight.ExtraBold,
                    ),
                    color = accent.ink,
                )
            }
        }
    }
}

/**
 * A profile thumbnail is stored at one stable local path. The server image reference is its
 * content revision, so a successful replacement must restart the file read even though the path
 * itself is unchanged. Remote-only avatars use the reference as their identity directly.
 */
internal fun bookclubAvatarImageIdentity(localPath: String?, remoteReference: String?): String? =
    localPath?.let { "$it|${remoteReference.orEmpty()}" } ?: remoteReference

@Composable
fun BookclubProgressDial(
    fraction: Float,
    text: String?,
    modifier: Modifier = Modifier,
    diameter: Dp = BookclubSpace.readingDialLarge,
) {
    val strokeWidth = diameter * 0.08f
    Box(modifier.size(diameter), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(
            progress = { fraction.coerceIn(0f, 1f) },
            modifier = Modifier.size(diameter),
            color = BookclubReadingProgress.color(fraction),
            trackColor = BookclubThemeValues.colors.tertiaryTint16,
            strokeWidth = strokeWidth,
        )
        if (text == null) {
            Icon(
                imageVector = Icons.Filled.Book,
                contentDescription = null,
                modifier = Modifier.size(diameter * 0.30f),
                tint = BookclubThemeValues.colors.tertiary,
            )
        } else {
            Text(
                text,
                style = if (diameter >= BookclubSpace.readingDialLarge) BookclubThemeValues.type.headlineSmall
                else BookclubThemeValues.type.labelBold,
                color = BookclubThemeValues.colors.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 1,
            )
        }
    }
}

@Composable
fun BookclubProgressBar(
    fraction: Float,
    modifier: Modifier = Modifier,
    label: String? = null,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(BookclubSpace.micro),
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(BookclubProgressBarMetric.trackHeight)
                .clip(RoundedCornerShape(BookclubRadius.pill))
                .background(BookclubThemeValues.colors.surfaceContainerHigh)
        ) {
            Box(
                Modifier
                    .fillMaxWidth(fraction.coerceIn(0f, 1f))
                    .height(BookclubProgressBarMetric.trackHeight)
                    .clip(RoundedCornerShape(BookclubRadius.pill))
                    .background(BookclubReadingProgress.color(fraction))
            )
        }
        label?.let {
            Text(
                it,
                style = BookclubThemeValues.type.labelSmall,
                color = BookclubThemeValues.colors.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun BookclubBackHeader(
    label: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BookclubIconButton(
            icon = Icons.AutoMirrored.Outlined.ArrowBack,
            contentDescription = label,
            onClick = onBack,
        )
        Spacer(Modifier.weight(1f))
        trailing?.invoke()
    }
}

enum class BookclubStatusBadgeTone {
    Neutral,
    Primary,
    Progress,
    Error,
    Rating,
}

@Composable
fun BookclubStatusBadge(
    label: String,
    modifier: Modifier = Modifier,
    tone: BookclubStatusBadgeTone = BookclubStatusBadgeTone.Neutral,
    leadingIcon: ImageVector? = null,
) {
    val containerColor = when (tone) {
        BookclubStatusBadgeTone.Neutral -> BookclubThemeValues.colors.surfaceContainerHigh
        BookclubStatusBadgeTone.Primary -> BookclubThemeValues.colors.primaryFixed
        BookclubStatusBadgeTone.Progress -> BookclubThemeValues.colors.tertiaryTint10
        BookclubStatusBadgeTone.Error -> BookclubThemeValues.colors.errorContainer
        BookclubStatusBadgeTone.Rating -> BookclubThemeValues.accents.amber.fill
    }
    val contentColor = when (tone) {
        BookclubStatusBadgeTone.Neutral -> BookclubThemeValues.colors.onSurfaceVariant
        BookclubStatusBadgeTone.Primary -> BookclubThemeValues.colors.onPrimaryFixedVariant
        BookclubStatusBadgeTone.Progress -> BookclubThemeValues.colors.tertiary
        BookclubStatusBadgeTone.Error -> BookclubThemeValues.colors.onErrorContainer
        BookclubStatusBadgeTone.Rating -> BookclubThemeValues.accents.amber.ink
    }
    Surface(
        modifier = modifier.heightIn(min = BookclubSpace.badgeHeight),
        shape = RoundedCornerShape(BookclubRadius.pill),
        color = containerColor,
        contentColor = contentColor,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = BookclubSpace.stackSm, vertical = BookclubSpace.micro),
            horizontalArrangement = Arrangement.spacedBy(BookclubSpace.micro),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val icon = leadingIcon ?: if (tone == BookclubStatusBadgeTone.Rating) Icons.Filled.Star else null
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(BookclubIconSize.extraSmall),
                )
            }
            Text(
                label,
                style = BookclubThemeValues.type.labelSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** A non-interactive numeric rating badge with the sanctioned amber star icon. */
@Composable
fun BookclubRatingBadge(
    value: Double,
    modifier: Modifier = Modifier,
) {
    BookclubStatusBadge(
        label = formatRatingBadgeValue(value),
        modifier = modifier,
        tone = BookclubStatusBadgeTone.Rating,
    )
}

private fun formatRatingBadgeValue(value: Double): String = if (value % 1.0 == 0.0) {
    value.toInt().toString()
} else {
    String.format(java.util.Locale.getDefault(), "%.1f", value)
}

/**
 * What Bookclub readers think of a book, as its own element: a cobalt-tinted rounded
 * rectangle that opens with the book icon, then the star value and the voter count. It is not
 * a [BookclubStatusBadge]: that pill is reserved for status facts and the amber one beside
 * it is Google's rating. Drawn only when the API sent a rating; there is no zero state.
 * One accessibility element, because the label, value and count are one sentence.
 */
@Composable
fun BookclubCommunityRating(
    rating: CommunityRating,
    copy: ProductCopy,
    language: ProductLanguage,
    modifier: Modifier = Modifier,
    /** Reader dots, a star and the average with no fill, for rows that sit beside a tonal button. */
    inline: Boolean = false,
) {
    val colors = BookclubThemeValues.colors
    if (inline) {
        Row(
            modifier = modifier
                .heightIn(min = BookclubIconSize.small)
                .clearAndSetSemantics {
                    contentDescription = communityRatingAccessibility(rating, copy, language)
                    testTag = "community-rating"
                },
            horizontalArrangement = Arrangement.spacedBy(BookclubSpace.inlineIconLabel),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Reader dots say "other readers" without a label; the count lives on the details view.
            Row(horizontalArrangement = Arrangement.spacedBy(-BookclubSpace.inlineIconLabel)) {
                listOf(colors.primaryFixed, colors.tertiaryContainer, colors.secondaryContainer).forEach { tint ->
                    Box(Modifier.size(BookclubIconSize.small).clip(CircleShape).background(tint))
                }
            }
            Icon(
                imageVector = Icons.Filled.Star,
                contentDescription = null,
                modifier = Modifier.size(BookclubIconSize.extraSmall),
                tint = colors.primary,
            )
            Text(
                communityRatingAverageText(rating.average, language),
                style = BookclubThemeValues.type.labelBold,
                color = colors.onSurface,
            )
        }
        return
    }
    Row(
        modifier = modifier
            .heightIn(min = BookclubSpace.badgeHeight)
            .clip(RoundedCornerShape(BookclubRadius.small))
            .background(colors.primaryFixed)
            .padding(horizontal = BookclubSpace.stackSm, vertical = BookclubSpace.inlineIconLabel)
            .clearAndSetSemantics {
                contentDescription = communityRatingAccessibility(rating, copy, language)
                testTag = "community-rating"
            },
        horizontalArrangement = Arrangement.spacedBy(BookclubSpace.inlineIconLabel),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val style = BookclubThemeValues.type.labelSmall
        val color = colors.onPrimaryFixedVariant
        Text(
            copy.text("communityRatingMark", language),
            style = style,
            color = color,
            fontWeight = FontWeight.Bold,
        )
        Icon(
            imageVector = Icons.Filled.Star,
            contentDescription = null,
            modifier = Modifier.size(BookclubIconSize.extraSmall),
            tint = color,
        )
        Text(
            "${communityRatingAverageText(rating.average, language)} \u00B7 ${communityRatingVotersText(rating.count, copy, language)}",
            style = style,
            color = color,
        )
    }
}

internal fun communityRatingAverageText(average: Double, language: ProductLanguage): String =
    java.text.NumberFormat.getNumberInstance(java.util.Locale.forLanguageTag(language.tag)).apply {
        minimumFractionDigits = 0
        maximumFractionDigits = 1
    }.format(average)

internal fun communityRatingVotersText(count: Int, copy: ProductCopy, language: ProductLanguage): String =
    copy.text(
        "communityRatingVoters",
        language,
        variant = if (count == 1) 1 else 2,
        parameters = mapOf("count" to count.toString()),
    )

internal fun communityRatingAccessibility(
    rating: CommunityRating,
    copy: ProductCopy,
    language: ProductLanguage,
): String = copy.text(
    "communityRatingAccessibility",
    language,
    parameters = mapOf(
        "value" to communityRatingAverageText(rating.average, language),
        "communityRatingVoters(count)" to communityRatingVotersText(rating.count, copy, language),
    ),
)

@Composable
fun BookclubFlameMark(accessibilityLabel: String, modifier: Modifier = Modifier) {
    Icon(
        Icons.Filled.LocalFireDepartment,
        contentDescription = accessibilityLabel,
        modifier = modifier.size(BookclubIconSize.large),
        tint = BookclubThemeValues.colors.primary,
    )
}

@Composable
fun BookclubClubMark(
    name: String,
    imageReference: String?,
    modifier: Modifier = Modifier,
    size: Dp = BookclubSpace.clubMarkLarge,
) {
    BookclubAvatar(
        name = name,
        localPath = null,
        remoteReference = imageReference,
        modifier = modifier,
        size = size,
    )
}

@Composable
fun BookclubClubTape(
    clubName: String,
    active: Boolean,
    accessibilityLabel: String,
    modifier: Modifier = Modifier,
) {
    val accent = BookclubThemeValues.accents.forKey(clubName)
    var segmentWidth by remember(clubName) { mutableIntStateOf(0) }
    val transition = rememberInfiniteTransition(label = "club tape")
    val movingOffset by transition.animateFloat(
        initialValue = 0f,
        targetValue = -segmentWidth.toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(BookclubMotion.tapeMillis, easing = LinearEasing),
        ),
        label = "club tape offset",
    )

    @Composable
    fun Segment(measure: Boolean) {
        Row(
            modifier = Modifier
                .then(if (measure) Modifier.onSizeChanged { segmentWidth = it.width } else Modifier)
                .padding(end = BookclubSpace.stackSm),
            horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            repeat(3) {
                Icon(
                    Icons.Filled.Star,
                    contentDescription = null,
                    modifier = Modifier.size(BookclubIconSize.extraSmall),
                    tint = accent.ink,
                )
                Text(
                    clubName,
                    style = BookclubThemeValues.type.labelBold,
                    color = accent.ink,
                    maxLines = 1,
                )
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(BookclubSpace.controlHeightSm)
            .clip(RoundedCornerShape(BookclubRadius.pill))
            .background(accent.fill)
            .graphicsLayer {
                colorFilter = ColorFilter.colorMatrix(
                    ColorMatrix().apply {
                        setToSaturation(
                            if (active) 1f else BookclubMotion.clubTapeInactiveSaturation,
                        )
                    }
                )
            }
            .clearAndSetSemantics { contentDescription = accessibilityLabel },
        contentAlignment = Alignment.CenterStart,
    ) {
        Row(
            modifier = Modifier.offset {
                IntOffset(if (active && segmentWidth > 0) movingOffset.roundToInt() else 0, 0)
            },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            repeat(4) { Segment(measure = it == 0) }
        }
    }
}

data class BookclubCompletionStats(
    val pagesRead: Int,
    val durationDays: Int?,
    val dayStreak: Int? = null,
)

@Composable
fun BookclubFinishCelebration(
    title: String,
    body: String,
    doneLabel: String,
    onDismiss: () -> Unit,
    stats: BookclubCompletionStats? = null,
    pagesLabel: String = "",
    daysLabel: String = "",
    streakLabel: String = "",
    modifier: Modifier = Modifier,
) {
    Dialog(onDismissRequest = onDismiss) {
        Box(
            modifier.widthIn(max = BookclubCompletion.cardWidth)
                .padding(vertical = BookclubSpace.s6 * 2),
        ) {
            BookclubFinishCard(
                title = title,
                body = body,
                doneLabel = doneLabel,
                onDismiss = onDismiss,
                stats = stats,
                pagesLabel = pagesLabel,
                daysLabel = daysLabel,
                streakLabel = streakLabel,
            )
            BookclubCompletionBurst(
                Modifier.align(Alignment.TopCenter).fillMaxWidth()
                    .padding(top = BookclubSpace.s2).height(BookclubSpace.s6),
            )
        }
    }
}

@Composable
fun BookclubFinishCard(
    title: String,
    body: String,
    doneLabel: String,
    onDismiss: () -> Unit,
    stats: BookclubCompletionStats? = null,
    pagesLabel: String = "",
    daysLabel: String = "",
    streakLabel: String = "",
) {
    val colors = BookclubThemeValues.colors
    BookclubCard(contentPadding = BookclubSpace.cardPaddingLg) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
        ) {
            Icon(
                Icons.Outlined.CheckCircle,
                contentDescription = null,
                modifier = Modifier.size(BookclubSpace.s5),
                tint = colors.tertiary,
            )
            Text(title, style = BookclubThemeValues.type.headlineMedium, color = colors.onSurface, textAlign = TextAlign.Center)
            Text(body, style = BookclubThemeValues.type.bodyMedium, color = colors.onSurfaceVariant, textAlign = TextAlign.Center)
            stats?.let {
                BookclubCompletionStatsRow(
                    stats = it,
                    pagesLabel = pagesLabel,
                    daysLabel = daysLabel,
                    streakLabel = streakLabel,
                )
            }
            BookclubButton(
                label = doneLabel,
                onClick = onDismiss,
                modifier = Modifier.padding(top = BookclubSpace.s1),
                size = BookclubButtonSize.Medium,
            )
        }
    }
}

@Composable
private fun BookclubCompletionStatsRow(
    stats: BookclubCompletionStats,
    pagesLabel: String,
    daysLabel: String,
    streakLabel: String,
) {
    BookclubStatStrip(
        modifier = Modifier.padding(top = BookclubSpace.s3),
        tiles = listOfNotNull(
            BookclubStatTileSpec(
                stats.pagesRead,
                pagesLabel,
                "completion.stat.pages",
                ink = BookclubThemeValues.colors.tertiary,
            ),
            stats.durationDays?.let { BookclubStatTileSpec(it, daysLabel, "completion.stat.days") },
            stats.dayStreak?.let { BookclubStatTileSpec(it, streakLabel, "completion.stat.streak") },
        ),
    )
}

@Composable
internal fun BookclubCompletionBurst(modifier: Modifier = Modifier) {
    val allowsMotion = ValueAnimator.areAnimatorsEnabled()
    val progress = remember { Animatable(0f) }
    val colors = BookclubThemeValues.colors
    val palette = listOf(colors.primary, colors.secondary, colors.tertiary)
    LaunchedEffect(allowsMotion) {
        progress.snapTo(0f)
        if (!allowsMotion) return@LaunchedEffect
        delay(BookclubMotion.fastMillis.toLong())
        progress.animateTo(1f, tween(BookclubMotion.burstMillis * 2, easing = LinearEasing))
    }
    if (allowsMotion) {
        Box(modifier.clearAndSetSemantics {}, contentAlignment = Alignment.Center) {
            repeat(BookclubCompletion.particleCount) { index ->
                Box(
                    Modifier.graphicsLayer {
                        val position = BookclubCompletion.offset(index, progress.value)
                        translationX = position.x.toPx()
                        translationY = position.y.toPx()
                        rotationZ = BookclubCompletion.rotation(index, progress.value)
                        alpha = BookclubCompletion.opacity(progress.value)
                    }
                        .size(width = BookclubSpace.s1, height = BookclubSpace.micro)
                        .background(palette[index % palette.size], CircleShape),
                )
            }
        }
    }
}

@Composable
fun BookclubRating(
    value: Double?,
    accessibilityValue: String,
    onChange: ((Double?) -> Unit)? = null,
) {
    val displayValue = value ?: 0.0
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clearAndSetSemantics {
                contentDescription = accessibilityValue
                stateDescription = value?.let(::formatRatingValue).orEmpty()
                if (onChange != null) {
                    progressBarRangeInfo = ProgressBarRangeInfo(displayValue.toFloat(), 0f..5f, 9)
                    setProgress { requested ->
                        val next = (requested * 2f).roundToInt().coerceIn(0, 10) / 2.0
                        onChange(if (next == 0.0) null else next)
                        true
                    }
                }
            },
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        (1..5).forEach { star ->
            val fill = (displayValue - (star - 1)).coerceIn(0.0, 1.0)
            val touch = if (onChange == null) Modifier else Modifier.pointerInput(value, star) {
                detectTapGestures { offset ->
                    val next = star.toDouble() - if (offset.x < size.width / 2f) 0.5 else 0.0
                    onChange(if (value == next) null else next)
                }
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(BookclubSpace.minimumTouchTarget)
                    .then(touch),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    when {
                        fill >= 1.0 -> Icons.Filled.Star
                        fill >= 0.5 -> Icons.AutoMirrored.Filled.StarHalf
                        else -> Icons.Outlined.StarOutline
                    },
                    contentDescription = null,
                    tint = if (fill > 0.0) gradeColor(star)
                        else BookclubThemeValues.colors.outlineVariant,
                    modifier = Modifier.size(BookclubIconSize.rating),
                )
            }
        }
    }
}

@Composable
fun BookclubRatingMark(
    rating: Double,
    accessibilityLabel: String,
    modifier: Modifier = Modifier,
    size: Dp = BookclubIconSize.medium,
) {
    Row(
        modifier = modifier.clearAndSetSemantics { contentDescription = accessibilityLabel },
        horizontalArrangement = Arrangement.spacedBy(BookclubSpace.tightGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        (1..5).forEach { star ->
            val fill = (rating - (star - 1)).coerceIn(0.0, 1.0)
            Icon(
                imageVector = when {
                    fill >= 1.0 -> Icons.Filled.Star
                    fill >= 0.5 -> Icons.AutoMirrored.Filled.StarHalf
                    else -> Icons.Outlined.StarOutline
                },
                contentDescription = null,
                tint = if (fill > 0.0) gradeColor(star)
                else BookclubThemeValues.colors.outlineVariant,
                modifier = Modifier.size(size),
            )
        }
    }
}

@Composable
private fun gradeColor(star: Int): Color = when (star) {
    1 -> BookclubThemeValues.grades.one
    2 -> BookclubThemeValues.grades.two
    3 -> BookclubThemeValues.grades.three
    4 -> BookclubThemeValues.grades.four
    else -> BookclubThemeValues.grades.goldDeep
}

private fun formatRatingValue(value: Double): String =
    if (value % 1.0 == 0.0) value.toInt().toString() else value.toString()

@Composable
fun BookclubSkeletonLine(
    style: TextStyle,
    modifier: Modifier = Modifier,
    width: Dp? = null,
) {
    val density = LocalDensity.current
    val lineHeight = with(density) { style.lineHeight.toDp() }
    val inkHeight = with(density) { style.fontSize.toDp() } * BookclubLayout.skeletonInkHeightFraction
    Box(
        modifier = modifier.then(if (width == null) Modifier.fillMaxWidth() else Modifier.width(width))
            .height(lineHeight),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            Modifier.fillMaxWidth().height(inkHeight)
                .background(BookclubThemeValues.colors.surfaceContainerHigh, RoundedCornerShape(BookclubRadius.cover))
        )
    }
}

@Composable
fun BookclubSkeletonCover(width: Dp = BookclubCoverMetric.smallWidth) {
    Box(
        Modifier.width(width).aspectRatio(BookclubCoverMetric.widthToHeightRatio)
            .background(BookclubThemeValues.colors.surfaceContainerHigh, RoundedCornerShape(BookclubRadius.cover))
    )
}

@Composable
fun BookclubSkeletonCircle(size: Dp = BookclubSpace.avatarDefault) {
    Box(Modifier.size(size).background(BookclubThemeValues.colors.surfaceContainerHigh, CircleShape))
}

@Composable
fun BookclubSearchLoadingRows(label: String, showsDetails: Boolean = true) {
    val type = BookclubThemeValues.type
    Column(
        Modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = label },
        verticalArrangement = Arrangement.spacedBy(BookclubSpace.gutter),
    ) {
        repeat(3) {
            BookclubCard(contentPadding = BookclubSpace.cardPadding) {
                Row(horizontalArrangement = Arrangement.spacedBy(BookclubSpace.gutter), verticalAlignment = Alignment.Top) {
                    BookclubSkeletonCover()
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm), verticalAlignment = Alignment.Top) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
                                BookclubSkeletonLine(type.headlineSmall)
                                BookclubSkeletonLine(type.labelSmall, width = BookclubSpace.s6 * 2)
                                if (showsDetails) BookclubSkeletonLine(type.labelSmall, width = BookclubSpace.s6)
                            }
                            if (showsDetails) {
                                Box(Modifier.size(BookclubSpace.minimumTouchTarget), contentAlignment = Alignment.Center) {
                                    BookclubSkeletonCircle(BookclubIconSize.medium)
                                }
                            }
                        }
                        Row(Modifier.fillMaxWidth().padding(top = if (showsDetails) BookclubSpace.zero else BookclubSpace.s1)) {
                            if (showsDetails) Spacer(Modifier.weight(1f))
                            Box(
                                Modifier.size(width = BookclubSpace.s6 * 2, height = BookclubSpace.controlHeightSm)
                                    .background(BookclubThemeValues.colors.surfaceContainerHigh, RoundedCornerShape(BookclubRadius.pill))
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun rememberBookclubBitmap(reference: String?, identity: String? = reference): Bitmap? {
    // produceState restarts its producer when the key changes, but its value can
    // survive until that producer gets its first turn. Tag the value with the
    // request identity so a completed bitmap for the previous URL is never rendered in
    // the new slot. Resolve a cached replacement synchronously for re-entry.
    val cached = remember(identity) { identity?.let { BookclubBitmapCache.image(it) } }
    val result by produceState<BookclubBitmapResult>(
        initialValue = BookclubBitmapResult(identity, cached),
        key1 = identity,
    ) {
        val currentReference = reference ?: return@produceState
        val currentIdentity = identity
        value = BookclubBitmapResult(currentIdentity, cached)
        val cachedAtLoad = currentIdentity?.let { BookclubBitmapCache.image(it) }
        cachedAtLoad?.let {
            value = BookclubBitmapResult(currentIdentity, it)
            return@produceState
        }

        val loaded = loadBitmap(currentReference)
        if (!isActive || loaded == null) return@produceState
        currentIdentity?.let { BookclubBitmapCache.insert(it, loaded) }
        value = BookclubBitmapResult(currentIdentity, loaded)
    }
    return if (result.identity == identity) result.bitmap else cached
}

private data class BookclubBitmapResult(val identity: String?, val bitmap: Bitmap?)

/**
 * Keeps artwork available on the first composition after navigation. The caller's identity is
 * the key so local profile files can be cached for re-entry while a changed server reference
 * still creates a new entry and reads the replaced file.
 */
internal object BookclubBitmapCache {
    private val storage = object : LruCache<String, Bitmap>(8 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }

    fun image(identity: String): Bitmap? {
        return storage.get(identity)
    }

    fun insert(identity: String, bitmap: Bitmap) {
        storage.put(identity, bitmap)
    }
}

private suspend fun loadBitmap(reference: String): Bitmap? = withContext(Dispatchers.IO) {
    runCatching {
        when {
            reference.startsWith("data:image/") -> {
                val bytes = Base64.decode(reference.substringAfter(','), Base64.DEFAULT)
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            }
            reference.startsWith("http://") || reference.startsWith("https://") ->
                URL(reference.replaceFirst("http://", "https://")).openStream().use(BitmapFactory::decodeStream)
            reference.startsWith("/v1/clubs/") -> null
            else -> BitmapFactory.decodeFile(File(reference).absolutePath)
        }
    }.getOrNull()
}
