package com.bookclub.app.ui

import com.bookclub.app.app.MutationIntentStore
import com.bookclub.app.app.affectsStreak
import com.bookclub.app.app.readingProgressIntent
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.network.ApiCallException
import com.bookclub.app.core.network.ApiClient
import com.bookclub.app.core.network.ApiFailure
import com.bookclub.app.core.product.streak.ActivityDayReason
import com.bookclub.app.core.product.PartialDate
import com.bookclub.app.core.product.ProductRepository
import com.bookclub.app.core.security.InMemoryCredentialStore
import com.bookclub.app.feature.streak.StreakDayKind
import com.bookclub.app.feature.streak.StreakDayLogMode
import com.bookclub.app.feature.streak.StreakDayLogValidation
import com.bookclub.app.feature.streak.streakDayReadAt
import com.bookclub.app.feature.streak.streakDayResultText
import com.bookclub.app.feature.streak.streakTodayAtSubmit
import java.io.IOException
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class StreakDayLogTest {
    private val today = LocalDate.of(2026, 10, 8)

    @Test
    fun dayKindFollowsTheSevenDayWindow() {
        fun kind(day: LocalDate) = StreakDayKind.classify(day, today)
        assertEquals(StreakDayKind.Future, kind(today.plusDays(1)))
        assertEquals(StreakDayKind.Today, kind(today))
        assertEquals(StreakDayKind.CatchUp, kind(today.minusDays(1)))
        assertEquals(StreakDayKind.CatchUp, kind(today.minusDays(7)))
        assertEquals(StreakDayKind.TooOld, kind(today.minusDays(8)))
        assertFalse(StreakDayKind.Future.isLoggable)
        assertTrue(StreakDayKind.TooOld.isLoggable)
    }

    @Test
    fun windowCrossesMonthAndYearBoundaries() {
        val newYear = LocalDate.of(2027, 1, 3)
        assertEquals(StreakDayKind.CatchUp, StreakDayKind.classify(LocalDate.of(2026, 12, 27), newYear))
        assertEquals(StreakDayKind.TooOld, StreakDayKind.classify(LocalDate.of(2026, 12, 26), newYear))
    }

    @Test
    fun validationRequiresAPageAboveTheCurrentOneAndWithinTheTotal() {
        fun check(input: String, mode: StreakDayLogMode = StreakDayLogMode.NewPage, current: Int = 100, total: Int = 300) =
            StreakDayLogValidation.validate(input, mode, current, total)
        assertEquals(StreakDayLogValidation.Empty, check(""))
        assertEquals(StreakDayLogValidation.Empty, check("  "))
        assertEquals(StreakDayLogValidation.Invalid, check("abc"))
        assertEquals(StreakDayLogValidation.Invalid, check("-4"))
        assertEquals(StreakDayLogValidation.Invalid, check("0"))
        assertEquals(StreakDayLogValidation.NotHigher(100), check("100"))
        assertEquals(StreakDayLogValidation.NotHigher(100), check("50"))
        assertEquals(StreakDayLogValidation.Valid(101), check("101"))
        assertEquals(StreakDayLogValidation.Valid(300), check("300"))
        assertEquals(StreakDayLogValidation.TooHigh(300), check("301"))
        assertEquals(StreakDayLogValidation.Valid(301), check("301", total = 0))
    }

    @Test
    fun sheetOpenedBeforeProfileMidnightSendsTheSelectedDayAfterIt() {
        // Profile UTC+14; the device zone is irrelevant.
        val zone = ZoneId.of("Pacific/Kiritimati")
        val day = LocalDate.of(2026, 10, 7)
        val opened = Instant.parse("2026-10-07T09:59:00Z") // 23:59 profile time
        val later = Instant.parse("2026-10-07T10:01:00Z") // 00:01 Oct 8 profile time
        assertNull(streakDayReadAt(day, streakTodayAtSubmit(day, zone, opened)))
        assertEquals(PartialDate.of(2026, 10, 7), streakDayReadAt(day, streakTodayAtSubmit(day, zone, later)))
    }

    @Test
    fun transportPageCapRejectsValuesPastTheContractMaximum() {
        fun check(input: String, mode: StreakDayLogMode = StreakDayLogMode.NewPage, current: Int = 100) =
            StreakDayLogValidation.validate(input, mode, current, 0)
        assertEquals(StreakDayLogValidation.Invalid, check("9007199254740992"))
        assertEquals(StreakDayLogValidation.Invalid, check("9007199254740991", StreakDayLogMode.PagesRead))
        assertEquals(StreakDayLogValidation.Valid(Int.MAX_VALUE), check(Int.MAX_VALUE.toString()))
        assertEquals(StreakDayLogValidation.Invalid, check("1", StreakDayLogMode.PagesRead, Int.MAX_VALUE))
    }

    @Test
    fun nonDigitInputIsRejectedNotRewritten() {
        fun check(input: String) = StreakDayLogValidation.validate(input, StreakDayLogMode.NewPage, 10, 0)
        assertEquals(StreakDayLogValidation.Invalid, check("-4"))
        assertEquals(StreakDayLogValidation.Invalid, check("+4"))
        assertEquals(StreakDayLogValidation.Invalid, check("12a3"))
        assertEquals(StreakDayLogValidation.Invalid, check("1 2"))
        assertEquals(StreakDayLogValidation.Valid(123), check(" 123 "))
    }

    @Test
    fun hugePagesReadValuesDoNotOverflow() {
        val max = Int.MAX_VALUE.toString()
        assertEquals(StreakDayLogValidation.TooHigh(120),
            StreakDayLogValidation.validate(max, StreakDayLogMode.PagesRead, 100, 120))
        assertEquals(StreakDayLogValidation.Invalid,
            StreakDayLogValidation.validate(max, StreakDayLogMode.PagesRead, 100, 0))
        assertEquals(StreakDayLogValidation.Invalid,
            StreakDayLogValidation.validate("99999999999999999999", StreakDayLogMode.PagesRead, 100, 0))
    }

    @Test
    fun pagesReadModeAddsToTheCurrentPage() {
        fun check(input: String) = StreakDayLogValidation.validate(input, StreakDayLogMode.PagesRead, 100, 120)
        assertEquals(StreakDayLogValidation.Valid(120), check("20"))
        assertEquals(StreakDayLogValidation.TooHigh(120), check("21"))
        assertEquals(StreakDayLogValidation.Valid(105), check("5"))
        assertEquals(StreakDayLogValidation.Invalid, check("0"))
    }

    @Test
    fun readAtIsOmittedForTodayAndDayPrecisionForThePast() {
        assertNull(streakDayReadAt(today, today))
        val past = requireNotNull(streakDayReadAt(today.minusDays(2), today))
        assertEquals("2026-10-06", past.wireValue)
        assertEquals("day", past.precision.wireValue)
    }

    @Test
    fun reasonsDecodeAndUnknownValuesDegrade() {
        ActivityDayReason.entries.forEach { assertEquals(it, ActivityDayReason.fromWire(it.wire)) }
        assertEquals(ActivityDayReason.Unknown, ActivityDayReason.fromWire("brand_new"))
        assertEquals(ActivityDayReason.Unknown, ActivityDayReason.fromWire(null))
    }

    @Test
    fun everyReasonMapsToItsOwnResultCopy() {
        val copy = ProductCopy.forTesting(
            (1..6).associate { "streakDayLogResult.$it" to ("en$it" to "pt$it") },
        )
        val english = ActivityDayReason.entries.map { streakDayResultText(it, copy, ProductLanguage.EnglishUS) }
        assertEquals(ActivityDayReason.entries.size, english.toSet().size)
        assertEquals("en1", streakDayResultText(ActivityDayReason.Counted, copy, ProductLanguage.EnglishUS))
        assertEquals("pt6", streakDayResultText(null, copy, ProductLanguage.PortugueseBR))
    }

    @Test
    fun progressIntentIsPerPageAndDayAndRetriesReuseTheMutationId() {
        var next = 0
        val store = MutationIntentStore(idProvider = { "mutation-${++next}" })
        val d6 = PartialDate.of(2026, 10, 6)
        val d5 = PartialDate.of(2026, 10, 5)
        val first = readingProgressIntent("record-1", 25, d6)
        val id = store.idFor(first)
        store.fail(first, ApiCallException(ApiFailure.Transport(IOException("response lost"))))
        // A response-less retry of the same page and day replays the same clientMutationId.
        assertEquals(id, store.idFor(readingProgressIntent("record-1", 25, d6)))
        // A different day or today's entry is a different logical attempt.
        assertNotEquals(first.key, readingProgressIntent("record-1", 25, d5).key)
        assertNotEquals(first.key, readingProgressIntent("record-1", 25, null).key)
    }

    @Test
    fun progressRequestRefreshesStreakThroughTheSharedMutationPath() {
        // The day drawer relies on this single refresh; it must not call loadStreak() itself.
        assertTrue(com.bookclub.app.core.network.OperationId.RECORD_READING_PROGRESS.affectsStreak)
    }
}

