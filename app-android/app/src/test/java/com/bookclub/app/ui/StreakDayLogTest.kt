package com.bookclub.app.ui

import com.bookclub.app.feature.userbook.services.setPage
import com.bookclub.app.core.network.ApiClient
import com.bookclub.app.core.product.PartialDate
import com.bookclub.app.core.security.InMemoryCredentialStore
import com.bookclub.app.feature.streak.daylog.*
import com.bookclub.app.feature.streak.models.CalendarDay
import com.bookclub.app.feature.userbook.services.UserBookService
import java.time.Instant
import java.time.LocalDate
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

class StreakDayLogTest {
    private val today = CalendarDay(2026, 10, 8)
    @Test fun dayKindFollowsTheSevenDayWindowAndCrossesYearBoundaries() {
        assertEquals(StreakDayKind.Future, StreakDayKind.classify(CalendarDay(2026, 10, 9), today))
        assertEquals(StreakDayKind.Today, StreakDayKind.classify(today, today))
        assertEquals(StreakDayKind.CatchUp, StreakDayKind.classify(CalendarDay(2026, 10, 1), today))
        assertEquals(StreakDayKind.TooOld, StreakDayKind.classify(CalendarDay(2026, 9, 30), today))
        assertFalse(StreakDayKind.Future.isLoggable); assertTrue(StreakDayKind.TooOld.isLoggable)
        assertEquals(StreakDayKind.CatchUp, StreakDayKind.classify(CalendarDay(2026, 12, 27), CalendarDay(2027, 1, 3)))
        assertEquals(StreakDayKind.TooOld, StreakDayKind.classify(CalendarDay(2026, 12, 26), CalendarDay(2027, 1, 3)))
    }
    @Test fun validationRequiresAdvancementAndRespectsKnownTotals() {
        fun check(input: String, mode: StreakDayLogMode = StreakDayLogMode.NewPage, total: Long = 300) =
            StreakDayLogValidation.validate(input, mode, 100, total)
        assertEquals(StreakDayLogValidation.Empty, check("  "))
        for (invalid in listOf("abc", "-4", "0", "12a3", "1 2")) assertEquals(StreakDayLogValidation.Invalid, check(invalid))
        assertEquals(StreakDayLogValidation.NotHigher(100), check("100"))
        assertEquals(StreakDayLogValidation.NotHigher(100), check("+4"))
        assertEquals(StreakDayLogValidation.Valid(101), check("101"))
        assertEquals(StreakDayLogValidation.Valid(123), check(" 123 "))
        assertEquals(StreakDayLogValidation.TooHigh(300), check("301"))
        assertEquals(StreakDayLogValidation.Valid(301), check("301", total = 0))
        assertEquals(StreakDayLogValidation.Valid(120), check("20", StreakDayLogMode.PagesRead))
        assertEquals(StreakDayLogValidation.TooHigh(300), check("201", StreakDayLogMode.PagesRead))
    }
    @Test fun fullTransportRangeAndOverflowAreValidatedWithLongSemantics() {
        val maximum = StreakDayLogValidation.maxTransportPage
        assertEquals(StreakDayLogValidation.Valid(maximum), StreakDayLogValidation.validate(maximum.toString(), StreakDayLogMode.NewPage, 10, 0))
        assertEquals(StreakDayLogValidation.Valid(Int.MAX_VALUE.toLong() + 1), StreakDayLogValidation.validate("2147483648", StreakDayLogMode.NewPage, 10, 0))
        assertEquals(StreakDayLogValidation.Invalid, StreakDayLogValidation.validate("9007199254740992", StreakDayLogMode.NewPage, 10, 0))
        assertEquals(StreakDayLogValidation.Invalid, StreakDayLogValidation.validate("1", StreakDayLogMode.PagesRead, maximum, 0))
        assertEquals(StreakDayLogValidation.TooHigh(120), StreakDayLogValidation.validate(maximum.toString(), StreakDayLogMode.PagesRead, 100, 120))
        for (huge in listOf(Long.MAX_VALUE.toString(), "99999999999999999999"))
            assertEquals(StreakDayLogValidation.Invalid, StreakDayLogValidation.validate(huge, StreakDayLogMode.PagesRead, 100, 0))
    }
    @Test fun activityReasonsDecodeAllWireValuesAndDegradeUnknownOrMalformedValues() {
        for (reason in ActivityDayReason.entries) assertEquals(reason, Json.decodeFromString<ActivityDayReason>("\"${reason.rawValue}\""))
        for (wire in listOf("\"brand_new\"", "null", "12", "{}", "[]")) assertEquals(ActivityDayReason.Unknown, Json.decodeFromString<ActivityDayReason>(wire))
        assertEquals(ActivityDayReason.Unknown, ActivityDayReason.fromWire(null))
    }
}

class StreakDayLogRequestTest {
    private lateinit var server: MockWebServer
    private lateinit var service: UserBookService
    @Before fun setup() {
        server = MockWebServer(); server.start()
        service = UserBookService(ApiClient(server.url("/"), OkHttpClient(), InMemoryCredentialStore()))
    }
    @After fun teardown() { server.close() }
    private fun record(reason: String) = """{"id":"record-1","userBookId":"user-book-1","status":"reading","currentPage":25,"totalPagesSnapshot":300,"confirmationPending":false,"book":{"id":"book-1","source":"google_books","title":"A book"},"activityDayCounted":false,"activityDayReason":"$reason"}"""
    @Test fun progressCarriesPastDatePrecisionAndMutationIDWhileTodayOmitsDate() = runBlocking {
        server.enqueue(MockResponse.Builder().code(200).body(record("not_adjacent")).build())
        server.enqueue(MockResponse.Builder().code(200).body(record("future_value")).build())
        val past = service.setPage("record-1", 25, PartialDate.of(2026, 10, 6), "mutation-1")
        val current = service.setPage("record-1", 25, null, "mutation-2")
        val request = server.takeRequest()
        assertEquals("/v1/reading-records/record-1/progress", request.url.encodedPath)
        val body = Json.parseToJsonElement(requireNotNull(request.body).utf8()).jsonObject
        assertEquals("25", body["page"]?.jsonPrimitive?.content)
        assertEquals("2026-10-06", body["readAt"]?.jsonPrimitive?.content)
        assertEquals("day", body["readAtPrecision"]?.jsonPrimitive?.content)
        assertEquals("mutation-1", body["clientMutationId"]?.jsonPrimitive?.content)
        assertEquals(ActivityDayReason.NotAdjacent, past.activityDayReason)
        assertEquals(false, past.activityDayCounted)
        val today = Json.parseToJsonElement(requireNotNull(server.takeRequest().body).utf8()).jsonObject
        assertEquals(setOf("page", "clientMutationId"), today.keys)
        assertEquals(ActivityDayReason.Unknown, current.activityDayReason)
    }
    @Test fun profileLocalDayAheadOfDeviceIsKeptInTheTypedRequest() = runBlocking {
        server.enqueue(MockResponse.Builder().code(200).body(record("counted")).build())
        val deviceTomorrow = LocalDate.now().plusDays(1)
        val readAt = requireNotNull(PartialDate.of(deviceTomorrow.year, deviceTomorrow.monthValue, deviceTomorrow.dayOfMonth))
        service.setPage("record-1", 25, readAt, "mutation-3")
        val body = Json.parseToJsonElement(requireNotNull(server.takeRequest().body).utf8()).jsonObject
        assertEquals(deviceTomorrow.toString(), body["readAt"]?.jsonPrimitive?.content)
    }
}
