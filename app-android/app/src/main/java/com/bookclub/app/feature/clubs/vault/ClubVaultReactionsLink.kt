package com.bookclub.app.feature.clubs.vault

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import com.bookclub.app.app.AppRoute
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.clubs.*
import com.bookclub.app.core.product.reactions.*
import com.bookclub.app.core.product.userbook.*
import com.bookclub.app.feature.reactions.components.ClubReactionsCard
import com.bookclub.app.ui.components.*
import com.bookclub.app.ui.theme.*

@Composable
internal fun ClubVaultReactionsLink(
    userBookId: String?,
    clubId: String,
    clubBookId: String,
    copy: ProductCopy,
    language: ProductLanguage,
    actions: BookclubActions,
) {
    Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
        BookclubSectionTitle(copy.text("reactionsTitle", language))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .bookclubPress {
                    actions.openDetail(
                        AppRoute.Reactions(
                            ReactionsRoute(
                                userBookId = userBookId,
                                clubId = clubId,
                                clubBookId = clubBookId,
                                initialScope = ReactionsScope.Club,
                            ),
                        ),
                    )
                }
                .semantics {
                    this.role = Role.Button
                    contentDescription = copy.text("reactionsSeeAll", language)
                },
        ) {
            ClubReactionsCard(label = copy.text("reactionsSeeAll", language))
        }
    }
}