class StreakDayLogRequestTest {
    private lateinit var server: MockWebServer
    private lateinit var repository: ProductRepository

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        repository = ProductRepository(ApiClient(server.url("/"), OkHttpClient(), InMemoryCredentialStore()))
    }

    @After
    fun tearDown() = server.close()

    private fun recordJson(reason: String) =
        """{"id":"record-1","userBookId":"user-book-1","status":"reading","currentPage":25,"totalPagesSnapshot":300,"confirmationPending":false,"book":{"id":"book-1","source":"google_books","title":"A book"},"activityDayCounted":false,"activityDayReason":"$reason"}"""

    @Test
    fun pastDayProgressCarriesReadAtPrecisionAndMutationIdAndDecodesTheVerdict() = runBlocking {
        server.enqueue(MockResponse.Builder().code(200).body(recordJson("not_adjacent")).build())
        server.enqueue(MockResponse.Builder().code(200).body(recordJson("future_value")).build())

        val past = repository.recordProgress("record-1", 25, "mutation-1", PartialDate.of(2026, 10, 6))
        val today = repository.recordProgress("record-1", 25, "mutation-2")

        val pastRequest = server.takeRequest()
        assertEquals("/v1/reading-records/record-1/progress", pastRequest.url.encodedPath)
        val pastBody = Json.parseToJsonElement(requireNotNull(pastRequest.body).utf8()).jsonObject
        assertEquals(25, pastBody["page"]?.jsonPrimitive?.content?.toInt())
        assertEquals("2026-10-06", pastBody["readAt"]?.jsonPrimitive?.content)
        assertEquals("day", pastBody["readAtPrecision"]?.jsonPrimitive?.content)
        assertEquals("mutation-1", pastBody["clientMutationId"]?.jsonPrimitive?.content)
        assertEquals(ActivityDayReason.NotAdjacent, past.activityDayVerdict)
        assertEquals(false, past.activityDayCounted)

        val todayBody = Json.parseToJsonElement(requireNotNull(server.takeRequest().body).utf8()).jsonObject
        assertEquals(setOf("page", "clientMutationId"), todayBody.keys)
        assertEquals(ActivityDayReason.Unknown, today.activityDayVerdict)
    }

    @Test
    fun profileLocalDayAheadOfTheDeviceIsNotRejectedByTheDeviceToday() = runBlocking {
        server.enqueue(MockResponse.Builder().code(200).body(recordJson("counted")).build())
        val deviceTomorrow = LocalDate.now().plusDays(1)
        val readAt = PartialDate.of(deviceTomorrow.year, deviceTomorrow.monthValue, deviceTomorrow.dayOfMonth)!!
        // Profile zone is a day ahead of the device: its today is the device's tomorrow.
        repository.recordProgress("record-1", 25, "mutation-3", readAt, today = deviceTomorrow.plusDays(1))
        val body = Json.parseToJsonElement(requireNotNull(server.takeRequest().body).utf8()).jsonObject
        assertEquals(deviceTomorrow.toString(), body["readAt"]?.jsonPrimitive?.content)
    }
}
