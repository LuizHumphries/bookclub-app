package com.bookclub.app.feature.userbook

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.bookclub.app.app.AppRoute
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.reactions.ReactionsRoute
import com.bookclub.app.core.product.reactions.ReactionsScope
import com.bookclub.app.feature.reactions.ClubReactionsCard
import com.bookclub.app.ui.components.BookclubCard
import com.bookclub.app.ui.components.BookclubSectionTitle
import com.bookclub.app.ui.theme.BookclubSpace

@Composable
internal fun PersonalBookReactionsLink(
    userBookId: String,
    copy: ProductCopy,
    language: ProductLanguage,
    actions: BookclubActions,
) {
    Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
        BookclubSectionTitle(title = copy.text("reactionsTitle", language))
        BookclubCard(
            onClick = {
                actions.openDetail(
                    AppRoute.Reactions(
                        com.bookclub.app.core.product.reactions.ReactionsRoute(
                            userBookId = userBookId,
                            initialScope = com.bookclub.app.core.product.reactions.ReactionsScope.Yours,
                        ),
                    ),
                )
            },
            onClickLabel = copy.text("reactionsSeeAll", language),
            modifier = Modifier.testTag("reactions.open"),
            contentPadding = BookclubSpace.zero,
        ) {
            ClubReactionsCard(
                label = copy.text("reactionsSeeAll", language),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
