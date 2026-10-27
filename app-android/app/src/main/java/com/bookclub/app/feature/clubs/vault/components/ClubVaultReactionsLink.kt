package com.bookclub.app.feature.clubs.vault.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.RectangleShape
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
import com.bookclub.app.ui.LocalNavigation
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.core.copy.clubReactionsTitle
import com.bookclub.app.core.product.clubs.*
import com.bookclub.app.core.product.reactions.*
import com.bookclub.app.core.product.userbook.*
import com.bookclub.app.feature.clubs.vault.ClubReactionsCard
import com.bookclub.app.ui.components.*
import com.bookclub.app.ui.theme.*

@Composable
internal fun ClubVaultReactionsLink(
    clubID: String, clubBookID: String, userBookID: String?, copy: BookclubCopy,
) {
    val navigate = LocalNavigation.current
    Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
        BookclubSectionTitle(copy.clubReactionsTitle)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(interactionSource = remember { MutableInteractionSource() },
                    indication = rememberBookclubPressIndication(RectangleShape, null, null)) {
                    navigate(
                        AppRoute.Reactions(
                            ReactionsRoute(
                                userBookId = userBookID,
                                clubId = clubID,
                                clubBookId = clubBookID,
                                initialScope = ReactionsScope.Club,
                            ),
                        ),
                    )
                }
                .semantics {
                    this.role = Role.Button
                    contentDescription = copy.text("reactionsSeeAll")
                },
        ) {
            ClubReactionsCard(label = copy.text("reactionsSeeAll"))
        }
    }
}
