package com.bookclub.app.ui

import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.communitynotes.CommunityRating
import com.bookclub.app.ui.components.communityRatingAccessibility
import com.bookclub.app.ui.components.communityRatingAverageText
import com.bookclub.app.ui.components.communityRatingVotersText
import org.junit.Assert.assertEquals
import org.junit.Test

class CommunityRatingFormatTest {
    private val copy = ProductCopy.forTesting(
        mapOf(
            "communityRatingVoters.1" to ("1 vote" to "1 voto"),
            "communityRatingVoters.2" to ("{count} votes" to "{count} votos"),
            "communityRatingAccessibility" to (
                "Bookclub rating {value} out of 5 from {communityRatingVoters(count)}" to
                    "Avaliação do Bookclub {value} de 5 com {communityRatingVoters(count)}"
                ),
        ),
    )

    @Test
    fun averageUsesTheLanguageDecimalSeparator() {
        assertEquals("4.5", communityRatingAverageText(4.5, ProductLanguage.EnglishUS))
        assertEquals("4,5", communityRatingAverageText(4.5, ProductLanguage.PortugueseBR))
        assertEquals("4", communityRatingAverageText(4.0, ProductLanguage.EnglishUS))
    }

    @Test
    fun votersPluralizeFromOneVoter() {
        assertEquals("1 vote", communityRatingVotersText(1, copy, ProductLanguage.EnglishUS))
        assertEquals("12 votos", communityRatingVotersText(12, copy, ProductLanguage.PortugueseBR))
    }

    @Test
    fun accessibilityNestsTheVoterPhrase() {
        assertEquals(
            "Bookclub rating 3.5 out of 5 from 1 vote",
            communityRatingAccessibility(CommunityRating(3.5, 1), copy, ProductLanguage.EnglishUS),
        )
    }
}
