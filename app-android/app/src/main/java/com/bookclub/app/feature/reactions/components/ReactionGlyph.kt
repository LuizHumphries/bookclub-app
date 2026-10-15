package com.bookclub.app.feature.reactions.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import com.bookclub.app.core.product.reactions.ReactionKind
import com.bookclub.app.feature.reactions.models.reactionAccent
import com.bookclub.app.feature.reactions.models.reactionGlyph
import com.bookclub.app.ui.theme.BookclubReactionsPageMetric

@Composable
internal fun ReactionGlyph(reaction: ReactionKind) {
    val accent = reactionAccent(reaction)
    Box(
        modifier = Modifier
            .size(BookclubReactionsPageMetric.reactionGlyphBox)
            .clearAndSetSemantics { },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = reactionGlyph(reaction),
            contentDescription = null,
            modifier = Modifier.size(BookclubReactionsPageMetric.reactionGlyphMark),
            tint = accent.ink,
        )
    }
}
