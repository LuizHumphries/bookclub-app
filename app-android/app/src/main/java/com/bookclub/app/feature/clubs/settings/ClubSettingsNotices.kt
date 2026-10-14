package com.bookclub.app.feature.clubs.settings

import androidx.compose.runtime.Composable
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.clubs.Club
import com.bookclub.app.ui.components.BookclubNotice

/** Why the form may be read-only. */
@Composable
fun ClubSettingsNotices(club: Club, copy: ProductCopy, language: ProductLanguage) {
    if (club.state != "open") {
        BookclubNotice(
            copy.text(if (club.state == "closed") "clubClosedNotice" else "clubUnknownStateNotice", language),
            false,
        )
    }
}
