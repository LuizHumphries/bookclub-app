package com.bookclub.app.ui.components

import com.bookclub.app.ui.theme.BookclubAccent

/** The glyph tile may describe content with an accent or remain neutral for a transport failure. */
sealed interface BookclubEmptyStateTone {
    data object Neutral : BookclubEmptyStateTone
    data class Accent(val value: BookclubAccent) : BookclubEmptyStateTone
}
