package com.bookclub.app.feature.clubs.detail

import androidx.compose.runtime.Composable
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.ui.components.BookclubNotice

/** Tells the reader why a closed (or unrecognised-state) club offers no actions. */
@Composable
internal fun ClubReadOnlyNotice(clubState: String, copy: ProductCopy, language: ProductLanguage) {
    BookclubNotice(
        copy.text(
            if (clubState == "closed") "clubClosedNotice" else "clubUnknownStateNotice",
            language,
        ),
        false,
    )
}
