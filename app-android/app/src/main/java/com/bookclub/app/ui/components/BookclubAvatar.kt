package com.bookclub.app.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import com.bookclub.app.core.avatar.AvatarPreset
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

private val skippedInitialWords = setOf("do", "da", "de", "dos", "das", "e", "of", "the", "and")

/**
 * Up to two initials, from the first and last meaningful word. Portuguese names are full of
 * "do"/"da"/"de", which are not initials. Mirrors iOS `BookclubAvatar.initials`.
 */
internal fun bookclubAvatarInitials(name: String): String {
    val words = name.split(Regex("[^\\p{L}\\p{N}]+"))
        .filter { it.isNotEmpty() && it.lowercase() !in skippedInitialWords }
    val first = words.firstOrNull() ?: return "?"
    val last = words.last()
    if (words.size == 1) return first.take(2).uppercase()
    return (first.take(1) + last.take(1)).uppercase()
}

/**
 * A preset drawable when [preset] is a known key, otherwise initials on the accent derived from
 * [id] (falling back to [name] while an id is unknown). Mirrors iOS `BookclubAvatar`.
 */
@Composable
fun BookclubAvatar(
    name: String = "",
    id: String = "",
    preset: String? = null,
    size: Dp = BookclubSpace.avatarDefault,
    modifier: Modifier = Modifier,
) {
    val drawable = AvatarPreset.drawable(preset)
    if (drawable != null) {
        Surface(modifier = modifier.size(size), shape = CircleShape, color = BookclubThemeValues.colors.surfaceContainerLowest) {
            Image(
                painter = painterResource(drawable),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(size),
            )
        }
        return
    }
    val accent = BookclubThemeValues.accents.forKey(id.ifEmpty { name })
    val initials = remember(name) { bookclubAvatarInitials(name) }
    val initialsSize = with(LocalDensity.current) { (size * 0.36f).toSp() }
    Surface(
        modifier = modifier.size(size),
        shape = CircleShape,
        color = accent.fill,
    ) {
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
