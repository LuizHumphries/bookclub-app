package com.bookclub.app

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.Book
import androidx.compose.runtime.Composable
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.android.tools.screenshot.PreviewTest
import com.bookclub.app.app.AppRoute
import com.bookclub.app.app.AppTab
import com.bookclub.app.app.AuthFormState
import com.bookclub.app.app.BookclubUiState
import com.bookclub.app.app.ClubsUiState
import com.bookclub.app.app.LibraryUiState
import com.bookclub.app.app.ProductUiState
import com.bookclub.app.app.SessionState
import com.bookclub.app.core.auth.AuthUser
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.CatalogBook
import com.bookclub.app.core.product.Club
import com.bookclub.app.core.product.ClubBook
import com.bookclub.app.core.product.ClubBookPolicy
import com.bookclub.app.core.product.ClubMembership
import com.bookclub.app.core.product.ClubMembershipPolicy
import com.bookclub.app.core.product.ClubReading
import com.bookclub.app.core.product.ClubSnapshot
import com.bookclub.app.core.product.ClubUser
import com.bookclub.app.core.product.LibraryEntry
import com.bookclub.app.core.product.LibraryFilter
import com.bookclub.app.core.product.ReadingRecord
import com.bookclub.app.core.product.UserBook
import com.bookclub.app.core.settings.BookclubAppearance
import com.bookclub.app.ui.BookclubActions
import com.bookclub.app.ui.BookclubApp
import com.bookclub.app.ui.AccountScreen
import com.bookclub.app.ui.ClubBookVaultCard
import com.bookclub.app.ui.ClubsScreen
import com.bookclub.app.ui.HomeScreen
import com.bookclub.app.ui.LibraryScreen
import com.bookclub.app.ui.PersonalBookScreen
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonSize
import com.bookclub.app.ui.components.BookclubButtonVariant
import com.bookclub.app.ui.components.BookclubChip
import com.bookclub.app.ui.components.BookclubCover
import com.bookclub.app.ui.components.BookclubEmptyState
import com.bookclub.app.ui.components.BookclubNotice
import com.bookclub.app.ui.components.BookclubNoticeTone
import com.bookclub.app.ui.components.BookclubPage
import com.bookclub.app.ui.components.BookclubProgressDial
import com.bookclub.app.ui.components.BookclubRating
import com.bookclub.app.ui.components.BookclubRatingMark
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubTheme
import com.bookclub.app.ui.theme.BookclubThemeValues

@PreviewTest
@Preview(name = "auth-landing-en-light", widthDp = 393, heightDp = 852, locale = "en-rUS")
@Composable
fun AuthLandingEnglishLightPreview() {
    PreviewApp(BookclubUiState(session = SessionState.SignedOut))
}

