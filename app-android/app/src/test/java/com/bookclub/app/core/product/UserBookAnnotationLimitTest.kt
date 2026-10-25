package com.bookclub.app.core.product

import com.bookclub.app.core.product.userbook.AnnotationKind
import com.bookclub.app.core.product.userbook.UserBookAnnotation
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test

class UserBookAnnotationLimitTest {
    private val json = Json { ignoreUnknownKeys = true }

    private fun annotation(extra: String) = json.decodeFromString<UserBookAnnotation>(
        """{"annotationId":"a","ownerUserBookId":"u","kind":"review","text":"t"$extra}""",
    )

    @Test
    fun reviewKeepsTheServerSuppliedMigratedLength() {
        assertEquals(2_500, annotation(""","migratedTextLength":2500""").editorMaxCodePoints)
    }

    @Test
    fun reviewWithoutMigrationUsesTheStandardLimit() {
        assertEquals(AnnotationKind.REVIEW_MAX_CODE_POINTS, annotation("").editorMaxCodePoints)
        assertEquals(AnnotationKind.REVIEW_MAX_CODE_POINTS, annotation(""","migratedTextLength":100""").editorMaxCodePoints)
    }
}
