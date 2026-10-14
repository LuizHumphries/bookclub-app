package com.bookclub.app.feature.reactions

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.reactions.ReactionsScope
import com.bookclub.app.core.product.clubs.Club
import com.bookclub.app.ui.components.BookclubIconButton
import com.bookclub.app.ui.theme.BookclubRadius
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
        verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1),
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
        if (hasBothScopes) {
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
                        horizontalArrangement = Arrangement.spacedBy(BookclubSpace.micro),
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
    }
}