@PreviewTest
@Preview(
    name = "auth-sign-in-pt-dark",
    widthDp = 393,
    heightDp = 852,
    locale = "pt-rBR",
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
fun AuthSignInPortugueseDarkPreview() {
    PreviewApp(
        BookclubUiState(
            session = SessionState.SignedOut,
            language = ProductLanguage.PortugueseBR,
            authRoute = AppRoute.SignIn,
            appearance = BookclubAppearance.Dark,
            form = AuthFormState(email = "leitora@exemplo.com"),
        )
    )
}

@PreviewTest
@Preview(name = "library-all-en-light", widthDp = 393, heightDp = 852, locale = "en-rUS")
@Composable
fun LibraryAllEnglishLightPreview() {
    PreviewScreen(
        state = BookclubUiState(
            session = SessionState.Authenticated(
                AuthUser(name = "Avery", email = "avery@example.com")
            ),
            selectedTab = AppTab.Library,
            product = parityProduct(),
        ),
    ) { state, copy -> LibraryScreen(state, copy, BookclubActions()) }
}

@PreviewTest
@Preview(
    name = "library-all-pt-large-text",
    widthDp = 393,
    heightDp = 852,
    locale = "pt-rBR",
    fontScale = 1.5f,
)
@Composable
fun LibraryAllPortugueseLargeTextPreview() {
    PreviewScreen(
        state = BookclubUiState(
            session = SessionState.Authenticated(
                AuthUser(name = "Marina Costa", email = "marina@exemplo.com", emailVerified = true)
            ),
            language = ProductLanguage.PortugueseBR,
            selectedTab = AppTab.Library,
            product = parityProduct(),
        ),
    ) { state, copy -> LibraryScreen(state, copy, BookclubActions()) }
}

@PreviewTest
@Preview(
    name = "clubs-populated-en-dark",
    widthDp = 393,
    heightDp = 852,
    locale = "en-rUS",
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
fun ClubsPopulatedEnglishDarkPreview() {
    PreviewScreen(
        state = BookclubUiState(
            session = SessionState.Authenticated(AuthUser(name = "Avery", email = "avery@example.com")),
            selectedTab = AppTab.Clubs,
            appearance = BookclubAppearance.Dark,
            product = parityProduct(),
        ),
    ) { state, copy -> ClubsScreen(state, copy, BookclubActions()) }
}

@PreviewTest
@Preview(name = "club-book-vault-en-light", widthDp = 393, heightDp = 852, locale = "en-rUS")
@Composable
fun ClubBookVaultEnglishLightPreview() {
    val copy = ProductCopy.load(LocalContext.current)
    val books = vaultBooks()
    BookclubTheme {
        BookclubPage(topPadding = BookclubSpace.s2, showsPattern = false) {
            androidx.compose.material3.Text(
                "Club book vault",
                style = BookclubThemeValues.type.headlineLarge,
                color = BookclubThemeValues.colors.onSurface,
            )
            ClubBookVaultCard(
                books = books,
                countLabel = copy.text(
                    "clubBookVaultCount",
                    ProductLanguage.EnglishUS,
                    variant = 2,
                    parameters = mapOf("count" to books.size.toString()),
                ),
                isExpanded = false,
                copy = copy,
                language = ProductLanguage.EnglishUS,
                onToggle = {},
            )
            ClubBookVaultCard(
                books = books,
                countLabel = copy.text(
                    "clubBookVaultCount",
                    ProductLanguage.EnglishUS,
                    variant = 2,
                    parameters = mapOf("count" to books.size.toString()),
                ),
                isExpanded = true,
                copy = copy,
                language = ProductLanguage.EnglishUS,
                onToggle = {},
            )
        }
    }
}

@PreviewTest
@Preview(name = "home-closed-owner-en-light", widthDp = 393, heightDp = 852, locale = "en-rUS")
@Composable
fun HomeClosedOwnerEnglishLightPreview() {
    PreviewScreen(
        state = BookclubUiState(
            session = SessionState.Authenticated(AuthUser(name = "Avery", email = "avery@example.com")),
            selectedTab = AppTab.Home,
            product = homeClubProduct(closed = true),
        ),
    ) { state, copy ->
        HomeScreen(
            state,
            (state.session as SessionState.Authenticated).user,
            copy,
            BookclubActions(),
            greetingHour = 18,
        )
    }
}

@PreviewTest
@Preview(name = "home-open-no-book-en-light", widthDp = 393, heightDp = 852, locale = "en-rUS")
@Composable
fun HomeOpenNoBookEnglishLightPreview() {
    PreviewScreen(
        state = BookclubUiState(
            session = SessionState.Authenticated(AuthUser(name = "Avery", email = "avery@example.com")),
            selectedTab = AppTab.Home,
            product = homeClubProduct(closed = false),
        ),
    ) { state, copy ->
        HomeScreen(
            state,
            (state.session as SessionState.Authenticated).user,
            copy,
            BookclubActions(),
            greetingHour = 18,
        )
    }
}

@PreviewTest
@Preview(name = "personal-book-club-tape-en-light", widthDp = 393, heightDp = 852, locale = "en-rUS")
@Composable
fun PersonalBookClubTapeEnglishLightPreview() {
    PreviewScreen(
        state = BookclubUiState(
            session = SessionState.Authenticated(AuthUser(name = "Avery", email = "avery@example.com")),
            selectedTab = AppTab.Library,
            detailRoute = AppRoute.PersonalBook(READING_USER_BOOK_ID),
            product = parityProduct(),
        ),
    ) { state, copy -> PersonalBookScreen(READING_USER_BOOK_ID, state, copy, BookclubActions()) }
}

@PreviewTest
@Preview(
    name = "account-pt-dark",
    widthDp = 393,
    heightDp = 852,
    locale = "pt-rBR",
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
fun AccountPortugueseDarkPreview() {
    PreviewScreen(
        state = BookclubUiState(
            session = SessionState.Authenticated(
                AuthUser(name = "Marina Costa", email = "marina@exemplo.com", emailVerified = true)
            ),
            language = ProductLanguage.PortugueseBR,
            selectedTab = AppTab.Account,
            appearance = BookclubAppearance.Dark,
            product = parityProduct(),
        ),
    ) { state, copy ->
        AccountScreen(
            state,
            state.session.let { it as SessionState.Authenticated }.user,
            copy,
            BookclubActions(),
        )
    }
}

@PreviewTest
@Preview(name = "component-contracts-en-light", widthDp = 393, heightDp = 852)
@Composable
fun ComponentContractsEnglishLightPreview() {
    BookclubTheme {
        BookclubPage(topPadding = BookclubSpace.s2) {
            androidx.compose.material3.Text(
                "Component contracts",
                style = BookclubThemeValues.type.headlineLarge,
                color = BookclubThemeValues.colors.onSurface,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
                BookclubChip("Reading", selected = true, onClick = {})
                BookclubChip("Paused", selected = false, onClick = {})
            }
            BookclubButton("Primary action", {})
            BookclubButton(
                "Quiet action",
                {},
                variant = BookclubButtonVariant.Tonal,
                size = BookclubButtonSize.Medium,
            )
            BookclubNotice(
                "Your changes are ready.",
                tone = BookclubNoticeTone.Success,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackMd)) {
                BookclubCover("No cover needed", imageReference = null, width = 84.dp)
                Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
                    BookclubProgressDial(fraction = 143f / 448f, text = "143")
                    BookclubRatingMark(4.5, accessibilityLabel = "4.5 out of 5")
                }
            }
            BookclubRating(3.5, accessibilityValue = "Rating", onChange = {})
            BookclubEmptyState(
                title = "Nothing here yet",
                body = "The action explains the next useful move.",
                icon = Icons.Outlined.Book,
                accent = BookclubThemeValues.accents.moss,
                action = "Add book",
                onAction = {},
            )
        }
    }
}

@Composable
private fun PreviewApp(state: BookclubUiState) {
    val copy = ProductCopy.load(LocalContext.current)
    BookclubTheme(darkTheme = state.appearance == BookclubAppearance.Dark) {
        BookclubApp(state, copy, BookclubActions())
    }
}

@Composable
private fun PreviewScreen(
    state: BookclubUiState,
    content: @Composable (BookclubUiState, ProductCopy) -> Unit,
) {
    val copy = ProductCopy.load(LocalContext.current)
    BookclubTheme(darkTheme = state.appearance == BookclubAppearance.Dark) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = BookclubThemeValues.colors.surface,
            contentColor = BookclubThemeValues.colors.onSurface,
        ) {
            content(state, copy)
        }
    }
}

