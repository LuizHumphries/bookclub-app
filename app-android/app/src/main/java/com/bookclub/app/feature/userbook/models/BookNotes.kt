package com.bookclub.app.feature.userbook.models

import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Public
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.clubs.Club
import com.bookclub.app.core.product.userbook.UserBookAnnotationAudience
import com.bookclub.app.core.product.userbook.UserBookAnnotationVisibility
import com.bookclub.app.ui.theme.BookclubAccent
import com.bookclub.app.ui.theme.BookclubThemeValues
internal fun perClubSelection(audience: UserBookAnnotationAudience): Set<String> =
    audience.canonicalClubBookIds.toSet().takeIf {
        audience.visibility == UserBookAnnotationVisibility.Club
    } ?: emptySet()

internal fun noteAudienceChipLabel(
    audience: UserBookAnnotationAudience,
    shared: Boolean,
    copy: ProductCopy,
    language: ProductLanguage,
): String {
    val isPrivate = audience.visibility == UserBookAnnotationVisibility.Private ||
        audience.visibility == UserBookAnnotationVisibility.Unknown
    val base = when (audience.visibility) {
        UserBookAnnotationVisibility.AllClubs -> copy.text("bookNoteAudienceAllClubs", language)
        UserBookAnnotationVisibility.Private,
        UserBookAnnotationVisibility.Unknown -> copy.text("bookNoteAudienceOnlyMe", language)
        UserBookAnnotationVisibility.Club -> if (audience.canonicalClubBookIds.size == 1) {
            copy.text("bookNoteAudienceOneClub", language)
        } else {
            copy.text(
                "bookNoteAudienceCount",
                language,
                parameters = mapOf("count" to audience.canonicalClubBookIds.size.toString()),
            )
        }
    }
    return if (shared && !isPrivate) base + copy.text("bookNoteAudienceAnonymousSuffix", language) else base
}

internal const val NOTE_PREVIEW_LIMIT = 3

internal fun notePrivacyIcon(mode: UserBookAnnotationVisibility): androidx.compose.ui.graphics.vector.ImageVector = when (mode) {
    UserBookAnnotationVisibility.AllClubs -> Icons.Outlined.Public
    UserBookAnnotationVisibility.Private, UserBookAnnotationVisibility.Unknown -> Icons.Outlined.Lock
    UserBookAnnotationVisibility.Club -> Icons.Outlined.Groups
}

@Composable
internal fun noteAccent(audience: UserBookAnnotationAudience): BookclubAccent = when (audience.visibility) {
    UserBookAnnotationVisibility.AllClubs -> BookclubThemeValues.accents.moss
    UserBookAnnotationVisibility.Private, UserBookAnnotationVisibility.Unknown -> BookclubThemeValues.accents.cobalt
    UserBookAnnotationVisibility.Club -> BookclubThemeValues.accents.amber
}
