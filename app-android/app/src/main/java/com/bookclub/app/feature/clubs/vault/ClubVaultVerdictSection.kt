package com.bookclub.app.feature.clubs.vault

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.clubs.*
import com.bookclub.app.core.product.reactions.*
import com.bookclub.app.core.product.userbook.*
import com.bookclub.app.ui.components.*
import com.bookclub.app.ui.theme.*

@Composable
internal fun ClubVaultVerdictSection(
    shared: List<SharedClubBookEntry>?,
    sharedError: String?,
    viewerRating: Double?,
    copy: ProductCopy,
    language: ProductLanguage,
) {
    Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
        BookclubSectionTitle(copy.text("clubVaultVerdictTitle", language))
        val ratings = shared.orEmpty().mapNotNull(SharedClubBookEntry::rating) +
            listOfNotNull(viewerRating)
        if (shared == null && sharedError == null) {
            ClubVaultVerdictLoading()
        } else {
            ClubVaultVerdict(ratings, copy, language)
        }
    }
}