private const val READING_USER_BOOK_ID = "00000000-0000-4000-8000-000000000101"
private const val VIEWER_MEMBERSHIP_ID = "00000000-0000-4000-8000-000000000401"
private const val AFTER_HOURS_ID = "00000000-0000-4000-8000-000000000201"
private const val SUNDAY_MARGINS_ID = "00000000-0000-4000-8000-000000000202"

private fun vaultBooks(): List<ClubBook> = listOf(
    fixtureBook(
        id = "00000000-0000-4000-8000-000000000501",
        externalId = "golden-vault-1",
        title = "The Left Hand of Darkness",
        author = "Ursula K. Le Guin",
        pages = 304,
    ),
    fixtureBook(
        id = "00000000-0000-4000-8000-000000000502",
        externalId = "golden-vault-2",
        title = "Tomorrow, and Tomorrow, and Tomorrow",
        author = "Gabrielle Zevin",
        pages = 416,
    ),
    fixtureBook(
        id = "00000000-0000-4000-8000-000000000503",
        externalId = "golden-vault-3",
        title = "A Psalm for the Wild-Built",
        author = "Becky Chambers",
        pages = 160,
    ),
).mapIndexed { index, book ->
    ClubBook(
        id = "00000000-0000-4000-8000-00000000040$index",
        clubId = AFTER_HOURS_ID,
        state = "available",
        book = book,
    )
}

