package com.bookclub.app.feature.library

import com.bookclub.app.feature.library.models.*
import com.bookclub.app.core.product.ProductRepositoryTestBase
import com.bookclub.app.feature.library.models.LibraryDateFilter
import com.bookclub.app.feature.library.models.LibraryGenreFilter
import com.bookclub.app.feature.library.models.LibraryPlannedYearFilter
import com.bookclub.app.feature.library.models.LibraryQuery
import com.bookclub.app.feature.library.models.LibrarySortOption
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import mockwebserver3.MockResponse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LibraryPlannedYearTests : ProductRepositoryTestBase() {
    @Test
    fun filterMatchesAnyNoneAndSelectedYear() {
        assertTrue(LibraryPlannedYearFilter.Any.matches(null))
        assertTrue(LibraryPlannedYearFilter.Any.matches(2027))
        assertTrue(LibraryPlannedYearFilter.None.matches(null))
        assertFalse(LibraryPlannedYearFilter.None.matches(2027))
        assertTrue(LibraryPlannedYearFilter.Year(2027).matches(2027))
        assertFalse(LibraryPlannedYearFilter.Year(2027).matches(2028))
        assertFalse(LibraryPlannedYearFilter.Year(2027).matches(null))
    }

    @Test
    fun plannedYearCountsAsAContentFilterAndClearPreservesOtherChoices() {
        val query = LibraryQuery(
            sort = LibrarySortOption.TitleZa,
            genre = LibraryGenreFilter.Unknown,
            date = LibraryDateFilter.Year(2024),
            plannedYear = LibraryPlannedYearFilter.Year(2027),
        )

        assertTrue(query.hasContentFilters)
        val cleared = query.withoutContentFilters
        assertEquals(LibrarySortOption.TitleZa, cleared.sort)
        assertFalse(cleared.hasContentFilters)
        assertEquals(LibraryPlannedYearFilter.Any, cleared.plannedYear)
        assertEquals(LibraryGenreFilter.All, cleared.genre)
        assertEquals(LibraryDateFilter.All, cleared.date)
    }

    @Test
    fun plannedYearMutationSendsValueAndExplicitNullWhenCleared() = runBlocking {
        server.enqueue(MockResponse.Builder().code(200).body(
            """{"id":"user-book-1","plannedYear":2027,"book":{"id":"book-1","title":"A book"}}""",
        ).build())
        server.enqueue(MockResponse.Builder().code(200).body(
            """{"id":"user-book-1","plannedYear":null,"book":{"id":"book-1","title":"A book"}}""",
        ).build())

        assertEquals(2027, repository.updateUserBook(
            id = "user-book-1",
            plannedYear = 2027,
            includePlannedYear = true,
            mutationId = "planned-2027",
        ).plannedYear)
        assertNull(repository.updateUserBook(
            id = "user-book-1",
            plannedYear = null,
            includePlannedYear = true,
            mutationId = "planned-clear",
        ).plannedYear)

        val setRequest = server.takeRequest()
        assertEquals("PATCH", setRequest.method)
        assertEquals("/v1/user-books/user-book-1", setRequest.url.encodedPath)
        val setBody = Json.parseToJsonElement(requireNotNull(setRequest.body).utf8()).jsonObject
        assertEquals(2027, setBody.getValue("plannedYear").jsonPrimitive.content.toInt())
        assertEquals("planned-2027", setBody.getValue("clientMutationId").jsonPrimitive.content)

        val clearRequest = server.takeRequest()
        val clearBody = Json.parseToJsonElement(requireNotNull(clearRequest.body).utf8()).jsonObject
        assertTrue("plannedYear" in clearBody)
        assertEquals(JsonNull, clearBody["plannedYear"])
        assertEquals("planned-clear", clearBody.getValue("clientMutationId").jsonPrimitive.content)
    }
}
