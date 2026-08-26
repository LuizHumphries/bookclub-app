package com.bookclub.app.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.Image
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.bookclub.app.ui.theme.BookclubIconSize
import com.bookclub.app.ui.theme.BookclubRadius
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues
import java.io.File
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun BookclubSectionTitle(title: String, modifier: Modifier = Modifier) {
    Text(
        title,
        modifier = modifier.fillMaxWidth(),
        style = BookclubThemeValues.type.headlineSmall,
        color = BookclubThemeValues.colors.onSurface,
    )
}

@Composable
fun BookclubCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val clickModifier = if (onClick == null) Modifier else Modifier.clickable(role = Role.Button, onClick = onClick)
    Surface(
        modifier = modifier.fillMaxWidth().then(clickModifier),
        shape = RoundedCornerShape(BookclubRadius.card),
        color = BookclubThemeValues.colors.surfaceContainerLowest,
        shadowElevation = 2.dp,
    ) {
        Column(
            modifier = Modifier.padding(BookclubSpace.cardPadding),
            verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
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
    destructive: Boolean = false,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val clickable = if (onClick != null && enabled) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier
    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(clickable)
            .padding(horizontal = BookclubSpace.cardPadding, vertical = BookclubSpace.stackSm),
        horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(BookclubSpace.micro),
        ) {
            Text(
                title,
                style = BookclubThemeValues.type.bodyMedium,
                color = when {
                    destructive -> BookclubThemeValues.colors.error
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
        value?.let {
            Text(
                it,
                style = BookclubThemeValues.type.labelBold,
                color = BookclubThemeValues.colors.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.End,
            )
        }
        trailing?.invoke()
    }
}

@Composable
fun BookclubDivider() {
    Box(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = BookclubSpace.cardPadding)
            .height(1.dp)
            .background(BookclubThemeValues.colors.outlineVariant)
    )
}

@Composable
fun BookclubStatusBadge(
    text: String,
    positive: Boolean,
    modifier: Modifier = Modifier,
) {
    val accent = if (positive) BookclubThemeValues.accents.moss else BookclubThemeValues.accents.amber
    Surface(
        modifier = modifier,
        color = accent.fill,
        contentColor = accent.ink,
        shape = RoundedCornerShape(BookclubRadius.pill),
    ) {
        Text(
            text,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            style = BookclubThemeValues.type.labelSmall,
        )
    }
}

@Composable
fun BookclubCover(
    title: String,
    imageReference: String?,
    modifier: Modifier = Modifier,
    width: Dp = 76.dp,
) {
    val accent = BookclubThemeValues.accents.forKey(title)
    Surface(
        modifier = modifier.width(width).aspectRatio(2f / 3f),
        shape = RoundedCornerShape(BookclubRadius.cover),
        color = accent.fill,
        border = BorderStroke(1.dp, accent.ink.copy(alpha = 0.18f)),
    ) {
        val bitmap = rememberBookclubBitmap(imageReference)
        if (bitmap != null) {
            Image(
                bitmap.asImageBitmap(),
                contentDescription = null,
                modifier = Modifier.fillMaxWidth(),
                contentScale = ContentScale.Crop,
            )
        } else {
            Box(Modifier.padding(BookclubSpace.s1), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        Icons.Outlined.AutoStories,
                        contentDescription = null,
                        tint = accent.ink,
                        modifier = Modifier.size(BookclubIconSize.large),
                    )
                    Spacer(Modifier.height(BookclubSpace.s1))
                    Text(
                        title,
                        style = BookclubThemeValues.type.labelSmall,
                        color = accent.ink,
                        textAlign = TextAlign.Center,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
fun BookclubAvatar(
    name: String,
    localPath: String?,
    remoteReference: String?,
    modifier: Modifier = Modifier,
    size: Dp = 84.dp,
) {
    val accent = BookclubThemeValues.accents.forKey(name)
    val bitmap = rememberBookclubBitmap(localPath ?: remoteReference)
    Surface(
        modifier = modifier.size(size),
        shape = CircleShape,
        color = accent.fill,
        border = BorderStroke(2.dp, accent.ink.copy(alpha = 0.25f)),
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
                    name.trim().firstOrNull()?.uppercase() ?: "B",
                    style = BookclubThemeValues.type.headlineLarge,
                    color = accent.ink,
                )
            }
        }
    }
}

@Composable
fun BookclubProgressDial(
    fraction: Float,
    text: String,
    modifier: Modifier = Modifier,
) {
    Box(modifier.size(64.dp), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(
            progress = { fraction.coerceIn(0f, 1f) },
            modifier = Modifier.size(64.dp),
            color = BookclubThemeValues.colors.tertiary,
            trackColor = BookclubThemeValues.colors.surfaceContainerHigh,
            strokeWidth = 6.dp,
        )
        Text(
            text,
            style = BookclubThemeValues.type.labelSmall,
            color = BookclubThemeValues.colors.onSurface,
            textAlign = TextAlign.Center,
        )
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
                .height(6.dp)
                .clip(RoundedCornerShape(BookclubRadius.pill))
                .background(BookclubThemeValues.colors.surfaceContainerHigh)
        ) {
            Box(
                Modifier
                    .fillMaxWidth(fraction.coerceIn(0f, 1f))
                    .height(6.dp)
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
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = label)
        }
        Spacer(Modifier.weight(1f))
        trailing?.invoke()
    }
}

@Composable
fun BookclubBadge(
    label: String,
    modifier: Modifier = Modifier,
    progress: Boolean = false,
) {
    Surface(
        modifier = modifier.widthIn(max = 220.dp),
        shape = RoundedCornerShape(BookclubRadius.pill),
        color = if (progress) BookclubThemeValues.colors.tertiary.copy(alpha = 0.12f)
        else BookclubThemeValues.colors.surfaceContainerLow,
        contentColor = if (progress) BookclubThemeValues.colors.tertiary
        else BookclubThemeValues.colors.onSurfaceVariant,
    ) {
        Text(
            label,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            style = BookclubThemeValues.type.labelSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun BookclubClubMark(
    name: String,
    imageReference: String?,
    modifier: Modifier = Modifier,
    size: Dp = 64.dp,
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
fun BookclubRating(
    value: Double?,
    accessibilityValue: String,
    onChange: ((Double?) -> Unit)? = null,
) {
    val displayValue = value ?: 0.0
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (onChange == null) {
                    Modifier.clearAndSetSemantics {
                        contentDescription = accessibilityValue
                        stateDescription = displayValue.toString()
                    }
                } else {
                    Modifier
                }
            ),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        (1..5).forEach { star ->
            val selected = displayValue >= star
            IconButton(
                onClick = {
                    val next = star.toDouble()
                    onChange?.invoke(if (value == next) null else next)
                },
                enabled = onChange != null,
                modifier = Modifier.size(BookclubSpace.minimumTouchTarget),
            ) {
                Icon(
                    Icons.Filled.Star,
                    contentDescription = if (onChange == null) null else "$accessibilityValue: $star",
                    tint = if (selected) BookclubThemeValues.grades.goldDeep
                    else BookclubThemeValues.colors.outlineVariant,
                )
            }
        }
    }
}

@Composable
fun BookclubSkeletonRows(label: String, rows: Int = 3) {
    Column(
        modifier = Modifier.clearAndSetSemantics { contentDescription = label },
        verticalArrangement = Arrangement.spacedBy(BookclubSpace.gutter),
    ) {
        repeat(rows) {
            Surface(
                modifier = Modifier.fillMaxWidth().height(112.dp),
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