private fun homeClubProduct(closed: Boolean): ProductUiState {
    val homeReading = fixtureEntry(
        userBookId = "00000000-0000-4000-8000-000000000121",
        book = fixtureBook(
            id = "00000000-0000-4000-8000-000000000021",
            externalId = "fixture-home-reading",
            title = "The Left Hand of Darkness",
            author = "Ursula K. Le Guin",
            pages = 304,
        ),
        status = "reading",
        page = 74,
        rating = null,
        notes = emptyList(),
    )
    val membership = ClubMembership(
        id = VIEWER_MEMBERSHIP_ID,
        role = if (closed) "owner" else "member",
        state = "active",
        joinedAt = "2026-07-01T12:00:00Z",
        user = ClubUser(id = "reader-1", name = "Avery"),
    )
    val memberCount = if (closed) 8 else 5
    val memberships = listOf(membership) + (2..memberCount).map { index ->
        ClubMembership(
            id = "00000000-0000-4000-8000-00000000042$index",
            role = "member",
            state = "active",
            joinedAt = "2026-07-0${index}T12:00:00Z",
            user = ClubUser(id = "home-reader-$index", name = "Reader $index"),
        )
    }
    val club = Club(
        id = if (closed) AFTER_HOURS_ID else SUNDAY_MARGINS_ID,
        name = if (closed) "After Hours" else "Sunday Margins",
        description = if (closed) "Books worth staying up for." else "Slow reads and loud notes.",
        state = if (closed) "closed" else "open",
        createdAt = "2026-07-01T12:00:00Z",
        viewerMembership = membership,
        availableActions = if (closed) listOf("reopen_club") else emptyList(),
    )
    val staleBook = fixtureBook(
        id = "00000000-0000-4000-8000-000000000011",
        externalId = "fixture-stale-closed-reading",
        title = "A Stale Closed Reading",
        author = "Fixture Author",
        pages = 320,
    )
    val clubBook = ClubBook(
        id = "00000000-0000-4000-8000-000000000511",
        clubId = club.id,
        state = "available",
        book = staleBook,
    )
    val snapshot = ClubSnapshot(
        club = club,
        memberships = memberships,
        membershipPolicy = ClubMembershipPolicy(
            maxMembershipsPerClub = 12,
            totalMemberships = memberships.size,
        ),
        books = if (closed) listOf(clubBook) else emptyList(),
        bookPolicy = ClubBookPolicy(
            maxAvailableClubBooks = 8,
            availableClubBooks = if (closed) 1 else 0,
        ),
        readings = if (closed) listOf(
            ClubReading(
                id = "00000000-0000-4000-8000-000000000611",
                clubMembershipId = membership.id,
                clubBookId = clubBook.id,
                trackedPages = 143,
                startedAt = "2026-08-10T12:00:00Z",
            )
        ) else emptyList(),
    )
    return ProductUiState(
        library = LibraryUiState(
            entries = listOf(homeReading),
            clubs = listOf(club),
            isInitialLoad = false,
            filter = LibraryFilter.All,
        ),
        clubs = ClubsUiState(
            isLoadingList = false,
            snapshots = mapOf(club.id to snapshot),
        ),
    )
}

