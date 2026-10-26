package com.bookclub.app.feature.library.store

import com.bookclub.app.feature.clubs.models.ClubReading
import com.bookclub.app.feature.clubs.models.ClubSummary
import com.bookclub.app.feature.library.models.BookSummary
import com.bookclub.app.feature.library.models.LibraryBook
import com.bookclub.app.feature.userbook.models.APIBook
import com.bookclub.app.feature.userbook.models.APIReadingRecord
import com.bookclub.app.feature.userbook.models.APIUserBook
import com.bookclub.app.feature.userbook.models.ReadingStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/** Debug-only shelf data for native design work, matching LibraryStore+Sample.swift. */
internal val LibraryStore.Companion.sample: LibraryStore
    get() {
        val pride = debugBook(
            id = "b1",
            title = "Orgulho e preconceito",
            author = "Jane Austen",
            pages = 424,
            cover = "https://books.google.com/books/content?printsec=frontcover&img=1&zoom=3&id=s1gVAAAAYAAJ",
        )
        val dorian = debugBook("b2", "O retrato de Dorian Gray", "Oscar Wilde", 288)
        val frankenstein = debugBook("b3", "Frankenstein", "Mary Shelley", 280)
        val dancer = debugBook("b4", "A bailarina e o mar", "Clarice Lispector", 192)

        return LibraryStore(
            scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate),
            books = listOf(
                debugEntry("u1", pride, 132, ReadingStatus.reading, rating = 4.0, notes = listOf(
                    "Elizabeth diz o que pensa e isso muda tudo.",
                    "Cap. 34 relido duas vezes.",
                )),
                debugEntry("u2", dorian, 96, ReadingStatus.reading),
                debugEntry("u3", frankenstein, 280, ReadingStatus.completed, rating = 5.0),
                debugEntry("u4", dancer, 0, status = null),
            ),
            clubs = listOf(
                ClubSummary(
                    id = "c1",
                    name = "Clássicos às quintas",
                    memberCount = 7,
                    isOwner = true,
                    reading = ClubReading(
                        book = BookSummary(dorian),
                        targetPage = 180,
                        readerPage = 96,
                        readerCount = 3,
                    ),
                    description = "Um capítulo por quinta-feira.",
                    bookCount = 4,
                ),
                ClubSummary(
                    id = "c2",
                    name = "Turma da tarde",
                    memberCount = 4,
                    isOwner = false,
                    reading = null,
                ),
            ),
        )
    }

private const val debugTimestamp = "2026-08-16T19:30:00Z"

private fun debugBook(
    id: String,
    title: String,
    author: String,
    pages: Int,
    cover: String? = null,
) = APIBook(
    id = id,
    source = "google_books",
    externalId = id,
    title = title,
    authors = listOf(author),
    pageCount = pages,
    publisher = "Companhia",
    publishedDate = "1913",
    coverImageUrl = cover,
    language = "pt",
)

private fun debugEntry(
    id: String,
    book: APIBook,
    page: Int,
    status: ReadingStatus?,
    rating: Double? = null,
    notes: List<String> = emptyList(),
): LibraryBook = LibraryBook(
    userBook = APIUserBook(
        id = id,
        origin = "personal",
        rating = rating,
        notes = notes,
        createdAt = debugTimestamp,
        updatedAt = debugTimestamp,
        book = book,
    ),
    record = status?.let {
        APIReadingRecord(
            id = "r-$id",
            userBookId = id,
            status = it,
            currentPage = page.toLong(),
            totalPagesSnapshot = book.pageCount.toLong(),
            startedAt = debugTimestamp,
            completedAt = debugTimestamp.takeIf { status == ReadingStatus.completed },
            updatedAt = debugTimestamp,
            book = book,
        )
    },
)
