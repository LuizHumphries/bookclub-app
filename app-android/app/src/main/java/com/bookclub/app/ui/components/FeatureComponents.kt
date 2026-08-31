package com.bookclub.app.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.animation.core.LinearEasing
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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.IntOffset
import androidx.compose.foundation.Image
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.bookclub.app.ui.theme.BookclubIconSize
import com.bookclub.app.ui.theme.BookclubLayout
import com.bookclub.app.ui.theme.BookclubMotion
import com.bookclub.app.ui.theme.BookclubRadius
import com.bookclub.app.ui.theme.BookclubShadows
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues
import java.io.File
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

@Composable
fun BookclubSectionTitle(title: String, modifier: Modifier = Modifier) {
    Text(
        title,
        modifier = modifier.fillMaxWidth(),
        style = BookclubThemeValues.type.labelBold,
        color = BookclubThemeValues.colors.onSurfaceVariant,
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
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(BookclubRadius.card)
    val restingShadow = BookclubShadows.level1()
    val interactionModifier = when {
        onClick != null -> Modifier.bookclubPress(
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
        color = containerColor,
        shadowElevation = if (onClick == null && pressInteractionSource == null) {
            restingShadow.elevation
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
    Column(modifier, verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
        Text(
            title,
            style = BookclubThemeValues.type.labelBold,
            color = BookclubThemeValues.colors.onSurfaceVariant,
        )
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(BookclubRadius.card),
            color = BookclubThemeValues.colors.surfaceContainerLowest,
            content = {
                Column(content = content)
            },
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
    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(clickable)
            .heightIn(min = BookclubSpace.minimumTouchTarget)
            .padding(horizontal = BookclubSpace.cardPadding),
        horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier
                .then(if (note == null) Modifier else Modifier.padding(vertical = BookclubSpace.stackSm)),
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
        Spacer(Modifier.weight(1f))
        value?.let {
            Text(
                it,
                style = BookclubThemeValues.type.bodyMedium,
                color = BookclubThemeValues.colors.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.End,
            )
        }
        trailing?.invoke()
        if (showsChevron && onClick != null) {
            Icon(
                Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                contentDescription = null,
                modifier = Modifier.size(BookclubIconSize.small),
                tint = BookclubThemeValues.colors.outline,
            )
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
    BookclubBadge(
        label = text,
        modifier = modifier,
        tone = if (positive) BookclubBadgeTone.Primary else BookclubBadgeTone.Error,
    )
}

@Composable
fun BookclubCover(
    title: String,
    imageReference: String?,
    modifier: Modifier = Modifier,
    width: Dp = BookclubSpace.coverWidthMd,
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
    Surface(
        modifier = modifier.width(width).aspectRatio(2f / 3f).then(interactionModifier),
        shape = shape,
        color = accent.fill,
        border = BorderStroke(0.5.dp, BookclubThemeValues.colors.onSurfaceTint10),
        shadowElevation = if (onClick == null) restingShadow.elevation else 0.dp,
    ) {
        val bitmap = rememberBookclubBitmap(imageReference)
        if (bitmap != null) {
            Image(
                bitmap.asImageBitmap(),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
        } else {
            Box(
                modifier = Modifier.padding(
                    if (width <= BookclubSpace.coverWidthSm) BookclubSpace.coverInsetSm
                    else BookclubSpace.coverInset,
                ),
                contentAlignment = Alignment.TopStart,
            ) {
                Text(
                    title,
                    style = when {
                        width >= BookclubSpace.coverWidthLg -> BookclubThemeValues.type.headlineSmall
                        width >= BookclubSpace.coverWidthMd -> BookclubThemeValues.type.labelBold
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
    width: Dp = BookclubSpace.coverWidthSm,
) {
    Surface(
        modifier = modifier.width(width).aspectRatio(2f / 3f),
        shape = RoundedCornerShape(BookclubRadius.cover),
        color = BookclubThemeValues.colors.surfaceContainerHigh,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                Icons.Outlined.Book,
                contentDescription = null,
                tint = BookclubThemeValues.colors.outline,
                modifier = Modifier.size(
                    if (width <= BookclubSpace.coverWidthSm) BookclubIconSize.coverPlaceholderSmall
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
    val bitmap = rememberBookclubBitmap(localPath ?: remoteReference)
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
            color = BookclubThemeValues.colors.tertiary,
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
                .height(BookclubSpace.progressBarHeight)
                .clip(RoundedCornerShape(BookclubRadius.pill))
                .background(BookclubThemeValues.colors.surfaceContainerHigh)
        ) {
            Box(
                Modifier
                    .fillMaxWidth(fraction.coerceIn(0f, 1f))
                    .height(BookclubSpace.progressBarHeight)
                    .clip(RoundedCornerShape(BookclubRadius.pill))
                    .background(BookclubThemeValues.colors.tertiary)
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

enum class BookclubBadgeTone {
    Neutral,
    Primary,
    Progress,
    Error,
    Rating,
}

@Composable
fun BookclubBadge(
    label: String,
    modifier: Modifier = Modifier,
    tone: BookclubBadgeTone = BookclubBadgeTone.Neutral,
    leadingIcon: ImageVector? = null,
) {
    val containerColor = when (tone) {
        BookclubBadgeTone.Neutral -> BookclubThemeValues.colors.surfaceContainerHigh
        BookclubBadgeTone.Primary -> BookclubThemeValues.colors.primaryFixed
        BookclubBadgeTone.Progress -> BookclubThemeValues.colors.tertiaryContainer
        BookclubBadgeTone.Error -> BookclubThemeValues.colors.errorContainer
        BookclubBadgeTone.Rating -> BookclubThemeValues.accents.amber.fill
    }
    val contentColor = when (tone) {
        BookclubBadgeTone.Neutral -> BookclubThemeValues.colors.onSurfaceVariant
        BookclubBadgeTone.Primary -> BookclubThemeValues.colors.onPrimaryFixedVariant
        BookclubBadgeTone.Progress -> BookclubThemeValues.colors.onTertiary
        BookclubBadgeTone.Error -> BookclubThemeValues.colors.onErrorContainer
        BookclubBadgeTone.Rating -> BookclubThemeValues.accents.amber.ink
    }
    Surface(
        modifier = modifier.widthIn(max = 220.dp).heightIn(min = BookclubSpace.badgeHeight),
        shape = RoundedCornerShape(BookclubRadius.pill),
        color = containerColor,
        contentColor = contentColor,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = BookclubSpace.stackSm, vertical = BookclubSpace.micro),
            horizontalArrangement = Arrangement.spacedBy(BookclubSpace.micro),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val icon = leadingIcon ?: if (tone == BookclubBadgeTone.Rating) Icons.Filled.Star else null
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
    BookclubBadge(
        label = formatRatingBadgeValue(value),
        modifier = modifier,
        tone = BookclubBadgeTone.Rating,
    )
}

private fun formatRatingBadgeValue(value: Double): String = if (value % 1.0 == 0.0) {
    value.toInt().toString()
} else {
    String.format(java.util.Locale.getDefault(), "%.1f", value)
}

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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookclubFinishCelebration(
    title: String,
    body: String,
    doneLabel: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = BookclubThemeValues.colors
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        modifier = modifier,
        shape = RoundedCornerShape(
            topStart = BookclubRadius.card,
            topEnd = BookclubRadius.card,
        ),
        containerColor = Color.Transparent,
        contentColor = colors.onSurface,
        tonalElevation = 0.dp,
        scrimColor = colors.onSurface.copy(alpha = BookclubLayout.sheetScrimAlpha),
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(
                topStart = BookclubRadius.card,
                topEnd = BookclubRadius.card,
            ),
            color = colors.surfaceContainerLowest,
            shadowElevation = BookclubShadows.level3().elevation,
        ) {
            Column(
                modifier = Modifier.padding(BookclubSpace.cardPaddingLg),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
            ) {
                Icon(
                    Icons.Outlined.CheckCircle,
                    contentDescription = null,
                    modifier = Modifier.size(BookclubIconSize.celebration),
                    tint = colors.tertiary,
                )
                Text(
                    title,
                    style = BookclubThemeValues.type.headlineMedium,
                    color = colors.onSurface,
                    textAlign = TextAlign.Center,
                )
                Text(
                    body,
                    style = BookclubThemeValues.type.bodyMedium,
                    color = colors.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                BookclubButton(
                    label = doneLabel,
                    onClick = onDismiss,
                    modifier = Modifier.widthIn(max = 180.dp),
                    size = BookclubButtonSize.Medium,
                    fullWidth = false,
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
fun BookclubSkeletonRows(label: String, rows: Int = 3) {
    Column(
        modifier = Modifier.clearAndSetSemantics { contentDescription = label },
        verticalArrangement = Arrangement.spacedBy(BookclubSpace.gutter),
    ) {
        repeat(rows) {
            Surface(
                modifier = Modifier.fillMaxWidth().height(BookclubSpace.skeletonRowHeight),
                color = BookclubThemeValues.colors.surfaceContainerHigh,
                shape = RoundedCornerShape(BookclubRadius.card),
                content = {},
            )
        }
    }
}

@Composable
private fun rememberBookclubBitmap(reference: String?): Bitmap? {
    val bitmap by produceState<Bitmap?>(initialValue = null, key1 = reference) {
        value = reference?.let { loadBitmap(it) }
    }
    return bitmap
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
            else -> BitmapFactory.decodeFile(File(reference).absolutePath)
        }
    }.getOrNull()
}
