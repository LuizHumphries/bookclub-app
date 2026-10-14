package com.bookclub.app.core.product
import com.bookclub.app.core.network.ApiCallException
import com.bookclub.app.core.network.ApiClient
import com.bookclub.app.core.network.ApiFailure
import com.bookclub.app.core.product.catalog.CatalogBook
import com.bookclub.app.core.product.clubs.*
import com.bookclub.app.core.product.library.*
import com.bookclub.app.core.product.safety.*
import com.bookclub.app.core.product.sharedreading.*
import com.bookclub.app.core.product.userbook.*
import com.bookclub.app.core.security.CredentialKey
import com.bookclub.app.core.security.InMemoryCredentialStore
import com.bookclub.app.core.settings.ProgressHistorySort
import com.bookclub.app.feature.clubs.displayName
import com.bookclub.app.feature.clubs.invitations.memberCount
import java.time.*
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.*
import mockwebserver3.*
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

class ProductRepositoryTest {
    private lateinit var server: MockWebServer
    private lateinit var credentials: InMemoryCredentialStore
    private lateinit var repository: ProductRepository

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        credentials = InMemoryCredentialStore()
        repository = ProductRepository(
            ApiClient(server.url("/"), OkHttpClient(), credentials),
        )
    }

    @Test
    fun userBookAnnotationsFollowEveryPageAndAcceptAnEmptyPage() = runBlocking {
        server.enqueue(MockResponse.Builder().code(200).body(
            """{"items":[{"annotationId":"annotation-1","ownerUserBookId":"book-1","readingRecordId":null,"text":"First","reaction":null,"visibility":"private","clubBookIds":[],"page":null,"totalPagesSnapshot":null,"createdAt":"2026-09-01T00:00:00Z","updatedAt":"2026-09-01T00:00:00Z"}],"page":1,"limit":100,"hasNextPage":true}"""
        ).build())
        server.enqueue(MockResponse.Builder().code(200).body(
            """{"items":[{"annotationId":"annotation-2","ownerUserBookId":"book-1","readingRecordId":null,"text":"Second","reaction":null,"visibility":"private","clubBookIds":[],"page":null,"totalPagesSnapshot":null,"createdAt":"2026-09-02T00:00:00Z","updatedAt":"2026-09-02T00:00:00Z"}],"page":2,"limit":100,"hasNextPage":false}"""
        ).build())

        val annotations = repository.listUserBookAnnotations("book-1")

        assertEquals(listOf("annotation-1", "annotation-2"), annotations.map { it.annotationId })
        val firstPage = server.takeRequest().url
        assertEquals("/v1/user-books/book-1/annotations", firstPage.encodedPath)
        assertEquals("page=1&limit=100", firstPage.query)
        val secondPage = server.takeRequest().url
        assertEquals("/v1/user-books/book-1/annotations", secondPage.encodedPath)
        assertEquals("page=2&limit=100", secondPage.query)
    }

    @Test
    fun userBookAnnotationCreateIsPrivateAndDeleteUsesTheExactId() = runBlocking {
        server.enqueue(MockResponse.Builder().code(201).body(
            """{"annotationId":"annotation-1","ownerUserBookId":"book-1","readingRecordId":null,"text":"A note","reaction":null,"visibility":"private","clubBookIds":[],"page":null,"totalPagesSnapshot":null,"createdAt":"2026-09-01T00:00:00Z","updatedAt":"2026-09-01T00:00:00Z"}"""
        ).build())
        server.enqueue(MockResponse.Builder().code(204).build())

        val created = repository.createPrivateUserBookAnnotation("book-1", "A note", "mutation-create")
        repository.deleteUserBookAnnotation("book-1", created.annotationId, "mutation-delete")

        val create = server.takeRequest()
        val createBody = Json.parseToJsonElement(create.body!!.utf8()).jsonObject
        assertEquals("POST", create.method)
        assertEquals("/v1/user-books/book-1/annotations", create.url.encodedPath)
        assertEquals("A note", createBody["text"]?.toString()?.trim('"'))
        assertEquals("private", createBody["visibility"]?.toString()?.trim('"'))
        val delete = server.takeRequest()
        assertEquals("DELETE", delete.method)
        assertEquals("/v1/user-books/book-1/annotations/annotation-1", delete.url.encodedPath)
        val deleteBody = Json.parseToJsonElement(delete.body!!.utf8()).jsonObject
        assertEquals("mutation-delete", deleteBody["clientMutationId"]?.toString()?.trim('"'))
    }

    @Test
    fun clubAnnotationsFollowEveryPage() = runBlocking {
        server.enqueue(MockResponse.Builder().code(200).body(
            """{"items":[{"annotationId":"annotation-1","author":{"membershipId":"membership-1","profile":{"userId":"user-1","displayName":"Reader","image":null}},"text":"First","reaction":null,"page":1,"totalPagesSnapshot":100,"createdAt":"2026-09-01T00:00:00Z","updatedAt":"2026-09-01T00:00:00Z","visibility":"club","notesRestricted":false,"profileRestricted":false}],"page":1,"limit":100,"hasNextPage":true}"""
        ).build())
        server.enqueue(MockResponse.Builder().code(200).body(
            """{"items":[{"annotationId":"annotation-2","author":{"membershipId":"membership-1","profile":{"userId":"user-1","displayName":"Reader","image":null}},"text":"Second","reaction":null,"page":2,"totalPagesSnapshot":100,"createdAt":"2026-09-02T00:00:00Z","updatedAt":"2026-09-02T00:00:00Z","visibility":"club","notesRestricted":false,"profileRestricted":false}],"page":2,"limit":100,"hasNextPage":false}"""
        ).build())

        val annotations = repository.listClubBookAnnotations("club-1", "book-1")

        assertEquals(listOf("annotation-1", "annotation-2"), annotations.map { it.annotationId })
        assertEquals("page=1&limit=100", server.takeRequest().url.query)
        assertEquals("page=2&limit=100", server.takeRequest().url.query)
    }

    @Test
    fun sharedClubBookMergesAnnotationOrderRestrictionsAndMetadataOnlyAuthors() = runBlocking {
        server.enqueue(MockResponse.Builder().code(200).body(
            """[{"membershipId":"membership-1","user":{"id":"user-1","name":"Reader","image":null},"rating":4.0,"trackedPages":12},{"membershipId":"membership-metadata","user":{"id":"user-metadata","name":"Metadata only","image":null},"rating":null,"trackedPages":0}]"""
        ).build())
        server.enqueue(MockResponse.Builder().code(200).body(
            """{"items":[{"annotationId":"annotation-visible","author":{"membershipId":"membership-1","profile":{"userId":"user-1","displayName":"Reader","image":null}},"text":"Visible","reaction":null,"page":1,"totalPagesSnapshot":100,"createdAt":"2026-09-01T00:00:00Z","updatedAt":"2026-09-01T00:00:00Z","visibility":"club","notesRestricted":false,"profileRestricted":false},{"annotationId":"annotation-hidden","author":{"membershipId":"membership-1","profile":{"userId":"user-1","displayName":"Reader","image":null}},"text":null,"reaction":null,"page":2,"totalPagesSnapshot":100,"createdAt":"2026-09-02T00:00:00Z","updatedAt":"2026-09-02T00:00:00Z","visibility":"club","notesRestricted":true,"profileRestricted":false},{"annotationId":"annotation-extra","author":{"membershipId":"membership-extra","profile":{"userId":"user-extra","displayName":"Extra reader","image":null}},"text":"Extra note","reaction":null,"page":3,"totalPagesSnapshot":100,"createdAt":"2026-09-03T00:00:00Z","updatedAt":"2026-09-03T00:00:00Z","visibility":"club","notesRestricted":false,"profileRestricted":false},{"annotationId":"annotation-viewer","author":{"membershipId":"membership-viewer","profile":{"userId":"user-viewer","displayName":"Viewer","image":null}},"text":"Shared by viewer","reaction":null,"page":4,"totalPagesSnapshot":100,"createdAt":"2026-09-04T00:00:00Z","updatedAt":"2026-09-04T00:00:00Z","visibility":"club","notesRestricted":false,"profileRestricted":false}],"page":1,"limit":100,"hasNextPage":false}"""
        ).build())

        val entries = repository.sharedClubBook("club-1", "book-1")

        assertEquals(
            listOf("membership-1", "membership-metadata", "membership-extra", "membership-viewer"),
            entries.map { it.membershipId },
        )
        val first = entries[0]
        assertEquals(listOf("annotation-visible", "annotation-hidden"), first.annotations.map { it.annotationId })
        assertEquals(listOf("Visible"), first.visibleNotes)
        assertTrue(first.notesRestricted)
        assertEquals(12, first.trackedPages)
        val metadataOnly = entries[1]
        assertEquals(emptyList<SharedClubBookAnnotation>(), metadataOnly.annotations)
        assertNull(metadataOnly.rating)
        assertEquals(0, metadataOnly.trackedPages)
        val extra = entries[2]
        assertEquals(listOf("Extra note"), extra.visibleNotes)
        assertNull(extra.rating)
        assertNull(extra.trackedPages)
        val viewer = entries[3]
        assertEquals(listOf("Shared by viewer"), viewer.visibleNotes)
        assertEquals(listOf("annotation-viewer"), viewer.annotations.map { it.annotationId })
        assertNull(viewer.rating)
        assertNull(viewer.trackedPages)
        assertEquals("/v1/clubs/club-1/club-books/book-1/shared", server.takeRequest().url.encodedPath)
        assertEquals("/v1/clubs/club-1/club-books/book-1/annotations", server.takeRequest().url.encodedPath)
    }

    @Test
    fun libraryQuerySortsAndFiltersAgainstTheSelectedRecordAndLocalDate() {
        fun entry(
            id: String,
            title: String,
            categories: List<String>,
            createdAt: String,
            updatedAt: String,
            record: ReadingRecord?,
            history: List<ReadingRecord> = emptyList(),
        ): LibraryEntry {
            val book = record?.book ?: CatalogBook(
                id = id,
                title = title,
                pageCount = 336,
                categories = categories,
            )
            return LibraryEntry(
                userBook = UserBook(id = id, createdAt = createdAt, updatedAt = updatedAt, book = book),
                currentRecord = record,
                history = history,
            )
        }

        fun record(id: String, userBookId: String, status: String, updatedAt: String, completedAt: String?, book: CatalogBook) =
            ReadingRecord(
                id = id, userBookId = userBookId, status = status, currentPage = if (status == "completed") 336 else 12,
                totalPagesSnapshot = 336, completedAt = completedAt, updatedAt = updatedAt, book = book,
            )

        val b1Book = CatalogBook(id = "b1", title = "Élan", pageCount = 336, categories = listOf(" Fantasy ", "fantasy"))
        val b2Book = CatalogBook(id = "b2", title = "A book", pageCount = 336, categories = listOf("Fantasy"))
        val b3Book = CatalogBook(id = "b3", title = "The book", pageCount = 336)
        val b1Record = record("r1", "b1", "completed", "2026-09-03T00:00:00Z", "2024-02-29T12:00:00Z", b1Book)
        val b2Old = record("r2-old", "b2", "completed", "2026-01-01T00:00:00Z", "2020-01-01T00:00:00Z", b2Book)
        val b2Current = record("r2", "b2", "paused", "2026-09-02T00:00:00Z", null, b2Book)
        val b3Record = record("r3", "b3", "completed", "2026-09-04T00:00:00Z", null, b3Book)
        val entries = listOf(
            entry("b1", "Élan", b1Book.categories, "2026-01-01T00:00:00Z", "2026-09-01T00:00:00Z", b1Record, listOf(b1Record)),
            entry("b2", "A book", b2Book.categories, "2024-03-01T01:00:00Z", "2026-09-05T00:00:00Z", b2Current, listOf(b2Old, b2Current)),
            entry("b3", "The book", b3Book.categories, "2026-03-01T00:00:00Z", "2026-08-01T00:00:00Z", b3Record, listOf(b3Record)),
        )
        val zone = ZoneId.of("America/Sao_Paulo")

        assertEquals(listOf("b2", "b3", "b1"), LibraryQuery().applyTo(entries, LibraryFilter.All, zone).map(LibraryEntry::id))
        assertEquals(listOf("b3", "b1", "b2"), LibraryQuery(sort = LibrarySortOption.DateAdded).applyTo(entries, LibraryFilter.All, zone).map(LibraryEntry::id))
        assertEquals(listOf("b2", "b1", "b3"), LibraryQuery(sort = LibrarySortOption.TitleAz).applyTo(entries, LibraryFilter.All, zone).map(LibraryEntry::id))
        assertEquals(listOf("b3", "b1", "b2"), LibraryQuery(sort = LibrarySortOption.TitleZa).applyTo(entries, LibraryFilter.All, zone).map(LibraryEntry::id))
        assertEquals(listOf("b2", "b1"), LibraryQuery(date = LibraryDateFilter.Year(2024)).applyTo(entries, LibraryFilter.All, zone).map(LibraryEntry::id))
        assertEquals(
            listOf("b2", "b1"),
            LibraryQuery(date = LibraryDateFilter.Custom(LocalDate.of(2024, 2, 29), LocalDate.of(2024, 2, 29)))
                .applyTo(entries, LibraryFilter.All, zone).map(LibraryEntry::id),
        )
        assertEquals(listOf("b3"), LibraryQuery(genre = LibraryGenreFilter.Unknown).applyTo(entries, LibraryFilter.All, zone).map(LibraryEntry::id))
        assertEquals(
            listOf("b1"),
            LibraryQuery(genre = LibraryGenreFilter.Category("fantasy"), date = LibraryDateFilter.Year(2024))
                .applyTo(entries, LibraryFilter.Finished, zone).map(LibraryEntry::id),
        )
        val specialCaseEntry = entry(
            id = "b4",
            title = "Straße",
            categories = listOf("  FANTASY\u00A0  "),
            createdAt = "2026-01-01T00:00:00Z",
            updatedAt = "2026-01-01T00:00:00Z",
            record = null,
        )
        assertEquals(
            listOf("b4"),
            LibraryQuery(genre = LibraryGenreFilter.Category("fantasy"))
                .applyTo(listOf(specialCaseEntry), LibraryFilter.All, zone).map(LibraryEntry::id),
        )
        assertEquals("2024-03-01T01:00:00Z", entries[1].selectedLibraryDate?.toString())
        assertEquals(null, entries[2].selectedLibraryDate)
    }

    @Test
    fun libraryQueryEmptyResetClearsOnlyGenreAndDateFilters() {
        val query = LibraryQuery(
            sort = LibrarySortOption.TitleZa,
            genre = LibraryGenreFilter.Unknown,
            date = LibraryDateFilter.Year(2024),
        )

        assertTrue(query.hasContentFilters)
        val cleared = query.withoutContentFilters
        assertEquals(LibrarySortOption.TitleZa, cleared.sort)
        assertFalse(cleared.hasContentFilters)
    }

    @Test
    fun createClubOmitsAbsentOptionalIdentityFieldsAndIncludesSharedReadingRules(): Unit = runBlocking {
        server.enqueue(
            MockResponse.Builder()
                .code(201)
                .body("""{"id":"club-1","name":"Readers"}""")
                .build()
        )

        repository.createClub(
            name = "Readers",
            description = null,
            image = null,
            readingMode = "shared_reading",
            sharedReadingDurationDays = 30,
            lateJoinPolicy = "join_current",
            allowsReadingImport = true,
            mutationId = "create-shared-1",
        )

        val body = Json.parseToJsonElement(requireNotNull(server.takeRequest().body).utf8()).jsonObject
        assertEquals(
            setOf(
                "name",
                "clientMutationId",
                "readingMode",
                "sharedReadingDurationDays",
                "lateJoinPolicy",
                "allowsReadingImport",
            ),
            body.keys,
        )
        assertEquals("create-shared-1", body["clientMutationId"]?.toString()?.trim('"'))
        assertEquals("shared_reading", body["readingMode"]?.toString()?.trim('"'))
        assertEquals(30, body["sharedReadingDurationDays"]?.toString()?.toInt())
        assertEquals("join_current", body["lateJoinPolicy"]?.toString()?.trim('"'))
        assertEquals("true", body["allowsReadingImport"]?.toString())
    }

    @Test
    fun createClubPreservesIdentityFieldsAndOmitsSharedOnlyRulesForFreeChoice(): Unit = runBlocking {
        server.enqueue(
            MockResponse.Builder()
                .code(201)
                .body("""{"id":"club-1","name":"Readers","description":"Books","image":"image-ref"}""")
                .build()
        )

        repository.createClub(
            name = "Readers",
            description = "Books",
            image = "image-ref",
            readingMode = "free_choice",
            sharedReadingDurationDays = 30,
            lateJoinPolicy = "join_current",
            allowsReadingImport = true,
            mutationId = "create-free-1",
        )

        val body = Json.parseToJsonElement(requireNotNull(server.takeRequest().body).utf8()).jsonObject
        assertEquals("Books", body["description"]?.toString()?.trim('"'))
        assertEquals("image-ref", body["image"]?.toString()?.trim('"'))
        assertFalse(body.containsKey("sharedReadingDurationDays"))
        assertFalse(body.containsKey("lateJoinPolicy"))
        assertEquals("true", body["allowsReadingImport"]?.toString())
    }

    @Test
    fun getClubHydratesManagedImageWithAuthenticatedOriginalDataUrl() = runBlocking {
        credentials.write(CredentialKey.SessionToken, "club-session")
        val reference = "/v1/clubs/club-1/image?v=2026-09-09T12%3A00%3A00Z"
        val original = "data:image/png;base64,AQIDBAUG"
        server.enqueue(
            MockResponse.Builder()
                .code(200)
                .body("""{"id":"club-1","name":"Readers","image":"$reference"}""")
                .build()
        )
        server.enqueue(
            MockResponse.Builder()
                .code(200)
                .body("""{"image":"$original"}""")
                .build()
        )

        val club = repository.getClub("club-1")

        assertEquals(original, club.image)
        val detailRequest = server.takeRequest()
        val imageRequest = server.takeRequest()
        assertEquals("Bearer club-session", detailRequest.headers["Authorization"])
        assertEquals("Bearer club-session", imageRequest.headers["Authorization"])
        assertEquals("/v1/clubs/club-1", detailRequest.url.encodedPath)
        assertEquals("/v1/clubs/club-1/image", imageRequest.url.encodedPath)
    }

    @Test
    fun managedImageFailureKeepsClubMetadataAndCompactReferenceForPlaceholder() = runBlocking {
        credentials.write(CredentialKey.SessionToken, "club-session")
        val reference = "/v1/clubs/club-1/image?v=revision-1"
        server.enqueue(
            MockResponse.Builder()
                .code(200)
                .body("""{"id":"club-1","name":"Readers","image":"$reference"}""")
                .build()
        )
        server.enqueue(MockResponse.Builder().code(503).body("{}" ).build())

        val club = repository.getClub("club-1")

        assertEquals("Readers", club.name)
        assertEquals(reference, club.image)
        assertEquals("Bearer club-session", server.takeRequest().headers["Authorization"])
        assertEquals("Bearer club-session", server.takeRequest().headers["Authorization"])
    }

    @Test
    fun managedImageCanResolveToExternalReferenceAfterServerRefresh() = runBlocking {
        credentials.write(CredentialKey.SessionToken, "club-session")
        val reference = "/v1/clubs/club-1/image?v=revision-1"
        val refreshed = "https://cdn.example.test/club-1.png"
        server.enqueue(
            MockResponse.Builder()
                .code(200)
                .body("""{"id":"club-1","name":"Readers","image":"$reference"}""")
                .build()
        )
        server.enqueue(
            MockResponse.Builder()
                .code(200)
                .body("""{"image":"$refreshed"}""")
                .build()
        )

        val club = repository.getClub("club-1")

        assertEquals(refreshed, club.image)
    }

    @Test
    fun listSummaryHydratesClubImageUsedByHome() = runBlocking {
        credentials.write(CredentialKey.SessionToken, "club-session")
        val reference = "/v1/clubs/club-1/image?v=revision-1"
        val original = "data:image/webp;base64,AAECAwQ="
        server.enqueue(
            MockResponse.Builder()
                .code(200)
                .body(
                    """[{"id":"club-1","name":"Readers","image":"$reference","summary":{"memberCount":1,"bookCount":0,"bookConnections":[],"viewerReading":null}}]"""
                )
                .build()
        )
        server.enqueue(MockResponse.Builder().code(200).body("""{"image":"$original"}""").build())

        val summary = repository.listClubSummaries().single()

        assertEquals(original, summary.club.image)
        assertEquals("/v1/clubs", server.takeRequest().url.encodedPath)
        assertEquals("/v1/clubs/club-1/image", server.takeRequest().url.encodedPath)
    }

    @After
    fun tearDown() {
        server.close()
    }

    @Test
    fun aggregatesTwoPagesOfInvitations() = runBlocking {
        server.enqueue(MockResponse.Builder().code(200).body(
            """{"page":1,"limit":1,"hasNextPage":true,"invitations":[{"id":"inv-1","clubId":"club-1","createdAt":"2026-01-01T00:00:00Z","expiresAt":"2026-02-01T00:00:00Z"}]}"""
        ).build())
        server.enqueue(MockResponse.Builder().code(200).body(
            """{"page":2,"limit":1,"hasNextPage":false,"invitations":[{"id":"inv-2","clubId":"club-1","createdAt":"2026-01-02T00:00:00Z","expiresAt":"2026-02-02T00:00:00Z"}]}"""
        ).build())

        val result = repository.listInvitations("club-1")

        assertEquals(listOf("inv-1", "inv-2"), result.map(ClubInvitation::id))
        val firstRequest = server.takeRequest()
        val secondRequest = server.takeRequest()
        assertEquals("/v1/clubs/club-1/invitations", firstRequest.url.encodedPath)
        assertEquals("page=1&limit=100", firstRequest.url.query)
        assertEquals("page=2&limit=100", secondRequest.url.query)
    }

    @Test
    fun aggregatesBooksAndKeepsFinalPolicy() = runBlocking {
        val book = { id: String ->
            "{\"id\":\"$id\",\"clubId\":\"club-1\",\"state\":\"active\",\"book\":{\"id\":\"$id-book\"}}"
        }
        server.enqueue(MockResponse.Builder().code(200).body(
            """{"page":1,"limit":1,"hasNextPage":true,"clubBooks":[${book("book-1")}],"policy":{"maxAvailableClubBooks":5,"availableClubBooks":4}}"""
        ).build())
        server.enqueue(MockResponse.Builder().code(200).body(
            """{"page":2,"limit":1,"hasNextPage":false,"clubBooks":[${book("book-2")}],"policy":{"maxAvailableClubBooks":5,"availableClubBooks":3}}"""
        ).build())

        val result = repository.listClubBooks("club-1")

        assertEquals(listOf("book-1", "book-2"), result.clubBooks.map(ClubBook::id))
        assertEquals(3, result.policy?.availableClubBooks)
    }

    @Test
    fun pastReadCreateUsesItsDedicatedPathAndReusesTheMutationPayload() = runBlocking {
        val response = pastReadClubBookJson()
        server.enqueue(MockResponse.Builder().code(201).body(response).build())
        server.enqueue(MockResponse.Builder().code(200).body(response).build())

        val first = repository.createPastReadClubBook("club-1", "external-1", "past-read-1")
        val second = repository.createPastReadClubBook("club-1", "external-1", "past-read-1")

        assertEquals("past_read", first.state)
        assertEquals(first.id, second.id)
        repeat(2) {
            val request = server.takeRequest()
            assertEquals("POST", request.method)
            assertEquals("/v1/clubs/club-1/past-reads", request.url.encodedPath)
            val body = Json.parseToJsonElement(requireNotNull(request.body).utf8()).jsonObject
            assertEquals("google_books", body["source"]?.toString()?.trim('"'))
            assertEquals("external-1", body["externalId"]?.toString()?.trim('"'))
            assertEquals("past-read-1", body["clientMutationId"]?.toString()?.trim('"'))
        }
    }

    @Test
    fun pastReadCreateIncludesCompletionDateAndRereadSelections() = runBlocking {
        server.enqueue(MockResponse.Builder().code(201).body(pastReadClubBookJson()).build())

        repository.createPastReadClubBook(
            clubId = "club-1",
            externalId = "external-1",
            mutationId = "past-read-selection",
            memberCompletionSelection = "some_not_read",
            notReadMembershipIds = listOf("member-2"),
            readOn = PartialDate.of(2026, 8, 1, precision = DatePrecision.Month),
            rereadMembershipIds = listOf("member-1"),
        )

        val body = Json.parseToJsonElement(requireNotNull(server.takeRequest().body).utf8()).jsonObject
        assertEquals("some_not_read", body["memberCompletion"]?.jsonObject?.get("selection")?.toString()?.trim('"'))
        assertEquals(
            "member-2",
            body["memberCompletion"]?.jsonObject?.get("notReadMembershipIds")?.toString()
                ?.trim('[', ']', '"'),
        )
        assertEquals("2026-08-01", body["readOn"]?.toString()?.trim('"'))
        assertEquals("month", body["readOnPrecision"]?.toString()?.trim('"'))
        assertEquals("[\"member-1\"]", body["rereadMembershipIds"]?.toString())
    }

    @Test
    fun pastReadCreateRejectsFutureAndPreEpochReadDates() = runBlocking {
        val tomorrow = PartialDate.of(LocalDate.now().plusDays(1), DatePrecision.Day)
        val nextYear = PartialDate.of(LocalDate.now().year + 1, precision = DatePrecision.Year)!!
        val tooEarly = PartialDate.of(1899, 12, 31)!!
        listOf(tomorrow, nextYear, tooEarly).forEach { readOn ->
            assertThrows(Exception::class.java) {
                runBlocking {
                    repository.createPastReadClubBook(clubId = "club-1", externalId = "external-1", readOn = readOn)
                }
            }
        }
        assertEquals(0, server.requestCount)
    }

    @Test
    fun pastReadCreateSendsYearAsFirstOfJanuary() = runBlocking {
        server.enqueue(MockResponse.Builder().code(201).body(pastReadClubBookJson()).build())

        repository.createPastReadClubBook(
            clubId = "club-1",
            externalId = "external-1",
            readOn = PartialDate.of(2019, 7, 23, DatePrecision.Year),
        )

        val body = Json.parseToJsonElement(requireNotNull(server.takeRequest().body).utf8()).jsonObject
        assertEquals("2019-01-01", body["readOn"]?.toString()?.trim('"'))
        assertEquals("year", body["readOnPrecision"]?.toString()?.trim('"'))
    }

    @Test
    fun recordProgressSendsReadAtWithPrecisionOnlyWhenSet() = runBlocking {
        server.enqueue(MockResponse.Builder().code(200).body(readingRecordJson("record-1")).build())
        server.enqueue(MockResponse.Builder().code(200).body(readingRecordJson("record-1")).build())

        repository.recordProgress("record-1", 40, "progress-1")
        repository.recordProgress("record-1", 50, "progress-2", PartialDate.of(2026, 3, 19, DatePrecision.Month))

        val plain = Json.parseToJsonElement(requireNotNull(server.takeRequest().body).utf8()).jsonObject
        assertEquals(setOf("page", "clientMutationId"), plain.keys)
        val dated = Json.parseToJsonElement(requireNotNull(server.takeRequest().body).utf8()).jsonObject
        assertEquals("2026-03-01", dated["readAt"]?.toString()?.trim('"'))
        assertEquals("month", dated["readAtPrecision"]?.toString()?.trim('"'))
    }

    @Test
    fun progressHistoryAsksTheApiForTheSortAndPage() = runBlocking {
        server.enqueue(
            MockResponse.Builder().code(200).body(
                """{"id":"record-1","progressEntries":[{"id":"p1","page":10,"recordedAt":"2026-03-02T10:00:00Z","readAt":"2026-03-01","readAtPrecision":"month"},{"id":"p2","page":5,"recordedAt":"2026-03-01T10:00:00Z"}],"hasMoreProgress":true}""",
            ).build(),
        )

        val history = repository.progressHistory("record-1", ProgressHistorySort.Read, page = 2)

        val request = server.takeRequest()
        assertEquals("/v1/reading-records/record-1", request.url.encodedPath)
        assertEquals("read", request.url.queryParameter("order"))
        assertEquals("2", request.url.queryParameter("page"))
        assertEquals("20", request.url.queryParameter("limit"))
        assertTrue(history.hasMoreProgress)
        assertEquals(DatePrecision.Month, history.progressEntries[0].readDate?.precision)
        assertEquals(null, history.progressEntries[1].readDate)
    }

    @Test
    fun existingStringDatesDecodeWithDayPrecision() {
        val json = Json { ignoreUnknownKeys = true }
        val club = json.decodeFromString<ClubBook>(pastReadClubBookJson().replace("\"state\"", "\"readOn\":\"2026-08-15\",\"state\""))
        assertEquals("day", club.readOnPrecision)
        assertEquals("2026-08-15", club.readOn)
        assertEquals("day", json.decodeFromString<ReadingRecord>(readingRecordJson("r")).declaredCompletionDatePrecision)
    }

    @Test
    fun pastReadReviewsFollowPaginationAndConfirmImportUsesTheRecordId() = runBlocking {
        server.enqueue(MockResponse.Builder().code(200).body(pastReadReviewPage(1, true, "club-book-1", true)).build())
        server.enqueue(MockResponse.Builder().code(200).body(pastReadReviewPage(2, false, "club-book-2", false)).build())
        server.enqueue(MockResponse.Builder().code(200).body(readingRecordJson("record-1")).build())

        val reviews = repository.listPastReadReviews("club-1")
        val confirmed = repository.confirmImportedReadingRecord("record-1", "confirm-1")

        assertEquals(listOf("club-book-1", "club-book-2"), reviews.map(PastReadReview::clubBookId))
        assertTrue(reviews.first().pendingReview)
        assertEquals("record-1", confirmed.id)
        assertEquals("page=1&limit=100", server.takeRequest().url.query)
        assertEquals("page=2&limit=100", server.takeRequest().url.query)
        val confirmRequest = server.takeRequest()
        assertEquals("/v1/reading-records/record-1/confirm-import", confirmRequest.url.encodedPath)
        assertEquals(
            "confirm-1",
            Json.parseToJsonElement(requireNotNull(confirmRequest.body).utf8()).jsonObject["clientMutationId"]
                ?.toString()?.trim('"'),
        )
    }

    @Test
    fun pastReadReviewResolutionSupportsRejectionAndReusesTheSameMutationId() = runBlocking {
        server.enqueue(MockResponse.Builder().code(200).body(pastReadReviewJson(false)).build())
        server.enqueue(MockResponse.Builder().code(200).body(pastReadReviewJson(false)).build())

        repository.resolvePastReadReview("club-1", "club-book-1", "not_read", "review-retry-1")
        repository.resolvePastReadReview("club-1", "club-book-1", "not_read", "review-retry-1")

        repeat(2) {
            val request = server.takeRequest()
            assertEquals("/v1/clubs/club-1/past-read-reviews/club-book-1", request.url.encodedPath)
            val body = Json.parseToJsonElement(requireNotNull(request.body).utf8()).jsonObject
            assertEquals("not_read", body["outcome"]?.toString()?.trim('"'))
            assertEquals("review-retry-1", body["clientMutationId"]?.toString()?.trim('"'))
        }
    }

    @Test
    fun finishAndGraceUseTerminalClubBookOperationsAndMutationIds() = runBlocking {
        server.enqueue(MockResponse.Builder().code(200).body(pastReadClubBookJson()).build())
        server.enqueue(MockResponse.Builder().code(200).body(graceClubBookJson()).build())

        val finished = repository.finishClubBook("club-1", "book-1", "finish-1")
        val extended = repository.extendClubBookGrace("club-1", "book-1", "grace-1")

        assertEquals("past_read", finished.state)
        assertEquals("available", extended.state)
        val finish = server.takeRequest()
        assertEquals("/v1/clubs/club-1/club-books/book-1/finish", finish.url.encodedPath)
        assertEquals(
            "finish-1",
            Json.parseToJsonElement(requireNotNull(finish.body).utf8()).jsonObject["clientMutationId"]?.toString()?.trim('"'),
        )
        val grace = server.takeRequest()
        assertEquals("/v1/clubs/club-1/club-books/book-1/grace", grace.url.encodedPath)
        assertEquals(
            "grace-1",
            Json.parseToJsonElement(requireNotNull(grace.body).utf8()).jsonObject["clientMutationId"]?.toString()?.trim('"'),
        )
    }

    @Test
    fun aggregatesTwoPagesOfPollsAndRounds() = runBlocking {
        server.enqueue(MockResponse.Builder().code(200).body(pollPage(1, true, "poll-1")).build())
        server.enqueue(MockResponse.Builder().code(200).body(pollPage(2, false, "poll-2")).build())
        assertEquals(
            listOf("poll-1", "poll-2"),
            repository.listSharedReadingPolls("club-1").map(SharedReadingPoll::id),
        )

        server.enqueue(MockResponse.Builder().code(200).body(roundPage(1, true, "round-1")).build())
        server.enqueue(MockResponse.Builder().code(200).body(roundPage(2, false, "round-2")).build())
        assertEquals(
            listOf("round-1", "round-2"),
            repository.listSharedReadingRounds("club-1").map(SharedReadingRound::id),
        )
    }

    @Test
    fun startsExistingScheduledRoundWithOnlyItsMutationIdAndPreservesServerRejection() = runBlocking {
        server.enqueue(
            MockResponse.Builder()
                .code(409)
                .body("{\"code\":\"SHARED_READING_ROUND_SCHEDULED\",\"message\":\"The Shared Reading Round is scheduled to start later.\"}")
                .build()
        )

        val error = assertThrows(ApiCallException::class.java) {
            runBlocking {
                repository.startSharedReadingRound(
                    clubId = "club-1",
                    roundId = "round-1",
                    mutationId = "shared-round-start-1",
                )
            }
        }

        val request = server.takeRequest()
        assertEquals("POST", request.method)
        assertEquals(
            "/v1/clubs/club-1/shared-reading-rounds/round-1/start",
            request.url.encodedPath,
        )
        assertEquals("{\"clientMutationId\":\"shared-round-start-1\"}", request.body?.utf8())
        val failure = error.failure as ApiFailure.UnexpectedStatus
        assertEquals("SHARED_READING_ROUND_SCHEDULED", failure.code?.rawValue)
        assertEquals("The Shared Reading Round is scheduled to start later.", failure.serverMessage)
    }

    @Test
    fun pageTwoFailureDoesNotReturnPartialBooks(): Unit = runBlocking {
        server.enqueue(MockResponse.Builder().code(200).body(
            """{"page":1,"limit":1,"hasNextPage":true,"clubBooks":[],"policy":null}"""
        ).build())
        server.enqueue(MockResponse.Builder().code(500).body(
            """{"code":"INTERNAL_SERVER_ERROR","message":"failed"}"""
        ).build())

        assertThrows(ProductPaginationException::class.java) {
            runBlocking { repository.listClubBooks("club-1") }
        }
    }

    @Test
    fun rejectsAnEmptyReadingRecordPageThatClaimsAnotherPage(): Unit = runBlocking {
        server.enqueue(MockResponse.Builder().code(200).body(
            """{"page":1,"limit":100,"hasNextPage":true,"items":[]}"""
        ).build())

        val error = assertThrows(ProductPaginationException::class.java) {
            runBlocking { repository.listReadingRecords() }
        }

        assertTrue(error.message.orEmpty().contains("empty page"))
        assertEquals("page=1&limit=100", server.takeRequest().url.query)
    }

    @Test
    fun rejectsARepeatedReadingRecordPageIdentity(): Unit = runBlocking {
        server.enqueue(MockResponse.Builder().code(200).body(readingPage(1, true, "record-1")).build())
        server.enqueue(MockResponse.Builder().code(200).body(readingPage(2, true, "record-1")).build())

        val error = assertThrows(ProductPaginationException::class.java) {
            runBlocking { repository.listReadingRecords() }
        }

        assertTrue(error.message.orEmpty().contains("earlier page"))
        assertEquals("page=1&limit=100", server.takeRequest().url.query)
        assertEquals("page=2&limit=100", server.takeRequest().url.query)
    }

    @Test
    fun retainsTheMaxPagesGuardForAReadingRecordChainBeyondOneThousandPages(): Unit = runBlocking {
        repeat(ProductRepository.MAX_PAGES) { page ->
            server.enqueue(
                MockResponse.Builder()
                    .code(200)
                    .body(readingPage(page + 1, hasNext = true, id = "record-${page + 1}"))
                    .build()
            )
        }

        val error = assertThrows(ProductPaginationException::class.java) {
            runBlocking {
                repository.listReadingRecords(pageLimit = ProductRepository.MAX_PAGES + 1)
            }
        }

        assertTrue(error.message.orEmpty().contains(ProductRepository.MAX_PAGES.toString()))
        assertEquals(ProductRepository.MAX_PAGES, server.requestCount)
        var lastQuery: String? = null
        repeat(ProductRepository.MAX_PAGES) { lastQuery = server.takeRequest().url.query }
        assertEquals("page=1000&limit=100", lastQuery)
    }

    @Test
    fun safetyReportReceiptRejectsOmittedNullableClosedAt(): Unit = runBlocking {
        server.enqueue(MockResponse.Builder().code(200).body(
            """{"reportId":"report-1","status":"open","submittedAt":"2026-01-01T00:00:00Z","expiresAt":"2026-01-31T00:00:00Z"}"""
        ).build())

        val error = assertThrows(ApiCallException::class.java) {
            runBlocking { repository.getSafetyReport("report-1") }
        }

        assertTrue(error.failure is ApiFailure.UnexpectedBody)
    }

    @Test
    fun safetyReportReceiptAcceptsExplicitNullClosedAt(): Unit = runBlocking {
        server.enqueue(MockResponse.Builder().code(200).body(
            """{"reportId":"report-1","status":"open","submittedAt":"2026-01-01T00:00:00Z","closedAt":null,"expiresAt":"2026-01-31T00:00:00Z"}"""
        ).build())

        val receipt = repository.getSafetyReport("report-1")

        assertEquals(null, receipt.closedAt)
        val request = server.takeRequest()
        assertEquals("GET", request.method)
        assertEquals("/v1/safety/reports/report-1", request.url.encodedPath)
    }

    @Test
    fun createSafetyReportRequiresExact201Status(): Unit = runBlocking {
        server.enqueue(MockResponse.Builder().code(200).body(safetyReportReceipt()).build())

        val error = assertThrows(ApiCallException::class.java) {
            runBlocking {
                repository.submitSafetyReport(
                    target = SafetyReportTarget.ClubDetails("club-1"),
                    reason = SafetyReportReason.Spam,
                    mutationId = "report-create-1",
                )
            }
        }

        assertTrue(error.failure is ApiFailure.UnexpectedStatus)
    }

    @Test
    fun createSafetyReportSendsEachTypedTargetPayload(): Unit = runBlocking {
        val targets = listOf(
            SafetyReportTarget.SharedNote("club-1", "book-1", "membership-1", "annotation-1") to
                setOf("type", "clubId", "clubBookId", "membershipId", "annotationId"),
            SafetyReportTarget.PageReaction("club-1", "book-2", "membership-2", "reaction-2") to
                setOf("type", "clubId", "clubBookId", "membershipId", "reactionId"),
            SafetyReportTarget.MemberProfile("club-2", "membership-3") to
                setOf("type", "clubId", "membershipId"),
            SafetyReportTarget.ClubDetails("club-3") to
                setOf("type", "clubId"),
        )

        targets.forEachIndexed { index, (target, expectedKeys) ->
            server.enqueue(MockResponse.Builder().code(201).body(safetyReportReceipt()).build())

            repository.submitSafetyReport(
                target = target,
                reason = SafetyReportReason.Other,
                explanation = "context",
                mutationId = "report-create-${index + 1}",
            )

            val request = server.takeRequest()
            assertEquals("POST", request.method)
            assertEquals("/v1/safety/reports", request.url.encodedPath)
            val body = Json.parseToJsonElement(requireNotNull(request.body).utf8()).jsonObject
            val targetBody = requireNotNull(body["target"]).jsonObject
            assertEquals(expectedKeys, targetBody.keys)
            assertEquals(target.type, targetBody["type"]?.toString()?.trim('"'))
            assertEquals(target.clubId, targetBody["clubId"]?.toString()?.trim('"'))
            when (target) {
                is SafetyReportTarget.SharedNote -> {
                    assertEquals("book-${index + 1}", targetBody["clubBookId"]?.toString()?.trim('"'))
                    assertEquals("membership-${index + 1}", targetBody["membershipId"]?.toString()?.trim('"'))
                    assertEquals("annotation-${index + 1}", targetBody["annotationId"]?.toString()?.trim('"'))
                }
                is SafetyReportTarget.PageReaction -> {
                    assertEquals("book-2", targetBody["clubBookId"]?.toString()?.trim('"'))
                    assertEquals("membership-2", targetBody["membershipId"]?.toString()?.trim('"'))
                    assertEquals("reaction-2", targetBody["reactionId"]?.toString()?.trim('"'))
                }
                is SafetyReportTarget.MemberProfile ->
                    assertEquals("membership-${index + 1}", targetBody["membershipId"]?.toString()?.trim('"'))
                is SafetyReportTarget.ClubDetails -> Unit
                is SafetyReportTarget.CommunityNote -> Unit
            }
            assertEquals("other", body["reason"]?.toString()?.trim('"'))
            assertEquals("context", body["explanation"]?.toString()?.trim('"'))
            assertEquals("report-create-${index + 1}", body["clientMutationId"]?.toString()?.trim('"'))
        }
    }

    @Test
    fun restrictedClubSettingsOmitUntouchedIdentityFieldsButIncludeRules(): Unit = runBlocking {
        server.enqueue(MockResponse.Builder().code(200).body(
            """{"id":"club-1","name":"Restricted club","allowsReadingImport":true}"""
        ).build())

        repository.updateClub(
            id = "club-1",
            name = null,
            description = null,
            image = null,
            includeDescription = false,
            includeImage = false,
            allowsReadingImport = true,
            mutationId = "settings-1",
        )

        val request = server.takeRequest()
        val body = Json.parseToJsonElement(requireNotNull(request.body).utf8()).jsonObject
        assertEquals(
            setOf("allowsReadingImport", "clientMutationId"),
            body.keys,
        )
        assertEquals("true", body["allowsReadingImport"]?.toString())
        assertEquals("settings-1", body["clientMutationId"]?.toString()?.trim('"'))
    }

    @Test
    fun clubSettingsIncludeExplicitlyEditedIdentityFields(): Unit = runBlocking {
        server.enqueue(MockResponse.Builder().code(200).body(
            """{"id":"club-1","name":"New name","description":"New description","image":"new-image","allowsReadingImport":true}"""
        ).build())

        val updated = repository.updateClub(
            id = "club-1",
            name = "New name",
            description = "New description",
            image = "new-image",
            includeDescription = true,
            includeImage = true,
            allowsReadingImport = true,
            mutationId = "settings-2",
        )

        val request = server.takeRequest()
        val body = Json.parseToJsonElement(requireNotNull(request.body).utf8()).jsonObject
        assertEquals("New name", body["name"]?.toString()?.trim('"'))
        assertEquals("New description", body["description"]?.toString()?.trim('"'))
        assertEquals("new-image", body["image"]?.toString()?.trim('"'))
        assertEquals("settings-2", body["clientMutationId"]?.toString()?.trim('"'))
        assertEquals("New name", updated.name)
    }

    @Test
    fun restrictionFlagsDefaultToUnrestrictedAndRestoreVisibleValues(): Unit = runBlocking {
        val user = Json.decodeFromString<ClubUser>(
            """{"id":"member-1","name":"Reader","image":"image-ref"}"""
        )
        val club = Json.decodeFromString<Club>(
            """{"id":"club-1","name":"Readers","description":"Description","image":"image-ref"}"""
        )
        val shared = Json.decodeFromString<SharedClubBookEntry>(
            """{"membershipId":"membership-1","user":{"id":"member-1","name":"Reader","image":"image-ref"},"rating":4.5,"notes":["A note"],"trackedPages":120}"""
        )

        assertEquals(false, user.isRestricted)
        assertEquals("Reader", user.visibleName)
        assertEquals("image-ref", user.visibleImage)
        assertEquals(false, club.isRestricted)
        assertEquals("Readers", club.visibleName)
        assertEquals("Description", club.visibleDescription)
        assertEquals("image-ref", club.visibleImage)
        assertEquals(false, shared.notesRestricted)
        assertEquals(listOf("A note"), shared.visibleNotes)
    }

    @Test
    fun restrictionsHideIdentityAndNotesButPreserveRatingAndPages(): Unit = runBlocking {
        val user = Json.decodeFromString<ClubUser>(
            """{"id":"member-1","name":"Hidden","image":"stale-image","isRestricted":true}"""
        )
        val club = Json.decodeFromString<Club>(
            """{"id":"club-1","name":"Hidden club","description":"stale-description","image":"stale-image","isRestricted":true}"""
        )
        val shared = Json.decodeFromString<SharedClubBookEntry>(
            """{"membershipId":"membership-1","user":{"id":"member-1","name":"Hidden","image":"stale-image","isRestricted":true},"rating":4.5,"notes":["private note"],"trackedPages":120,"notesRestricted":true}"""
        )

        assertEquals(null, user.visibleName)
        assertEquals(null, user.visibleImage)
        assertEquals(null, club.visibleName)
        assertEquals(null, club.visibleDescription)
        assertEquals(null, club.visibleImage)
        assertEquals(4.5, requireNotNull(shared.rating), 0.0)
        assertEquals(120, shared.trackedPages)
        assertEquals(emptyList<String>(), shared.visibleNotes)
    }

    private fun pollPage(page: Int, hasNext: Boolean, id: String) =
        """{"page":$page,"limit":1,"hasNextPage":$hasNext,"polls":[{"id":"$id","clubId":"club-1","state":"closed","options":[{"clubBookId":"book-1","voteCount":1}],"totalVotes":1,"createdAt":"2026-01-01T00:00:00Z"}]}"""

    private fun roundPage(page: Int, hasNext: Boolean, id: String) =
        """{"page":$page,"limit":1,"hasNextPage":$hasNext,"rounds":[{"id":"$id","clubId":"club-1","clubBookId":"book-1","state":"finalized","startsAt":"2026-01-01T00:00:00Z","deadlineAt":"2026-02-01T00:00:00Z","durationDays":31}]}"""

    private fun pastReadClubBookJson() =
        """{"id":"book-1","clubId":"club-1","state":"past_read","registeredAt":"2026-01-01T00:00:00Z","archivedAt":null,"pastReadAt":"2026-01-02T00:00:00Z","shelfGraceEndsAt":null,"book":{"id":"book-1","source":"google_books","externalId":"external-1","title":"A book"}}"""

    private fun pastReadReviewPage(page: Int, hasNext: Boolean, clubBookId: String, pending: Boolean) =
        """{"page":$page,"limit":100,"hasNextPage":$hasNext,"reviews":[{"clubBookId":"$clubBookId","membershipId":"membership-1","outcome":"${if (pending) "read" else "not_read"}","pendingReview":$pending,"readingRecordId":${if (pending) "\"record-1\"" else "null"},"readOn":"2026-08-15","pastReadAt":"2026-08-16T00:00:00Z","book":{"id":"book-1","source":"google_books","title":"A book"}}]}"""

    private fun pastReadReviewJson(pending: Boolean) =
        pastReadReviewPage(1, false, "club-book-1", pending)
            .substringAfter("\"reviews\":[")
            .removeSuffix("]}")

    private fun readingRecordJson(id: String) =
        """{"id":"$id","userBookId":"user-book-1","status":"completed","confirmationPending":false,"book":{"id":"book-1","source":"google_books","title":"A book"}}"""

    private fun graceClubBookJson() =
        """{"id":"book-1","clubId":"club-1","state":"available","registeredAt":"2026-01-01T00:00:00Z","archivedAt":null,"pastReadAt":null,"shelfGraceEndsAt":"2026-01-08T00:00:00Z","book":{"id":"book-1","source":"google_books","externalId":"external-1","title":"A book"}}"""

    private fun readingPage(page: Int, hasNext: Boolean, id: String) =
        """{"page":$page,"limit":100,"hasNextPage":$hasNext,"items":[{"id":"$id","userBookId":"user-book-1","status":"reading","currentPage":1,"totalPagesSnapshot":100,"book":{"id":"book-1","source":"google_books","title":"A book"}}]}"""

    private fun safetyReportReceipt() =
        """{"reportId":"report-1","status":"open","submittedAt":"2026-01-01T00:00:00Z","closedAt":null,"expiresAt":"2026-01-31T00:00:00Z"}"""
}
