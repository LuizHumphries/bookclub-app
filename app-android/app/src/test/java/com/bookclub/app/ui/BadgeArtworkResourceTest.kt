package com.bookclub.app.ui

import com.bookclub.app.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BadgeArtworkResourceTest {
    @Test
    fun everyKnownBadgeIdUsesAnExplicitDrawableReference() {
        val expected = mapOf(
            "alpha_tester" to R.drawable.alpha_tester,
            "first_book_added" to R.drawable.first_book_added,
            "first_club_created" to R.drawable.first_club_created,
            "first_club_joined" to R.drawable.first_club_joined,
            "first_book_completed" to R.drawable.first_book_completed,
            "first_club_book_completed" to R.drawable.first_club_book_completed,
            "first_reaction" to R.drawable.first_reaction,
            "first_annotation" to R.drawable.first_annotation,
            "library_books_2" to R.drawable.library_books_2,
            "library_books_5" to R.drawable.library_books_5,
            "library_books_10" to R.drawable.library_books_10,
            "library_books_15" to R.drawable.library_books_15,
            "library_books_25" to R.drawable.library_books_25,
            "library_books_50" to R.drawable.library_books_50,
            "library_books_100" to R.drawable.library_books_100,
            "library_books_150" to R.drawable.library_books_150,
            "library_books_200" to R.drawable.library_books_200,
            "library_books_250" to R.drawable.library_books_250,
            "library_books_500" to R.drawable.library_books_500,
            "library_books_1000" to R.drawable.library_books_1000,
            "reading_books_2" to R.drawable.reading_books_2,
            "reading_books_5" to R.drawable.reading_books_5,
            "reading_books_10" to R.drawable.reading_books_10,
            "reading_books_15" to R.drawable.reading_books_15,
            "reading_books_25" to R.drawable.reading_books_25,
            "reading_books_50" to R.drawable.reading_books_50,
            "reading_books_100" to R.drawable.reading_books_100,
            "reading_books_150" to R.drawable.reading_books_150,
            "reading_books_200" to R.drawable.reading_books_200,
            "reading_books_250" to R.drawable.reading_books_250,
            "reading_books_500" to R.drawable.reading_books_500,
            "reading_books_1000" to R.drawable.reading_books_1000,
            "duration_under_1_day" to R.drawable.duration_under_1_day,
            "duration_under_2_days" to R.drawable.duration_under_2_days,
            "duration_under_7_days" to R.drawable.duration_under_7_days,
            "duration_under_30_days" to R.drawable.duration_under_30_days,
            "duration_over_100_through_200_days" to R.drawable.duration_over_100_through_200_days,
            "duration_over_200_through_365_days" to R.drawable.duration_over_200_through_365_days,
            "duration_over_365_days" to R.drawable.duration_over_365_days,
        )

        assertEquals(expected, badgeArtworkResourceIDs)
        assertTrue(expected.values.all { it != 0 })
        assertEquals(0, badgeArtworkResourceId("future_server_badge"))
    }

    @Test
    fun decorativePreviewUsesExplicitReferencesForEachBundledAsset() {
        assertEquals(
            listOf(
                R.drawable.alpha_tester,
                R.drawable.first_book_added,
                R.drawable.first_club_created,
                R.drawable.first_club_joined,
                R.drawable.first_book_completed,
                R.drawable.first_club_book_completed,
                R.drawable.first_reaction,
                R.drawable.first_annotation,
                R.drawable.library_books_2,
                R.drawable.library_books_5,
                R.drawable.reading_books_2,
                R.drawable.duration_under_1_day,
            ),
            badgePreviewAssetResourceIDs,
        )
    }
}
