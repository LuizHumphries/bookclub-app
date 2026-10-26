package com.bookclub.app.app

import com.bookclub.app.feature.userbook.models.APIUserBook
import com.bookclub.app.core.product.changelog.*
import com.bookclub.app.core.product.clubs.*
import com.bookclub.app.core.product.library.*
import com.bookclub.app.core.product.reactions.*
import com.bookclub.app.core.product.safety.*
import com.bookclub.app.core.product.userbook.*
import com.bookclub.app.feature.library.models.LibraryBook

internal interface ProductSyncHost {
    fun isMissingClubSnapshot(error: Throwable): Boolean
    fun loadBadges(force: Boolean = false): Unit
    fun loadPastReadReviews(clubId: String, force: Boolean = false): Unit
    fun joinLibrary(userBooks: List<APIUserBook>, records: List<ReadingRecord>): List<LibraryBook>
    fun pendingCompletionCorrectionBookIds(): Set<String>
    fun preserveHydratedNotes(fresh: List<LibraryBook>, previous: List<LibraryBook>): List<LibraryBook>
    val clubRemovalGenerations: MutableMap<String, Long>
    fun hydrateUserBook(userBookId: String, allowWhenNotVisible: Boolean = false)
    fun loadStreak(month: java.time.LocalDate? = null)
    fun refreshReadingGoal()
    fun refreshEntitlementsAfterAcceptedMutation()
    fun markAbsentCorrectionDeletions()
    fun removeClubLocally(clubId: String)
    val streakMonthCache: StreakMonthCache
}
