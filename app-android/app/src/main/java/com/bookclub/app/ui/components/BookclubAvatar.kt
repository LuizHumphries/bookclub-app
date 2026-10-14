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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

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
