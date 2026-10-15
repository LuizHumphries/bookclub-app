package com.bookclub.app.feature.reactions.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.clubs.Club
import com.bookclub.app.core.product.reactions.ReactionsScope
import com.bookclub.app.ui.components.BookclubIconButton
import com.bookclub.app.ui.theme.BookclubReactionsPageMetric
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

/** Back row, title, book and Club identity, and the Yours/Club scope switch. */
@Composable
internal fun ReactionsHeader(
    copy: ProductCopy,
    language: ProductLanguage,
    bookTitle: String,
    clubIdentity: String?,
    hasBothScopes: Boolean,
    scope: ReactionsScope,
    onBack: () -> Unit,
    onChooseScope: (ReactionsScope) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth(),
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .heightIn(min = BookclubReactionsPageMetric.rowActionBox),
        ) {
            BookclubIconButton(
                icon = Icons.AutoMirrored.Outlined.ArrowBack,
                contentDescription = copy.text("backAction", language),
                onClick = onBack,
                modifier = Modifier.align(Alignment.CenterStart),
            )
            Text(
                copy.text("reactionsTitle", language),
                modifier = Modifier.align(Alignment.Center).semantics { heading() },
                style = BookclubThemeValues.type.headlineLarge,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = BookclubSpace.s1),
            verticalArrangement = Arrangement.spacedBy(BookclubSpace.tightGap),
        ) {
            Text(
                bookTitle,
                modifier = Modifier.fillMaxWidth(),
                style = BookclubThemeValues.type.bodyLarge,
                color = BookclubThemeValues.colors.onSurfaceVariant,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
            if (clubIdentity != null) {
                Text(
                    clubIdentity,
                    modifier = Modifier.fillMaxWidth(),
                    style = BookclubThemeValues.type.labelBold,
                    color = BookclubThemeValues.colors.onSurfaceVariant,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
            }
        }
        if (hasBothScopes) {
            ReactionsScopeSelector(
                copy = copy,
                language = language,
                scope = scope,
                onChooseScope = onChooseScope,
            )
        }
    }
}
