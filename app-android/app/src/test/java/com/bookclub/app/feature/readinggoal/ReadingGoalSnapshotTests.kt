package com.bookclub.app.feature.readinggoal

import com.bookclub.app.feature.readinggoal.models.PutReadingGoalRequest
import com.bookclub.app.feature.readinggoal.models.ReadingGoalPace
import com.bookclub.app.feature.readinggoal.models.ReadingGoalSnapshot
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReadingGoalSnapshotTests {
    @Test
    fun decodesGoalWithPaceAndReachedState() {
        val snapshot = Json.decodeFromString<ReadingGoalSnapshot>(
            """{"year":2026,"targetBooks":12,"finishedCount":12,"pace":{"expectedBooks":9.4,"actualBooks":12,"asOf":"2026-10-25"},"reachedAt":"2026-10-20T12:00:00Z","plannedAndFinished":2,"finishedBooks":{"items":[{"readingRecordId":"r1","userBookId":"u1","bookId":"b1","title":"T","coverImageUrl":null}],"page":1,"limit":20,"hasNextPage":true},"plannedBooks":{"items":[],"page":1,"limit":20,"hasNextPage":false}}""",
        )

        assertTrue(snapshot.hasGoal)
        assertTrue(snapshot.isReached)
        assertEquals(2, snapshot.pace?.difference)
        assertEquals("r1", snapshot.finishedBooks.items.first().id)
        assertTrue(snapshot.finishedBooks.hasNextPage)
    }

    @Test
    fun addingAnUnfinishedBookMakesACompletedGoalInProgress() {
        val snapshot = Json.decodeFromString<ReadingGoalSnapshot>(
            """{"year":2026,"targetBooks":2,"finishedCount":1,"reachedAt":"2026-01-01T12:00:00Z","goalBooks":[{"userBookId":"u1","bookId":"b1","title":"Read","finishedInGoalYear":true},{"userBookId":"u2","bookId":"b2","title":"To read","finishedInGoalYear":false}],"finishedBooks":{"items":[],"hasNextPage":true}}""",
        )
        assertFalse(snapshot.isReached)
        assertEquals(listOf("Read"), snapshot.goalBooks.orEmpty().filter { it.finishedInGoalYear }.map { it.title })
        assertEquals(listOf("To read"), snapshot.goalBooks.orEmpty().filterNot { it.finishedInGoalYear }.map { it.title })
    }

    @Test
    fun noGoalHasNoTargetOrPace() {
        val snapshot = Json.decodeFromString<ReadingGoalSnapshot>(
            """{"year":2027,"targetBooks":null,"finishedCount":0,"pace":null,"reachedAt":null,"plannedAndFinished":0,"finishedBooks":{"items":[],"page":1,"limit":20,"hasNextPage":false},"plannedBooks":{"items":[],"page":1,"limit":20,"hasNextPage":false}}""",
        )
        assertFalse(snapshot.hasGoal)
        assertFalse(snapshot.isReached)
        assertEquals(null, snapshot.pace)
    }

    @Test
    fun paceDifferenceRoundsDownAndCanBeNegative() {
        assertEquals(2, ReadingGoalPace(expectedBooks = 9.9, actualBooks = 12, asOf = "").difference)
        assertEquals(0, ReadingGoalPace(expectedBooks = 10.0, actualBooks = 10, asOf = "").difference)
        assertEquals(-1, ReadingGoalPace(expectedBooks = 10.5, actualBooks = 10, asOf = "").difference)
    }

    @Test
    fun putRequestEncodesOnlyTheTarget() {
        val json = Json.encodeToString(PutReadingGoalRequest(targetBooks = 0))
        assertEquals("""{"targetBooks":0}""", json)
    }
}
