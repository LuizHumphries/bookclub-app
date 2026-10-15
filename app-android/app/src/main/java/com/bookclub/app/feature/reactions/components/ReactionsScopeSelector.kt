package com.bookclub.app.feature.reactions.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.selected
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.clubs.Club
import com.bookclub.app.core.product.reactions.ReactionsScope
import androidx.compose.ui.unit.dp
import com.bookclub.app.ui.theme.BookclubRadius
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

/** Yours/Club pill switch shown when the viewer has both personal and club scope. */
@Composable
internal fun ReactionsScopeSelector(
    copy: ProductCopy,
    language: ProductLanguage,
    scope: ReactionsScope,
    onChooseScope: (ReactionsScope) -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = BookclubSpace.stackSm),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier
                .wrapContentWidth(Alignment.CenterHorizontally)
                .border(
                    BorderStroke(BookclubRadius.hairline, BookclubThemeValues.colors.outlineVariant),
                    RoundedCornerShape(BookclubRadius.pill),
                ),
            shape = RoundedCornerShape(BookclubRadius.pill),
            color = BookclubThemeValues.colors.surfaceContainerLowest,
        ) {
            Row(
                modifier = Modifier
                    .padding(BookclubSpace.micro),
                horizontalArrangement = Arrangement.spacedBy(0.dp),
            ) {
                ReactionScopeTab(
                    label = copy.text("reactionsYours", language),
                    selected = scope == ReactionsScope.Yours,
                    onClick = { onChooseScope(ReactionsScope.Yours) },
                )
                ReactionScopeTab(
                    label = copy.text("reactionsClub", language),
                    selected = scope == ReactionsScope.Club,
                    onClick = { onChooseScope(ReactionsScope.Club) },
                )
            }
        }
    }
}
