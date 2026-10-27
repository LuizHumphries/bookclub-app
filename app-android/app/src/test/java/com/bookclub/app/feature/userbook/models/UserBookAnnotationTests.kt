package com.bookclub.app.feature.userbook.models
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test

class UserBookAnnotationTests {
    private val json = Json { ignoreUnknownKeys = true }

    private fun annotation(extra: String) = json.decodeFromString<APIUserBookAnnotation>(
        """{"annotationId":"a","ownerUserBookId":"u","kind":"review","text":"t"$extra}""",
    )

    @Test
    fun reviewKeepsTheServerSuppliedMigratedLength() {
        assertEquals(2_500, annotation(""","migratedTextLength":2500""").characterLimit)
    }

    @Test
    fun reviewWithoutMigrationUsesTheStandardLimit() {
        assertEquals(UserBookAnnotationKind.reviewLimit, annotation("").characterLimit)
        assertEquals(UserBookAnnotationKind.reviewLimit, annotation(""","migratedTextLength":100""").characterLimit)
    }

    @Test
    fun pageSnapshotsPreserveValuesBeyondInt32() {
        val decoded = json.decodeFromString<APIUserBookAnnotation>(
            """{"annotationId":"a","ownerUserBookId":"u","page":3000000000,"totalPagesSnapshot":5000000000}""",
        )

        assertEquals(3_000_000_000L, decoded.page)
        assertEquals(5_000_000_000L, decoded.totalPagesSnapshot)
    }
}
