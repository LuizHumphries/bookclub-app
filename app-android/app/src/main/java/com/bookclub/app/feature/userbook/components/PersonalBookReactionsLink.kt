package com.bookclub.app.feature.userbook.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.bookclub.app.app.AppRoute
import com.bookclub.app.core.product.reactions.ReactionsRoute
import com.bookclub.app.core.product.reactions.ReactionsScope
import com.bookclub.app.feature.clubs.vault.ClubReactionsCard
import com.bookclub.app.ui.components.BookclubCard
import com.bookclub.app.ui.components.BookclubSectionTitle
import com.bookclub.app.ui.LocalNavigation
import com.bookclub.app.ui.theme.BookclubSpace

@Composable
internal fun PersonalBookReactionsLink(
    userBookID: String,
    title: String,
    seeAllLabel: String,
) {
    val navigate = LocalNavigation.current
    Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
        BookclubSectionTitle(title = title)
        BookclubCard(
            onClick = {
                navigate(
                    AppRoute.Reactions(
                        ReactionsRoute(userBookId = userBookID, initialScope = ReactionsScope.Yours),
                    ),
                )
            },
            onClickLabel = seeAllLabel,
            modifier = Modifier.testTag("reactions.open"),
            contentPadding = BookclubSpace.zero,
        ) {
            ClubReactionsCard(
                label = seeAllLabel,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