private fun parityProduct(): ProductUiState {
    val readingBook = fixtureBook(
        "00000000-0000-4000-8000-000000000001",
        "google-reading-room",
        "The Invisible Life of Addie LaRue",
        "V. E. Schwab",
        448,
    )
    val pausedBook = fixtureBook(
        "00000000-0000-4000-8000-000000000002",
        "google-paused",
        "Tomorrow, and Tomorrow, and Tomorrow",
        "Gabrielle Zevin",
        416,
    )
    val nextBook = fixtureBook(
        "00000000-0000-4000-8000-000000000003",
        "google-next",
        "A Psalm for the Wild-Built",
        "Becky Chambers",
        160,
    )
    val finishedBook = fixtureBook(
        "00000000-0000-4000-8000-000000000004",
        "google-finished",
        "The Song of Achilles",
        "Madeline Miller",
        384,
    )
    val entries = listOf(
        fixtureEntry(
            READING_USER_BOOK_ID,
            readingBook,
            "reading",
            143,
            4.5,
            listOf("The deal with the dark keeps changing shape."),
        ),
        fixtureEntry(
            "00000000-0000-4000-8000-000000000102",
            pausedBook,
            "paused",
            92,
            4.0,
            emptyList(),
        ),
        fixtureEntry(
            "00000000-0000-4000-8000-000000000103",
            nextBook,
            null,
            0,
            null,
            emptyList(),
        ),
        fixtureEntry(
            "00000000-0000-4000-8000-000000000104",
            finishedBook,
            "completed",
            384,
            5.0,
            listOf("Tender and devastating."),
        ),
    )

    val viewer = ClubMembership(
        id = VIEWER_MEMBERSHIP_ID,
        role = "owner",
        state = "active",
        joinedAt = "2026-07-01T12:00:00Z",
        user = ClubUser(id = "reader-1", name = "Avery"),
        availableActions = listOf("transfer_ownership"),
    )
    val afterMembers = listOf(viewer) + (2..8).map { index ->
        ClubMembership(
            id = "00000000-0000-4000-8000-00000000040$index",
            role = "member",
            state = "active",
            joinedAt = "2026-07-0${index}T12:00:00Z",
            user = ClubUser(id = "reader-$index", name = "Reader $index"),
        )
    }
    val afterClub = Club(
        id = AFTER_HOURS_ID,
        name = "After Hours",
        description = "Books worth staying up for.",
        state = "open",
        createdAt = "2026-07-01T12:00:00Z",
        viewerMembership = viewer,
        availableActions = listOf("edit", "delete", "close", "create_invitation", "create_club_book"),
    )
    val afterClubBook = ClubBook(
        id = "00000000-0000-4000-8000-000000000501",
        clubId = AFTER_HOURS_ID,
        state = "available",
        book = readingBook,
    )
    val afterReadings = afterMembers.take(5).mapIndexed { index, membership ->
        ClubReading(
            id = "00000000-0000-4000-8000-00000000060${index + 1}",
            clubMembershipId = membership.id,
            clubBookId = afterClubBook.id,
            trackedPages = if (index == 0) 143 else 130 + index * 10,
            startedAt = "2026-08-${10 + index}T12:00:00Z",
        )
    }
    val afterSnapshot = ClubSnapshot(
        club = afterClub,
        memberships = afterMembers,
        membershipPolicy = ClubMembershipPolicy(maxMembershipsPerClub = 12, totalMemberships = 8),
        books = listOf(afterClubBook),
        bookPolicy = ClubBookPolicy(maxAvailableClubBooks = 8, availableClubBooks = 1),
        readings = afterReadings,
    )

    val sundayViewer = ClubMembership(
        id = "00000000-0000-4000-8000-000000000411",
        role = "member",
        state = "active",
        user = ClubUser(id = "reader-1", name = "Avery"),
    )
    val sundayMembers = (1..5).map { index ->
        if (index == 1) sundayViewer else ClubMembership(
            id = "00000000-0000-4000-8000-00000000041$index",
            role = "member",
            state = "active",
            user = ClubUser(id = "sunday-$index", name = "Sunday Reader $index"),
        )
    }
    val sundayClub = Club(
        id = SUNDAY_MARGINS_ID,
        name = "Sunday Margins",
        description = "Slow reads and loud notes.",
        state = "open",
        createdAt = "2026-07-15T12:00:00Z",
        viewerMembership = sundayViewer,
    )
    val sundaySnapshot = ClubSnapshot(
        club = sundayClub,
        memberships = sundayMembers,
        membershipPolicy = ClubMembershipPolicy(maxMembershipsPerClub = 12, totalMemberships = 5),
        books = emptyList(),
        bookPolicy = ClubBookPolicy(maxAvailableClubBooks = 8, availableClubBooks = 0),
        readings = emptyList(),
    )

    return ProductUiState(
        library = LibraryUiState(
            entries = entries,
            clubs = listOf(afterClub, sundayClub),
            isInitialLoad = false,
            filter = LibraryFilter.All,
            showsGrid = true,
        ),
        clubs = ClubsUiState(
            isLoadingList = false,
            snapshots = mapOf(AFTER_HOURS_ID to afterSnapshot, SUNDAY_MARGINS_ID to sundaySnapshot),
        ),
    )
}

private fun fixtureBook(
    id: String,
    externalId: String,
    title: String,
    author: String,
    pages: Int,
): CatalogBook = CatalogBook(
    id = id,
    source = "google_books",
    externalId = externalId,
    title = title,
    authors = listOf(author),
    pageCount = pages,
    publisher = "Fixture Press",
    publishedDate = "2024",
    mainCategory = "Fiction",
    categories = listOf("Fiction"),
    language = "en",
)

private fun fixtureEntry(
    userBookId: String,
    book: CatalogBook,
    status: String?,
    page: Int,
    rating: Double?,
    notes: List<String>,
): LibraryEntry {
    val userBook = UserBook(
        id = userBookId,
        rating = rating,
        notes = notes,
        createdAt = "2026-07-01T12:00:00Z",
        updatedAt = "2026-08-20T12:00:00Z",
        book = book,
    )
    val record = status?.let {
        ReadingRecord(
            id = userBookId.replace("000101", "000301"),
            userBookId = userBookId,
            status = it,
            currentPage = page,
            totalPagesSnapshot = book.pageCount,
            startedAt = "2026-08-01T12:00:00Z",
            completedAt = if (it == "completed") "2026-08-18T12:00:00Z" else null,
            updatedAt = "2026-08-20T12:00:00Z",
            book = book,
        )
    }
    return LibraryEntry(userBook, record, listOfNotNull(record))
}
