package com.bookclub.app

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.Book
import androidx.compose.runtime.Composable
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.material3.Surface
import androidx.compose.material3.Snackbar
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.android.tools.screenshot.PreviewTest
import com.bookclub.app.app.AppRoute
import com.bookclub.app.app.AppTab
import com.bookclub.app.app.AuthFormState
import com.bookclub.app.app.BadgesLoadState
import com.bookclub.app.app.BadgesUiState
import com.bookclub.app.app.BookclubUiState
import com.bookclub.app.app.ClubsUiState
import com.bookclub.app.app.LibraryUiState
import com.bookclub.app.app.ProductSheet
import com.bookclub.app.app.ProductUiState
import com.bookclub.app.app.SessionState
import com.bookclub.app.core.auth.AuthUser
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.CatalogBook
import com.bookclub.app.core.product.APIClubBookPageReaction
import com.bookclub.app.core.product.APIPageReactionAuthor
import com.bookclub.app.core.product.APIPageReactionProfile
import com.bookclub.app.core.product.BadgeDefinition
import com.bookclub.app.core.product.BadgeFamily
import com.bookclub.app.core.product.BadgeFamilyProgress
import com.bookclub.app.core.product.Club
import com.bookclub.app.core.product.ClubBook
import com.bookclub.app.core.product.ClubBookAudienceOption
import com.bookclub.app.core.product.ClubBookPolicy
import com.bookclub.app.core.product.ClubMembership
import com.bookclub.app.core.product.ClubMembershipPolicy
import com.bookclub.app.core.product.ClubReading
import com.bookclub.app.core.product.ClubSnapshot
import com.bookclub.app.core.product.ClubSummary
import com.bookclub.app.core.product.ClubUser
import com.bookclub.app.core.product.ClubViewerReadingSummary
import com.bookclub.app.core.product.LibraryEntry
import com.bookclub.app.core.product.LibraryFilter
import com.bookclub.app.core.product.PageReactionContent
import com.bookclub.app.core.product.PageReactionVisibility
import com.bookclub.app.core.product.ReadingRecord
import com.bookclub.app.core.product.ReactionsUiState
import com.bookclub.app.core.product.SearchBook
import com.bookclub.app.core.product.SafetyReportReceipt
import com.bookclub.app.core.product.SafetyReportReason
import com.bookclub.app.core.product.SafetyReportTarget
import com.bookclub.app.core.product.SharedReadingPoll
import com.bookclub.app.core.product.SharedReadingPollOption
import com.bookclub.app.core.product.SharedReadingRound
import com.bookclub.app.core.product.SharedClubBookEntry
import com.bookclub.app.core.product.SharedClubBookAnnotation
import com.bookclub.app.core.product.SharedClubBookAnnotationAuthor
import com.bookclub.app.core.product.SharedClubBookAnnotationProfile
import com.bookclub.app.core.product.UserBook
import com.bookclub.app.core.product.UserBookAnnotation
import com.bookclub.app.core.product.UserBookAnnotationAudience
import com.bookclub.app.core.settings.BookclubAppearance
import com.bookclub.app.core.settings.BookclubAppIcon
import com.bookclub.app.ui.HomeLoadingState
import com.bookclub.app.ui.HomeScreen
import com.bookclub.app.ui.HomeBadgesPreview
import com.bookclub.app.ui.BadgeDetailSheet
import com.bookclub.app.ui.BadgeAwardCard
import com.bookclub.app.ui.BadgeAwardCarouselCard
import com.bookclub.app.ui.BadgesScreen
import com.bookclub.app.ui.LibraryLoadingState
import com.bookclub.app.ui.ClubsLoadingState
import com.bookclub.app.ui.ClubDetailLoadingState
import com.bookclub.app.ui.SharedReadingBooksLoadingCard
import com.bookclub.app.ui.SearchLoadingState
import com.bookclub.app.ui.ClubVaultLoadingState
import com.bookclub.app.ui.ClubInvitationsLoadingState
import com.bookclub.app.ui.SharedReadingLoadingState
import com.bookclub.app.ui.PersonalBookLoadingState
import com.bookclub.app.ui.BookclubActions
import com.bookclub.app.ui.BookclubApp
import com.bookclub.app.ui.AccountScreen
import com.bookclub.app.ui.ClubBookDeckCard
import com.bookclub.app.ui.ClubDetailScreen
import com.bookclub.app.ui.ClubVaultScreen
import com.bookclub.app.ui.ClubSheet
import com.bookclub.app.ui.ClubRulesInfoSheet
import com.bookclub.app.ui.ClubsScreen
import com.bookclub.app.ui.CreateClubScreen
import com.bookclub.app.ui.HomeScreen
import com.bookclub.app.ui.LibraryScreen
import com.bookclub.app.ui.PersonalBookScreen
import com.bookclub.app.ui.PageReactionComposerDialog
import com.bookclub.app.ui.PageReactionComposerAudience
import com.bookclub.app.ui.PageReactionComposerSeed
import com.bookclub.app.ui.PageReactionComposerStep
import com.bookclub.app.ui.ReactionsScreen
import com.bookclub.app.ui.SharedReadingManualPicker
import com.bookclub.app.ui.SharedReadingDurationPicker
import com.bookclub.app.ui.SharedReadingBookOption
import com.bookclub.app.ui.SharedReadingDrawStage
import com.bookclub.app.ui.SharedReadingDrawPlan
import com.bookclub.app.ui.SharedReadingPollSetupContent
import com.bookclub.app.ui.SharedReadingManagerSelectionCard
import com.bookclub.app.ui.SharedReadingPollCard
import com.bookclub.app.ui.SharedReadingSelectedBookCard
import com.bookclub.app.ui.SharedReadingWaitingCard
import com.bookclub.app.ui.components.BookclubSearchLoadingRows
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubAppIconPicker
import java.time.LocalDate
import java.time.ZoneId
import com.bookclub.app.ui.components.BookclubAppIconPickerItem
import com.bookclub.app.ui.components.BookclubButtonSize
import com.bookclub.app.ui.components.BookclubButtonVariant
import com.bookclub.app.ui.components.BookclubChip
import com.bookclub.app.ui.components.BookclubCover
import com.bookclub.app.ui.components.BookclubEmptyState
import com.bookclub.app.ui.components.BookclubFinishCard
import com.bookclub.app.ui.components.BookclubNotice
import com.bookclub.app.ui.components.BookclubNoticeTone
import com.bookclub.app.ui.components.BookclubPage
import com.bookclub.app.ui.components.BookclubSectionTitle
import com.bookclub.app.ui.components.BookclubProgressDial
import com.bookclub.app.ui.components.BookclubRating
import com.bookclub.app.ui.components.BookclubRatingMark
import com.bookclub.app.ui.components.BookclubSettingsGroup
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubBadgeMetric
import com.bookclub.app.ui.theme.BookclubCompletion
import com.bookclub.app.ui.theme.BookclubTheme
import com.bookclub.app.ui.theme.BookclubThemeValues
import com.bookclub.app.ui.theme.BookclubPageFlow
import com.bookclub.app.ui.theme.PageBackdrop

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
@Preview(name = "badges-zero-earned-pt-light", widthDp = 393, heightDp = 852, locale = "pt-rBR")
@Composable
fun BadgesZeroEarnedPortugueseLightPreview() {
    val state = BookclubUiState(
        session = SessionState.Authenticated(AuthUser(name = "Avery", email = "avery@example.com")),
        language = ProductLanguage.PortugueseBR,
        product = parityProduct().copy(badges = badgeFixture("zeroEarned")),
    )
    PreviewScreen(state) { current, copy -> BadgesScreen(current, copy, BookclubActions()) }
}

@PreviewTest
@Preview(
    name = "badges-partial-earned-en-dark",
    widthDp = 393,
    heightDp = 852,
    locale = "en-rUS",
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
fun BadgesPartialEarnedEnglishDarkPreview() {
    val state = BookclubUiState(
        session = SessionState.Authenticated(AuthUser(name = "Avery", email = "avery@example.com")),
        appearance = BookclubAppearance.Dark,
        product = parityProduct().copy(badges = badgeFixture("partialEarned")),
    )
    PreviewScreen(state) { current, copy -> BadgesScreen(current, copy, BookclubActions()) }
}

@PreviewTest
@Preview(name = "home-badge-featured-en-light", widthDp = 393, heightDp = 852, locale = "en-rUS")
@Composable
fun HomeBadgeFeaturedEnglishLightPreview() {
    val state = BookclubUiState(
        session = SessionState.Authenticated(AuthUser(name = "Avery", email = "avery@example.com")),
        product = parityProduct().copy(badges = badgeFixture("partialEarned")),
    )
    PreviewScreen(state) { current, copy ->
        BookclubPage(flow = BookclubPageFlow.Page, backdrop = PageBackdrop.Home) {
            HomeBadgesPreview(current, copy, BookclubActions())
        }
    }
}

@PreviewTest
@Preview(name = "home-badge-no-earned-pt-light", widthDp = 393, heightDp = 852, locale = "pt-rBR")
@Composable
fun HomeBadgeNoEarnedPortugueseLightPreview() {
    val state = BookclubUiState(
        session = SessionState.Authenticated(AuthUser(name = "Avery", email = "avery@example.com")),
        language = ProductLanguage.PortugueseBR,
        product = parityProduct().copy(badges = badgeFixture("zeroEarned")),
    )
    PreviewScreen(state) { current, copy ->
        BookclubPage(flow = BookclubPageFlow.Page, backdrop = PageBackdrop.Home) {
            HomeBadgesPreview(current, copy, BookclubActions())
        }
    }
}

@PreviewTest
@Preview(name = "badges-detail-pt-light", widthDp = 393, heightDp = 852, locale = "pt-rBR")
@Composable
fun BadgesDetailPortugueseLightPreview() {
    val state = BookclubUiState(
        session = SessionState.Authenticated(AuthUser(name = "Avery", email = "avery@example.com")),
        language = ProductLanguage.PortugueseBR,
        product = parityProduct(),
    )
    val fixture = badgeFixture("zeroEarned")
    val item = fixture.items.first { it.id == "duration_under_7_days" }
    PreviewScreen(state) { _, copy ->
        BadgeDetailSheet(item, fixture.families.first { it.family == item.family }, copy, state.language) {}
    }
}

@PreviewTest
@Preview(
    name = "badges-detail-large-text-dark",
    widthDp = 393,
    heightDp = 852,
    locale = "pt-rBR",
    fontScale = 1.5f,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
fun BadgesDetailPortugueseLargeTextDarkPreview() {
    val state = BookclubUiState(
        session = SessionState.Authenticated(AuthUser(name = "Avery", email = "avery@example.com")),
        language = ProductLanguage.PortugueseBR,
        appearance = BookclubAppearance.Dark,
        product = parityProduct(),
    )
    val fixture = badgeFixture("partialEarned")
    val item = fixture.items.first { it.id == "library_books_5" }
    PreviewScreen(state) { _, copy ->
        BadgeDetailSheet(item, fixture.families.first { it.family == item.family }, copy, state.language) {}
    }
}

@PreviewTest
@Preview(name = "badges-award-en-light", widthDp = 393, heightDp = 852, locale = "en-rUS")
@Composable
fun BadgesAwardEnglishLightPreview() {
    val state = BookclubUiState(
        session = SessionState.Authenticated(AuthUser(name = "Avery", email = "avery@example.com")),
        product = parityProduct(),
    )
    val fixture = badgeFixture("partialEarned")
    val item = fixture.items.first { it.id == "first_book_added" }
    PreviewScreen(state) { _, copy ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(BookclubSpace.containerMargin),
            contentAlignment = Alignment.Center,
        ) {
            BadgeAwardCard(
                item = item,
                familyProgress = fixture.families.firstOrNull { it.family == item.family },
                copy = copy,
                language = state.language,
                onDismiss = {},
                animateEntrance = false,
                modifier = Modifier
                    .widthIn(max = BookclubBadgeMetric.awardMaxWidth)
                    .fillMaxWidth()
                    .heightIn(max = maxHeight)
                    .verticalScroll(rememberScrollState()),
            )
        }
    }
}

@PreviewTest
@Preview(
    name = "badges-award-pt-large-text-dark",
    widthDp = 393,
    heightDp = 852,
    locale = "pt-rBR",
    fontScale = 1.5f,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
fun BadgesAwardPortugueseLargeTextDarkPreview() {
    val state = BookclubUiState(
        session = SessionState.Authenticated(AuthUser(name = "Avery", email = "avery@example.com")),
        language = ProductLanguage.PortugueseBR,
        appearance = BookclubAppearance.Dark,
        product = parityProduct(),
    )
    val fixture = badgeFixture("partialEarned")
    val item = fixture.items.first { it.id == "library_books_2" }
    PreviewScreen(state) { _, copy ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(BookclubSpace.containerMargin),
            contentAlignment = Alignment.Center,
        ) {
            BadgeAwardCard(
                item = item,
                familyProgress = fixture.families.firstOrNull { it.family == item.family },
                copy = copy,
                language = state.language,
                onDismiss = {},
                animateEntrance = false,
                modifier = Modifier
                    .widthIn(max = BookclubBadgeMetric.awardMaxWidth)
                    .fillMaxWidth()
                    .heightIn(max = maxHeight)
                    .verticalScroll(rememberScrollState()),
            )
        }
    }
}

@PreviewTest
@Preview(
    name = "badges-award-carousel-pt-large-text-dark",
    widthDp = 393,
    heightDp = 852,
    locale = "pt-rBR",
    fontScale = 1.5f,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
fun BadgesAwardCarouselPortugueseLargeTextDarkPreview() {
    val state = BookclubUiState(
        session = SessionState.Authenticated(AuthUser(name = "Avery", email = "avery@example.com")),
        language = ProductLanguage.PortugueseBR,
        appearance = BookclubAppearance.Dark,
        product = parityProduct(),
    )
    val fixture = badgeFixture("partialEarned")
    val items = fixture.items.filter { it.id in setOf("first_book_added", "library_books_2", "reading_books_2") }
    PreviewScreen(state) { _, copy ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(BookclubSpace.containerMargin),
            contentAlignment = Alignment.Center,
        ) {
            BadgeAwardCarouselCard(
                items = items,
                familyProgress = { item -> fixture.families.firstOrNull { it.family == item.family } },
                copy = copy,
                language = state.language,
                onPageShown = {},
                onDone = {},
                onViewAll = {},
                animateEntrance = false,
                modifier = Modifier
                    .widthIn(max = BookclubBadgeMetric.awardMaxWidth)
                    .fillMaxWidth()
                    .heightIn(max = maxHeight)
                    .verticalScroll(rememberScrollState()),
            )
        }
    }
}

@PreviewTest
@Preview(name = "safety-report-en-light", widthDp = 393, heightDp = 852, locale = "en-rUS")
@Preview(name = "safety-report-pt-dark", widthDp = 393, heightDp = 852, locale = "pt-rBR", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Preview(name = "safety-report-pt-large-text", widthDp = 393, heightDp = 852, locale = "pt-rBR", fontScale = 1.5f)
@Composable
fun SafetyReportPreview() {
    val configuration = LocalContext.current.resources.configuration
    val language = if (configuration.locales[0].language == "pt") ProductLanguage.PortugueseBR else ProductLanguage.EnglishUS
    val appearance = if (configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES) {
        BookclubAppearance.Dark
    } else {
        BookclubAppearance.Light
    }
    val sheet = com.bookclub.app.app.ProductSheet.SafetyReport(
        SafetyReportTarget.SharedNote(
            clubId = AFTER_HOURS_ID,
            clubBookId = "00000000-0000-4000-8000-000000000711",
            membershipId = VIEWER_MEMBERSHIP_ID,
            annotationId = "00000000-0000-4000-8000-000000000712",
        ),
        presentationId = 1L,
    )
    PreviewScreen(
        BookclubUiState(
            session = SessionState.Authenticated(AuthUser(name = "Avery", email = "avery@example.com")),
            language = language,
            appearance = appearance,
            product = ProductUiState(
                clubs = ClubsUiState(isLoadingList = false),
                sheet = sheet,
            ),
        ),
    ) { state, copy -> ClubSheet(sheet, state, copy, BookclubActions()) }
}

@PreviewTest
@Preview(name = "safety-report-error-en-light", widthDp = 393, heightDp = 852, locale = "en-rUS")
@Composable
fun SafetyReportErrorPreview() {
    val copy = ProductCopy.load(LocalContext.current)
    val language = ProductLanguage.EnglishUS
    val sheet = safetyReportSheet(
        reason = SafetyReportReason.Harassment,
        explanation = "The shared notes include threatening language.",
    )
    PreviewScreen(
        BookclubUiState(
            session = SessionState.Authenticated(AuthUser(name = "Avery", email = "avery@example.com")),
            product = ProductUiState(
                clubs = ClubsUiState(
                    isLoadingList = false,
                    safetyReportError = copy.text("safetyReportFailed", language),
                ),
                sheet = sheet,
            ),
        ),
    ) { state, loadedCopy -> ClubSheet(sheet, state, loadedCopy, BookclubActions()) }
}

@PreviewTest
@Preview(name = "safety-report-submitting-pt-dark", widthDp = 393, heightDp = 852, locale = "pt-rBR", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
fun SafetyReportSubmittingPreview() {
    val sheet = safetyReportSheet(
        reason = SafetyReportReason.Privacy,
        explanation = "This report includes private information.",
    )
    PreviewScreen(
        BookclubUiState(
            session = SessionState.Authenticated(AuthUser(name = "Avery", email = "avery@example.com")),
            language = ProductLanguage.PortugueseBR,
            appearance = BookclubAppearance.Dark,
            product = ProductUiState(
                clubs = ClubsUiState(isLoadingList = false, safetyReportIsSubmitting = true),
                sheet = sheet,
            ),
        ),
    ) { state, copy -> ClubSheet(sheet, state, copy, BookclubActions()) }
}

@PreviewTest
@Preview(name = "safety-report-sent-pt-large-text", widthDp = 393, heightDp = 852, locale = "pt-rBR", fontScale = 1.5f)
@Composable
fun SafetyReportSentPreview() {
    val sheet = safetyReportSheet()
    PreviewScreen(
        BookclubUiState(
            session = SessionState.Authenticated(AuthUser(name = "Avery", email = "avery@example.com")),
            language = ProductLanguage.PortugueseBR,
            product = ProductUiState(
                clubs = ClubsUiState(
                    isLoadingList = false,
                    safetyReportReceipt = SafetyReportReceipt(
                        reportId = "report-2026-0001",
                        status = "open",
                        submittedAt = "2026-09-06T12:00:00Z",
                        closedAt = null,
                        expiresAt = "2026-10-06T12:00:00Z",
                    ),
                ),
                sheet = sheet,
            ),
        ),
    ) { state, copy -> ClubSheet(sheet, state, copy, BookclubActions()) }
}

private fun safetyReportSheet(
    reason: SafetyReportReason? = null,
    explanation: String = "",
): com.bookclub.app.app.ProductSheet.SafetyReport =
    com.bookclub.app.app.ProductSheet.SafetyReport(
        SafetyReportTarget.SharedNote(
            clubId = AFTER_HOURS_ID,
            clubBookId = "00000000-0000-4000-8000-000000000711",
            membershipId = VIEWER_MEMBERSHIP_ID,
            annotationId = "00000000-0000-4000-8000-000000000712",
        ),
        presentationId = 1L,
        initialReason = reason,
        initialExplanation = explanation,
    )

@PreviewTest
@Preview(name = "club-restricted-en-light", widthDp = 393, heightDp = 852, locale = "en-rUS")
@Preview(name = "club-restricted-pt-dark", widthDp = 393, heightDp = 852, locale = "pt-rBR", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Preview(name = "club-restricted-pt-large-text", widthDp = 393, heightDp = 852, locale = "pt-rBR", fontScale = 1.5f)
@Composable
fun RestrictedClubDetailPreview() {
    val configuration = LocalContext.current.resources.configuration
    val language = if (configuration.locales[0].language == "pt") ProductLanguage.PortugueseBR else ProductLanguage.EnglishUS
    val appearance = if (configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES) {
        BookclubAppearance.Dark
    } else {
        BookclubAppearance.Light
    }
    PreviewApp(
        BookclubUiState(
            session = SessionState.Authenticated(AuthUser(name = "Avery", email = "avery@example.com")),
            selectedTab = AppTab.Clubs,
            detailRoute = AppRoute.Club(AFTER_HOURS_ID),
            language = language,
            appearance = appearance,
            product = restrictedClubProduct(),
        ),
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
            product = libraryAlignmentProduct(),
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
            product = libraryAlignmentProduct(),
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
@Preview(name = "club-detail-spacing-en-light", widthDp = 393, heightDp = 852, locale = "en-rUS", showSystemUi = true)
@Preview(name = "club-detail-spacing-pt-large", widthDp = 393, heightDp = 852, locale = "pt-rBR", fontScale = 1.5f, showSystemUi = true)
@Composable
fun ClubDetailSpacingPreview() {
    val product = parityProduct()
    val snapshot = product.clubs.snapshots.getValue(AFTER_HOURS_ID)
    // Missing creation time keeps the day-count fallback deterministic across recording dates.
    val stableSnapshot = snapshot.copy(club = snapshot.club.copy(createdAt = null))
    PreviewApp(
        BookclubUiState(
            session = SessionState.Authenticated(AuthUser(name = "Avery", email = "avery@example.com")),
            selectedTab = AppTab.Clubs,
            detailRoute = AppRoute.Club(AFTER_HOURS_ID),
            language = if (LocalContext.current.resources.configuration.locales[0].language == "pt") {
                ProductLanguage.PortugueseBR
            } else {
                ProductLanguage.EnglishUS
            },
            product = product.copy(clubs = product.clubs.copy(
                snapshots = product.clubs.snapshots + (AFTER_HOURS_ID to stableSnapshot),
            )),
        ),
    )
}

@PreviewTest
@Preview(name = "club-past-reads-collection-en-light", widthDp = 393, heightDp = 1400, locale = "en-rUS")
@Composable
fun ClubPastReadsCollectionEnglishLightPreview() {
    PreviewScreen(
        state = BookclubUiState(
            session = SessionState.Authenticated(AuthUser(name = "Avery", email = "avery@example.com")),
            selectedTab = AppTab.Clubs,
            detailRoute = AppRoute.Club(AFTER_HOURS_ID),
            product = pastReadsProduct(),
        ),
    ) { state, copy ->
        ClubDetailScreen(AFTER_HOURS_ID, state, copy, BookclubActions())
    }
}

@PreviewTest
@Preview(
    name = "club-past-read-picker-pt-large-text",
    widthDp = 393,
    heightDp = 1200,
    locale = "pt-rBR",
    fontScale = 1.5f,
)
@Composable
fun ClubPastReadPickerPortugueseLargeTextPreview() {
    val state = BookclubUiState(
        session = SessionState.Authenticated(AuthUser(name = "Marina Costa", email = "marina@exemplo.com")),
        language = ProductLanguage.PortugueseBR,
        selectedTab = AppTab.Clubs,
        product = pastReadPickerProduct(),
    )
    PreviewScreen(state) { current, copy ->
        ClubSheet(
            sheet = ProductSheet.ClubBookPicker(AFTER_HOURS_ID),
            state = current,
            copy = copy,
            actions = BookclubActions(),
        )
    }
}

@PreviewTest
@Preview(name = "club-book-deck-en-light", widthDp = 393, heightDp = 852, locale = "en-rUS")
@Composable
fun ClubBookDeckEnglishLightPreview() {
    val copy = ProductCopy.load(LocalContext.current)
    val books = deckBooks()
    BookclubTheme {
        BookclubPage(
            flow = BookclubPageFlow.Page,
            backdrop = PageBackdrop.None,
            topPadding = BookclubSpace.s2,
        ) {
            androidx.compose.material3.Text(
                "Book deck",
                style = BookclubThemeValues.type.headlineLarge,
                color = BookclubThemeValues.colors.onSurface,
            )
            ClubBookDeckCard(
                books = books.take(4),
                totalBookCount = 4,
                copy = copy,
                language = ProductLanguage.EnglishUS,
                onOpen = {},
            )
            ClubBookDeckCard(
                books = books,
                totalBookCount = books.size,
                copy = copy,
                language = ProductLanguage.EnglishUS,
                onOpen = {},
            )
        }
    }
}

@PreviewTest
@Preview(name = "club-shared-selected-en-light", widthDp = 393, heightDp = 852, locale = "en-rUS")
@Composable
fun ClubSharedSelectedEnglishLightPreview() {
    val fixture = sharedReadingFixture()
    SharedReadingCardPreview { copy ->
        SharedReadingSelectedBookCard(
            snapshot = fixture.snapshot,
            round = fixture.round,
            copy = copy,
            language = ProductLanguage.EnglishUS,
            onOpenDetails = {},
            onOpenSharedReading = {},
            onViewBooks = {},
        )
    }
}

@PreviewTest
@Preview(
    name = "club-shared-selected-en-dark",
    widthDp = 393,
    heightDp = 852,
    locale = "en-rUS",
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
fun ClubSharedSelectedEnglishDarkPreview() {
    val fixture = sharedReadingFixture()
    SharedReadingCardPreview(darkTheme = true) { copy ->
        BookclubSectionTitle(copy.text("clubBooksTitle", ProductLanguage.EnglishUS))
        SharedReadingSelectedBookCard(
            snapshot = fixture.snapshot,
            round = fixture.round,
            copy = copy,
            language = ProductLanguage.EnglishUS,
            onOpenDetails = {},
            onOpenSharedReading = {},
            onViewBooks = {},
        )
        BookclubSectionTitle(copy.text("clubCompetitionTitle", ProductLanguage.EnglishUS))
        BookclubSectionTitle(copy.text("clubMembersTitle", ProductLanguage.EnglishUS))
    }
}

@PreviewTest
@Preview(
    name = "club-shared-selected-pt-large-text",
    widthDp = 393,
    heightDp = 852,
    locale = "pt-rBR",
    fontScale = 1.5f,
)
@Composable
fun ClubSharedSelectedPortugueseLargeTextPreview() {
    val fixture = sharedReadingFixture()
    SharedReadingCardPreview { copy ->
        SharedReadingSelectedBookCard(
            snapshot = fixture.snapshot,
            round = fixture.round,
            copy = copy,
            language = ProductLanguage.PortugueseBR,
            onOpenDetails = {},
            onOpenSharedReading = {},
            onViewBooks = {},
        )
    }
}

@PreviewTest
@Preview(name = "club-shared-manager-en-light", widthDp = 393, heightDp = 852, locale = "en-rUS")
@Composable
fun ClubSharedManagerEnglishLightPreview() {
    SharedReadingCardPreview { copy ->
        BookclubSectionTitle(copy.text("clubBooksTitle", ProductLanguage.EnglishUS))
        SharedReadingManagerSelectionCard(
            eligibleBookCount = 4,
            isMutating = false,
            copy = copy,
            language = ProductLanguage.EnglishUS,
            onChooseManual = {},
            onChooseRandom = {},
            onStartPoll = {},
        )
    }
}

@PreviewTest
@Preview(
    name = "club-shared-poll-en-dark",
    widthDp = 393,
    heightDp = 852,
    locale = "en-rUS",
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
fun ClubSharedPollEnglishDarkPreview() {
    val fixture = sharedReadingFixture()
    SharedReadingCardPreview(darkTheme = true) { copy ->
        SharedReadingPollCard(
            poll = fixture.poll,
            books = fixture.snapshot.books,
            canManage = false,
            canVote = true,
            isMutating = false,
            copy = copy,
            language = ProductLanguage.EnglishUS,
            onChooseManual = {},
            onVote = {},
            onCancel = {},
        )
    }
}

@PreviewTest
@Preview(name = "club-shared-manual-en-light", widthDp = 393, heightDp = 852, locale = "en-rUS")
@Composable
fun ClubSharedManualEnglishLightPreview() {
    val books = sharedReadingFixture().snapshot.books
    SharedReadingCardPreview { copy ->
        SharedReadingManualPicker(books, null, copy, ProductLanguage.EnglishUS) {}
    }
}

@PreviewTest
@Preview(name = "club-shared-duration-en-light", widthDp = 393, heightDp = 852, locale = "en-rUS")
@Composable
fun ClubSharedDurationEnglishLightPreview() {
    val book = sharedReadingFixture().snapshot.books.first()
    SharedReadingCardPreview { copy ->
        Text(copy.text("sharedReadingSetPace", ProductLanguage.EnglishUS), style = BookclubThemeValues.type.headlineLarge)
        SharedReadingBookOption(book)
        SharedReadingDurationPicker(30, copy, ProductLanguage.EnglishUS) {}
    }
}

@PreviewTest
@Preview(name = "club-shared-duration-pt-large-text", widthDp = 393, heightDp = 852, locale = "pt-rBR", fontScale = 1.6f)
@Composable
fun ClubSharedDurationPortugueseLargeTextPreview() {
    SharedReadingCardPreview { copy -> SharedReadingDurationPicker(30, copy, ProductLanguage.PortugueseBR) {} }
}

@PreviewTest
@Preview(name = "club-shared-draw-en-light", widthDp = 393, heightDp = 852, locale = "en-rUS")
@Composable
fun ClubSharedDrawEnglishLightPreview() {
    val books = sharedReadingFixture().snapshot.books
    val winner = books.last()
    val plan = requireNotNull(SharedReadingDrawPlan.create(books.map(ClubBook::id), winner.id))
    SharedReadingCardPreview { copy ->
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackMd)) {
            Text(copy.text("sharedReadingDrawTitle", ProductLanguage.EnglishUS), style = BookclubThemeValues.type.headlineLarge, textAlign = TextAlign.Center)
            SharedReadingDrawStage(books, plan, { plan.landingIndex.toFloat() }, revealed = true)
            Text(copy.text("sharedReadingDrawWinner", ProductLanguage.EnglishUS), style = BookclubThemeValues.type.headlineMedium, textAlign = TextAlign.Center)
            Text(winner.book.title, style = BookclubThemeValues.type.headlineSmall, color = BookclubThemeValues.colors.primary)
            Text(winner.book.authorLine, style = BookclubThemeValues.type.bodyMedium, color = BookclubThemeValues.colors.onSurfaceVariant)
            BookclubButton(copy.text("sharedReadingUseBook", ProductLanguage.EnglishUS), onClick = {})
            BookclubButton(copy.text("sharedReadingReroll", ProductLanguage.EnglishUS), variant = BookclubButtonVariant.Text, onClick = {})
        }
    }
}

@PreviewTest
@Preview(name = "club-shared-poll-setup-en-light", widthDp = 393, heightDp = 852, locale = "en-rUS")
@Composable
fun ClubSharedPollSetupEnglishLightPreview() {
    val books = sharedReadingFixture().snapshot.books
    SharedReadingCardPreview { copy ->
        SharedReadingPollSetupContent(books, copy, ProductLanguage.EnglishUS)
        BookclubButton(copy.text("sharedReadingPollOpenAction", ProductLanguage.EnglishUS), onClick = {})
    }
}

@PreviewTest
@Preview(name = "club-shared-waiting-en-light", widthDp = 393, heightDp = 852, locale = "en-rUS")
@Composable
fun ClubSharedWaitingEnglishLightPreview() {
    SharedReadingCardPreview { copy ->
        SharedReadingWaitingCard(
            copy = copy,
            language = ProductLanguage.EnglishUS,
            allowsMotion = false,
        )
    }
}

@PreviewTest
@Preview(name = "club-vault-pending-en-light", widthDp = 393, heightDp = 1200, locale = "en-rUS")
@Composable
fun ClubVaultPendingEnglishLightPreview() {
    PreviewScreen(
        BookclubUiState(
            session = SessionState.Authenticated(AuthUser(name = "Avery", email = "avery@example.com")),
            selectedTab = AppTab.Clubs,
            detailRoute = AppRoute.ClubBook(AFTER_HOURS_ID, "00000000-0000-4000-8000-000000000501"),
            product = clubVaultActionProduct(ClubVaultAction.Pending),
        ),
    ) { state, copy ->
        ClubVaultScreen(AFTER_HOURS_ID, "00000000-0000-4000-8000-000000000501", state, copy, BookclubActions())
    }
}

@PreviewTest
@Preview(name = "club-vault-unowned-en-light", widthDp = 393, heightDp = 852, locale = "en-rUS")
@Composable
fun ClubVaultUnownedEnglishLightPreview() {
    PreviewScreen(
        BookclubUiState(
            session = SessionState.Authenticated(AuthUser(name = "Avery", email = "avery@example.com")),
            selectedTab = AppTab.Clubs,
            detailRoute = AppRoute.ClubBook(AFTER_HOURS_ID, "00000000-0000-4000-8000-000000000501"),
            product = clubVaultActionProduct(ClubVaultAction.Unowned),
        ),
    ) { state, copy ->
        ClubVaultScreen(AFTER_HOURS_ID, "00000000-0000-4000-8000-000000000501", state, copy, BookclubActions())
    }
}

@PreviewTest
@Preview(
    name = "club-vault-owned-pt-large-text",
    widthDp = 393,
    heightDp = 852,
    locale = "pt-rBR",
    fontScale = 1.5f,
)
@Composable
fun ClubVaultOwnedPortugueseLargeTextPreview() {
    PreviewScreen(
        BookclubUiState(
            session = SessionState.Authenticated(AuthUser(name = "Marina Costa", email = "marina@exemplo.com")),
            language = ProductLanguage.PortugueseBR,
            selectedTab = AppTab.Clubs,
            detailRoute = AppRoute.ClubBook(AFTER_HOURS_ID, "00000000-0000-4000-8000-000000000501"),
            product = clubVaultActionProduct(ClubVaultAction.Owned),
        ),
    ) { state, copy ->
        ClubVaultScreen(AFTER_HOURS_ID, "00000000-0000-4000-8000-000000000501", state, copy, BookclubActions())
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
@Preview(
    name = "home-long-name-accessibility-en-light",
    widthDp = 393,
    heightDp = 852,
    locale = "en-rUS",
    fontScale = 1.5f,
)
@Composable
fun HomeLongNameAccessibilityEnglishLightPreview() {
    PreviewScreen(
        state = BookclubUiState(
            session = SessionState.Authenticated(
                AuthUser(
                    name = "Alexandria Beatrice Montgomery-Silva",
                    email = "alexandria.beatrice.montgomery-silva@example.com",
                ),
            ),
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
@Preview(name = "home-multi-card-en-light", widthDp = 393, heightDp = 1500, locale = "en-rUS")
@Composable
fun HomeMultiCardEnglishLightPreview() {
    PreviewScreen(
        state = BookclubUiState(
            session = SessionState.Authenticated(AuthUser(name = "Avery", email = "avery@example.com")),
            selectedTab = AppTab.Home,
            product = homeCarouselProduct(),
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
@Preview(
    name = "home-multi-card-pt-large-text-dark",
    widthDp = 393,
    heightDp = 1800,
    locale = "pt-rBR",
    fontScale = 1.5f,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
fun HomeMultiCardPortugueseLargeTextDarkPreview() {
    PreviewScreen(
        state = BookclubUiState(
            session = SessionState.Authenticated(AuthUser(name = "Avery", email = "avery@example.com")),
            language = ProductLanguage.PortugueseBR,
            appearance = BookclubAppearance.Dark,
            selectedTab = AppTab.Home,
            product = homeCarouselProduct(),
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
@Preview(name = "club-vault-reactions-en-light", widthDp = 393, heightDp = 1600, locale = "en-rUS")
@Composable
fun ClubVaultReactionsEnglishLightPreview() {
    PreviewScreen(
        state = BookclubUiState(
            session = SessionState.Authenticated(AuthUser(name = "Avery", email = "avery@example.com")),
            selectedTab = AppTab.Clubs,
            detailRoute = AppRoute.ClubBook(AFTER_HOURS_ID, "00000000-0000-4000-8000-000000000501"),
            product = clubVaultActionProduct(ClubVaultAction.Owned),
        ),
    ) { state, copy ->
        ClubVaultScreen(AFTER_HOURS_ID, "00000000-0000-4000-8000-000000000501", state, copy, BookclubActions())
    }
}

@PreviewTest
@Preview(name = "reactions-yours-en-light", widthDp = 393, heightDp = 1200, locale = "en-rUS")
@Composable
fun ReactionsYoursEnglishLightPreview() {
    val userBookId = READING_USER_BOOK_ID
    PreviewScreen(
        state = BookclubUiState(
            session = SessionState.Authenticated(AuthUser(name = "Avery", email = "avery@example.com")),
            selectedTab = AppTab.Library,
            detailRoute = AppRoute.Reactions(
                com.bookclub.app.core.product.ReactionsRoute(
                    userBookId = userBookId,
                    initialScope = com.bookclub.app.core.product.ReactionsScope.Yours,
                ),
            ),
            product = reactionsProduct(),
        ),
    ) { state, copy -> ReactionsScreen((state.detailRoute as AppRoute.Reactions).route, state, copy, BookclubActions()) }
}

@PreviewTest
@Preview(name = "reactions-club-en-light", widthDp = 393, heightDp = 1200, locale = "en-rUS")
@Composable
fun ReactionsClubEnglishLightPreview() {
    val clubBookId = "00000000-0000-4000-8000-000000000501"
    PreviewScreen(
        state = BookclubUiState(
            session = SessionState.Authenticated(AuthUser(name = "Avery", email = "avery@example.com")),
            selectedTab = AppTab.Clubs,
            detailRoute = AppRoute.Reactions(
                com.bookclub.app.core.product.ReactionsRoute(
                    userBookId = READING_USER_BOOK_ID,
                    clubId = AFTER_HOURS_ID,
                    clubBookId = clubBookId,
                    initialScope = com.bookclub.app.core.product.ReactionsScope.Club,
                ),
            ),
            product = reactionsProduct(),
        ),
    ) { state, copy -> ReactionsScreen((state.detailRoute as AppRoute.Reactions).route, state, copy, BookclubActions()) }
}

@PreviewTest
@Preview(name = "reactions-club-typed-expanded-en-light", widthDp = 393, heightDp = 1600, locale = "en-rUS")
@Composable
fun ReactionsClubTypedExpandedEnglishLightPreview() {
    val clubBookId = "00000000-0000-4000-8000-000000000501"
    val clubKey = "$AFTER_HOURS_ID:$clubBookId"
    val typed = listOf(
        APIClubBookPageReaction(
            reactionId = "00000000-0000-4000-8000-000000000611",
            author = APIPageReactionAuthor(
                membershipId = VIEWER_MEMBERSHIP_ID,
                profile = APIPageReactionProfile("reader-1", "Avery"),
            ),
            bookPage = 42,
            content = PageReactionContent.Text("This sentence felt like a memory I had forgotten."),
            createdAt = "2026-09-08T12:00:00Z",
            updatedAt = "2026-09-08T12:00:00Z",
            visibility = PageReactionVisibility.AllClubs,
            contentRestricted = false,
            profileRestricted = false,
        ),
        APIClubBookPageReaction(
            reactionId = "00000000-0000-4000-8000-000000000612",
            author = APIPageReactionAuthor(
                membershipId = "00000000-0000-4000-8000-000000000402",
                profile = APIPageReactionProfile("reader-2", "Jo Rivera"),
            ),
            bookPage = 42,
            content = PageReactionContent.Text("I read this scene twice. I still cannot decide whether she was right."),
            createdAt = "2026-09-09T12:00:00Z",
            updatedAt = "2026-09-09T12:00:00Z",
            visibility = PageReactionVisibility.AllClubs,
            contentRestricted = false,
            profileRestricted = false,
        ),
    )
    PreviewScreen(
        state = BookclubUiState(
            session = SessionState.Authenticated(AuthUser(name = "Avery", email = "avery@example.com")),
            selectedTab = AppTab.Clubs,
            detailRoute = AppRoute.Reactions(
                com.bookclub.app.core.product.ReactionsRoute(
                    userBookId = READING_USER_BOOK_ID,
                    clubId = AFTER_HOURS_ID,
                    clubBookId = clubBookId,
                    initialScope = com.bookclub.app.core.product.ReactionsScope.Club,
                ),
            ),
            product = reactionsProduct(),
            reactions = ReactionsUiState(clubRows = mapOf(clubKey to typed)),
        ),
    ) { state, copy ->
        ReactionsScreen(
            (state.detailRoute as AppRoute.Reactions).route,
            state,
            copy,
            BookclubActions(),
            initialExpandedSectionIds = setOf("42-single"),
        )
    }
}

@PreviewTest
@Preview(name = "reactions-yours-narrow-en-light", widthDp = 320, heightDp = 1400, locale = "en-rUS")
@Composable
fun ReactionsYoursNarrowEnglishLightPreview() {
    val userBookId = READING_USER_BOOK_ID
    PreviewScreen(
        state = BookclubUiState(
            session = SessionState.Authenticated(AuthUser(name = "Avery", email = "avery@example.com")),
            selectedTab = AppTab.Library,
            detailRoute = AppRoute.Reactions(
                com.bookclub.app.core.product.ReactionsRoute(
                    userBookId = userBookId,
                    initialScope = com.bookclub.app.core.product.ReactionsScope.Yours,
                ),
            ),
            product = reactionsProduct(),
        ),
    ) { state, copy -> ReactionsScreen((state.detailRoute as AppRoute.Reactions).route, state, copy, BookclubActions()) }
}

@PreviewTest
@Preview(name = "reactions-club-narrow-en-light", widthDp = 320, heightDp = 1400, locale = "en-rUS")
@Composable
fun ReactionsClubNarrowEnglishLightPreview() {
    val clubBookId = "00000000-0000-4000-8000-000000000501"
    PreviewScreen(
        state = BookclubUiState(
            session = SessionState.Authenticated(AuthUser(name = "Avery", email = "avery@example.com")),
            selectedTab = AppTab.Clubs,
            detailRoute = AppRoute.Reactions(
                com.bookclub.app.core.product.ReactionsRoute(
                    userBookId = READING_USER_BOOK_ID,
                    clubId = AFTER_HOURS_ID,
                    clubBookId = clubBookId,
                    initialScope = com.bookclub.app.core.product.ReactionsScope.Club,
                ),
            ),
            product = reactionsProduct(),
        ),
    ) { state, copy -> ReactionsScreen((state.detailRoute as AppRoute.Reactions).route, state, copy, BookclubActions()) }
}

@PreviewTest
@Preview(
    name = "reactions-yours-accessibility-en-light",
    widthDp = 393,
    heightDp = 1600,
    locale = "en-rUS",
    fontScale = 1.5f,
)
@Composable
fun ReactionsYoursAccessibilityEnglishLightPreview() {
    val userBookId = READING_USER_BOOK_ID
    PreviewScreen(
        state = BookclubUiState(
            session = SessionState.Authenticated(AuthUser(name = "Avery", email = "avery@example.com")),
            selectedTab = AppTab.Library,
            detailRoute = AppRoute.Reactions(
                com.bookclub.app.core.product.ReactionsRoute(
                    userBookId = userBookId,
                    initialScope = com.bookclub.app.core.product.ReactionsScope.Yours,
                ),
            ),
            product = reactionsProduct(),
        ),
    ) { state, copy -> ReactionsScreen((state.detailRoute as AppRoute.Reactions).route, state, copy, BookclubActions()) }
}

@PreviewTest
@Preview(
    name = "reactions-club-accessibility-en-light",
    widthDp = 393,
    heightDp = 1600,
    locale = "en-rUS",
    fontScale = 1.5f,
)
@Composable
fun ReactionsClubAccessibilityEnglishLightPreview() {
    val clubBookId = "00000000-0000-4000-8000-000000000501"
    PreviewScreen(
        state = BookclubUiState(
            session = SessionState.Authenticated(AuthUser(name = "Avery", email = "avery@example.com")),
            selectedTab = AppTab.Clubs,
            detailRoute = AppRoute.Reactions(
                com.bookclub.app.core.product.ReactionsRoute(
                    userBookId = READING_USER_BOOK_ID,
                    clubId = AFTER_HOURS_ID,
                    clubBookId = clubBookId,
                    initialScope = com.bookclub.app.core.product.ReactionsScope.Club,
                ),
            ),
            product = reactionsProduct(),
        ),
    ) { state, copy -> ReactionsScreen((state.detailRoute as AppRoute.Reactions).route, state, copy, BookclubActions()) }
}

@PreviewTest
@Preview(
    name = "reactions-yours-dark",
    widthDp = 393,
    heightDp = 1200,
    locale = "en-rUS",
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
fun ReactionsYoursEnglishDarkPreview() {
    val userBookId = READING_USER_BOOK_ID
    PreviewScreen(
        state = BookclubUiState(
            session = SessionState.Authenticated(AuthUser(name = "Avery", email = "avery@example.com")),
            selectedTab = AppTab.Library,
            appearance = BookclubAppearance.Dark,
            detailRoute = AppRoute.Reactions(
                com.bookclub.app.core.product.ReactionsRoute(
                    userBookId = userBookId,
                    initialScope = com.bookclub.app.core.product.ReactionsScope.Yours,
                ),
            ),
            product = reactionsProduct(),
        ),
    ) { state, copy -> ReactionsScreen((state.detailRoute as AppRoute.Reactions).route, state, copy, BookclubActions()) }
}

@PreviewTest
@Preview(name = "reactions-composer-en-light", widthDp = 393, heightDp = 1200, locale = "en-rUS")
@Preview(name = "reactions-composer-narrow-en-light", widthDp = 320, heightDp = 1400, locale = "en-rUS")
@Preview(
    name = "reactions-composer-large-text-en-light",
    widthDp = 393,
    heightDp = 1600,
    locale = "en-rUS",
    fontScale = 1.5f,
)
@Composable
fun ReactionsComposerEnglishLightPreview() {
    val product = reactionsProduct()
    val entry = product.library.entries.first { it.id == READING_USER_BOOK_ID }
    PreviewScreen(
        state = BookclubUiState(
            session = SessionState.Authenticated(AuthUser(name = "Avery", email = "avery@example.com")),
            selectedTab = AppTab.Library,
            product = product,
        ),
    ) { state, copy ->
        PageReactionComposerDialog(
            pageCount = entry.pageCount,
            audienceOptions = emptyList(),
            audienceOptionsLoading = false,
            audienceOptionsLoaded = true,
            audienceOptionsError = null,
            onRetryAudience = {},
            isSaving = false,
            errorMessage = null,
            copy = copy,
            language = state.language,
            onDismiss = {},
            onPublish = { _, _, _, _ -> },
            seed = PageReactionComposerSeed(step = PageReactionComposerStep.Compose),
            enableMediaPickers = false,
        )
    }
}

@PreviewTest
@Preview(name = "reactions-composer-audience-en-light", widthDp = 393, heightDp = 1200, locale = "en-rUS")
@Composable
fun ReactionsComposerAudienceEnglishLightPreview() {
    val product = reactionsProduct()
    val entry = product.library.entries.first { it.id == READING_USER_BOOK_ID }
    val options = reactionComposerAudienceOptions(product, entry.book)
    PreviewScreen(
        state = BookclubUiState(
            session = SessionState.Authenticated(AuthUser(name = "Avery", email = "avery@example.com")),
            selectedTab = AppTab.Library,
            product = product,
        ),
    ) { state, copy ->
        PageReactionComposerDialog(
            pageCount = entry.pageCount,
            audienceOptions = options.take(1),
            audienceOptionsLoading = false,
            audienceOptionsLoaded = true,
            audienceOptionsError = null,
            onRetryAudience = {},
            isSaving = false,
            errorMessage = null,
            copy = copy,
            language = state.language,
            onDismiss = {},
            onPublish = { _, _, _, _ -> },
            seed = PageReactionComposerSeed(
                audience = PageReactionComposerAudience.Personalized,
                step = PageReactionComposerStep.Audience,
            ),
            enableMediaPickers = false,
        )
    }
}

@PreviewTest
@Preview(name = "reactions-composer-pages-en-light", widthDp = 393, heightDp = 1200, locale = "en-rUS")
@Composable
fun ReactionsComposerPagesEnglishLightPreview() {
    val product = reactionsProduct()
    val entry = product.library.entries.first { it.id == READING_USER_BOOK_ID }
    PreviewScreen(
        state = BookclubUiState(
            session = SessionState.Authenticated(AuthUser(name = "Avery", email = "avery@example.com")),
            selectedTab = AppTab.Library,
            product = product,
        ),
    ) { state, copy ->
        PageReactionComposerDialog(
            pageCount = entry.pageCount,
            audienceOptions = emptyList(),
            audienceOptionsLoading = false,
            audienceOptionsLoaded = true,
            audienceOptionsError = null,
            onRetryAudience = {},
            isSaving = false,
            errorMessage = null,
            copy = copy,
            language = state.language,
            onDismiss = {},
            onPublish = { _, _, _, _ -> },
            seed = PageReactionComposerSeed(step = PageReactionComposerStep.Pages),
            enableMediaPickers = false,
        )
    }
}

@PreviewTest
@Preview(name = "reactions-composer-media-review-en-light", widthDp = 393, heightDp = 1400, locale = "en-rUS")
@Composable
fun ReactionsComposerMediaReviewEnglishLightPreview() {
    val product = reactionsProduct()
    val entry = product.library.entries.first { it.id == READING_USER_BOOK_ID }
    PreviewScreen(
        state = BookclubUiState(
            session = SessionState.Authenticated(AuthUser(name = "Avery", email = "avery@example.com")),
            selectedTab = AppTab.Library,
            product = product,
        ),
    ) { state, copy ->
        PageReactionComposerDialog(
            pageCount = entry.pageCount,
            audienceOptions = emptyList(),
            audienceOptionsLoading = false,
            audienceOptionsLoaded = true,
            audienceOptionsError = null,
            onRetryAudience = {},
            isSaving = false,
            errorMessage = null,
            copy = copy,
            language = state.language,
            onDismiss = {},
            onPublish = { _, _, _, _ -> },
            seed = PageReactionComposerSeed(
                step = PageReactionComposerStep.Review,
                audience = PageReactionComposerAudience.Everyone,
                startPage = "12",
                text = "A quiet turn in the chapter.",
                altText = "A highlighted page beside a cup of tea",
                mediaBytes = reactionComposerPreviewImageBytes,
                mediaMimeType = "image/png",
            ),
            enableMediaPickers = false,
        )
    }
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
@Preview(
    name = "account-long-name-accessibility-en-light",
    widthDp = 393,
    heightDp = 852,
    locale = "en-rUS",
    fontScale = 1.5f,
)
@Composable
fun AccountLongNameAccessibilityEnglishLightPreview() {
    PreviewScreen(
        state = BookclubUiState(
            session = SessionState.Authenticated(
                AuthUser(
                    name = "Alexandria Beatrice Montgomery-Silva",
                    email = "alexandria.beatrice.montgomery-silva@example.com",
                    emailVerified = true,
                ),
            ),
            selectedTab = AppTab.Account,
            product = parityProduct(),
        ),
    ) { state, copy ->
        AccountScreen(
            state,
            (state.session as SessionState.Authenticated).user,
            copy,
            BookclubActions(),
        )
    }
}

@PreviewTest
@Preview(name = "club-create-pt-light", widthDp = 393, heightDp = 852, locale = "pt-rBR")
@Composable
fun ClubCreatePortugueseLightPreview() {
    PreviewScreen(BookclubUiState(language = ProductLanguage.PortugueseBR)) { state, copy ->
        CreateClubScreen(state, copy, BookclubActions())
    }
}

@PreviewTest
@Preview(name = "club-create-rules-pt-light", widthDp = 393, heightDp = 1600, locale = "pt-rBR")
@Composable
fun ClubCreateRulesPortugueseLightPreview() {
    PreviewScreen(BookclubUiState(language = ProductLanguage.PortugueseBR)) { state, copy ->
        CreateClubScreen(state, copy, BookclubActions())
    }
}

@PreviewTest
@Preview(
    name = "club-create-rules-pt-large-text-dark",
    widthDp = 393,
    heightDp = 2200,
    locale = "pt-rBR",
    fontScale = 1.5f,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
fun ClubCreateRulesPortugueseLargeTextDarkPreview() {
    PreviewScreen(
        BookclubUiState(
            language = ProductLanguage.PortugueseBR,
            appearance = BookclubAppearance.Dark,
        )
    ) { state, copy ->
        CreateClubScreen(state, copy, BookclubActions())
    }
}

@PreviewTest
@Preview(name = "club-rules-info-pt-light", widthDp = 393, heightDp = 2200, locale = "pt-rBR")
@Composable
fun ClubRulesInfoPortugueseLightPreview() {
    PreviewScreen(BookclubUiState(language = ProductLanguage.PortugueseBR)) { state, copy ->
        ClubRulesInfoSheet(state.language, copy, BookclubActions())
    }
}

@PreviewTest
@Preview(name = "personal-book-finished-pt-light", widthDp = 393, heightDp = 852, locale = "pt-rBR")
@Composable
fun PersonalBookFinishedPortugueseLightPreview() {
    PreviewScreen(
        BookclubUiState(language = ProductLanguage.PortugueseBR, product = parityProduct()),
    ) { state, copy ->
        PersonalBookScreen("00000000-0000-4000-8000-000000000104", state, copy, BookclubActions())
    }
}

@PreviewTest
@Preview(name = "reading-feedback-en-light", widthDp = 393, heightDp = 852, locale = "en-rUS")
@Composable
fun ReadingFeedbackEnglishLightPreview() {
    PreviewScreen(BookclubUiState()) { state, copy -> ReadingFeedbackCatalog(state, copy) }
}

@PreviewTest
@Preview(
    name = "reading-feedback-pt-large-text",
    widthDp = 393,
    heightDp = 852,
    locale = "pt-rBR",
    fontScale = 1.5f,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
fun ReadingFeedbackPortugueseLargeTextPreview() {
    PreviewScreen(
        BookclubUiState(language = ProductLanguage.PortugueseBR, appearance = BookclubAppearance.Dark),
    ) { state, copy -> ReadingFeedbackCatalog(state, copy) }
}

@Composable
private fun ReadingFeedbackCatalog(state: BookclubUiState, copy: ProductCopy) {
    BookclubPage(
        flow = BookclubPageFlow.Page,
        backdrop = PageBackdrop.None,
        topPadding = BookclubSpace.s2,
    ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm, Alignment.CenterHorizontally),
        ) {
            listOf(12, 38, 64, 92).forEach { page ->
                BookclubProgressDial(fraction = page / 100f, text = page.toString())
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            Column(Modifier.widthIn(max = BookclubCompletion.cardWidth)) {
                BookclubFinishCard(
                    title = copy.text("bookCelebrationTitle", state.language),
                    body = copy.text("bookCelebrationBody", state.language),
                    doneLabel = copy.text("bookCelebrationDone", state.language),
                    onDismiss = {},
                )
            }
        }
        Snackbar { Text(copy.text("bookNoteDeleted", state.language)) }
        Snackbar { Text(copy.text("bookNoteDeleteFailed", state.language)) }
    }
}

@PreviewTest
@Preview(name = "component-contracts-en-light", widthDp = 393, heightDp = 852)
@Composable
fun ComponentContractsEnglishLightPreview() {
    BookclubTheme {
        BookclubPage(
            flow = BookclubPageFlow.Page,
            backdrop = PageBackdrop.None,
            topPadding = BookclubSpace.s2,
        ) {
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

@PreviewTest
@Preview(name = "app-icon-picker-en-light", widthDp = 393, heightDp = 600)
@Composable
fun AppIconPickerEnglishLightPreview() {
    BookclubTheme {
        BookclubPage(
            flow = BookclubPageFlow.Page,
            backdrop = PageBackdrop.None,
            topPadding = BookclubSpace.s2,
        ) {
            BookclubSettingsGroup("Preferences") {
                BookclubAppIconPicker(
                    title = "App icon",
                    items = listOf(
                        BookclubAppIconPickerItem(
                            BookclubAppIcon.NooklingA1.id,
                            "Original",
                            R.drawable.app_icon_preview_a1,
                        ),
                        BookclubAppIconPickerItem(
                            BookclubAppIcon.NooklingA2.id,
                            "Spark",
                            R.drawable.app_icon_preview_a2,
                        ),
                        BookclubAppIconPickerItem(
                            BookclubAppIcon.NooklingA3.id,
                            "Tide",
                            R.drawable.app_icon_preview_a3,
                        ),
                        BookclubAppIconPickerItem(
                            BookclubAppIcon.NooklingA4.id,
                            "Garden",
                            R.drawable.app_icon_preview_a4,
                        ),
                        BookclubAppIconPickerItem(
                            BookclubAppIcon.NooklingA5.id,
                            "Cozy",
                            R.drawable.app_icon_preview_a5,
                        ),
                        BookclubAppIconPickerItem(
                            BookclubAppIcon.NooklingA6.id,
                            "Night",
                            R.drawable.app_icon_preview_a6,
                        ),
                    ),
                    selectedId = BookclubAppIcon.NooklingA4.id,
                    onSelect = {},
                )
            }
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

@Composable
private fun SharedReadingCardPreview(
    darkTheme: Boolean = false,
    backdrop: PageBackdrop = PageBackdrop.None,
    topPadding: Dp = BookclubSpace.s2,
    content: @Composable (ProductCopy) -> Unit,
) {
    val copy = ProductCopy.load(LocalContext.current)
    BookclubTheme(darkTheme = darkTheme) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = BookclubThemeValues.colors.surface,
            contentColor = BookclubThemeValues.colors.onSurface,
        ) {
            BookclubPage(
                flow = BookclubPageFlow.Page,
                backdrop = backdrop,
                topPadding = topPadding,
            ) {
                content(copy)
            }
        }
    }
}

private const val READING_USER_BOOK_ID = "00000000-0000-4000-8000-000000000101"
private const val VIEWER_MEMBERSHIP_ID = "00000000-0000-4000-8000-000000000401"
private const val AFTER_HOURS_ID = "00000000-0000-4000-8000-000000000201"
private const val SUNDAY_MARGINS_ID = "00000000-0000-4000-8000-000000000202"

private val reactionComposerPreviewImageBytes = byteArrayOf(
    0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A,
    0x00, 0x00, 0x00, 0x0D, 0x49, 0x48, 0x44, 0x52,
    0x00, 0x00, 0x00, 0x01, 0x00, 0x00, 0x00, 0x01,
    0x08, 0x06, 0x00, 0x00, 0x00, 0x1F, 0x15, 0xC4.toByte(), 0x89.toByte(),
    0x00, 0x00, 0x00, 0x0D, 0x49, 0x44, 0x41, 0x54,
    0x78, 0x9C.toByte(), 0x63, 0xF8.toByte(), 0xCF.toByte(), 0xC0.toByte(), 0xF0.toByte(), 0x1F,
    0x00, 0x05, 0x00, 0x01, 0xFF.toByte(), 0x89.toByte(), 0x99.toByte(), 0x3D,
    0x1D, 0x00, 0x00, 0x00, 0x00, 0x49, 0x45, 0x4E, 0x44,
    0xAE.toByte(), 0x42, 0x60, 0x82.toByte(),
)

private fun reactionComposerClubSummaries(product: ProductUiState): List<ClubSummary> =
    product.clubs.snapshots.values.map { snapshot ->
        ClubSummary(
            club = snapshot.club,
            memberCount = snapshot.memberships.size,
            bookCount = snapshot.books.size,
        )
    }

private fun reactionComposerAudienceOptions(
    product: ProductUiState,
    personalBook: CatalogBook,
): List<ClubBookAudienceOption> = product.clubs.snapshots.values.mapNotNull { snapshot ->
    val clubBook = snapshot.books.firstOrNull { candidate ->
        candidate.state == "available" &&
            candidate.book.source.equals(personalBook.source, ignoreCase = true) &&
            (candidate.book.id == personalBook.id || (
                !candidate.book.externalId.isNullOrBlank() &&
                    candidate.book.externalId == personalBook.externalId
                ))
    } ?: return@mapNotNull null
    ClubBookAudienceOption(
        clubId = snapshot.club.id,
        clubName = snapshot.club.name,
        clubBookId = clubBook.id,
        bookId = clubBook.book.id,
    )
}.sortedBy { it.clubName.lowercase() }

private data class BadgeFixtureSpec(
    val id: String,
    val family: BadgeFamily,
    val threshold: Long? = null,
)

private fun badgeFixture(responseName: String): BadgesUiState {
    val specs = listOf(
        BadgeFixtureSpec("first_book_added", BadgeFamily.FirstEvents),
        BadgeFixtureSpec("first_club_created", BadgeFamily.FirstEvents),
        BadgeFixtureSpec("first_club_joined", BadgeFamily.FirstEvents),
        BadgeFixtureSpec("first_book_completed", BadgeFamily.FirstEvents),
        BadgeFixtureSpec("first_club_book_completed", BadgeFamily.FirstEvents),
        BadgeFixtureSpec("library_books_2", BadgeFamily.LibraryMilestones, 2),
        BadgeFixtureSpec("library_books_5", BadgeFamily.LibraryMilestones, 5),
        BadgeFixtureSpec("library_books_10", BadgeFamily.LibraryMilestones, 10),
        BadgeFixtureSpec("library_books_15", BadgeFamily.LibraryMilestones, 15),
        BadgeFixtureSpec("library_books_25", BadgeFamily.LibraryMilestones, 25),
        BadgeFixtureSpec("library_books_50", BadgeFamily.LibraryMilestones, 50),
        BadgeFixtureSpec("library_books_100", BadgeFamily.LibraryMilestones, 100),
        BadgeFixtureSpec("library_books_150", BadgeFamily.LibraryMilestones, 150),
        BadgeFixtureSpec("library_books_200", BadgeFamily.LibraryMilestones, 200),
        BadgeFixtureSpec("library_books_250", BadgeFamily.LibraryMilestones, 250),
        BadgeFixtureSpec("library_books_500", BadgeFamily.LibraryMilestones, 500),
        BadgeFixtureSpec("library_books_1000", BadgeFamily.LibraryMilestones, 1000),
        BadgeFixtureSpec("reading_books_2", BadgeFamily.ReadingMilestones, 2),
        BadgeFixtureSpec("reading_books_5", BadgeFamily.ReadingMilestones, 5),
        BadgeFixtureSpec("reading_books_10", BadgeFamily.ReadingMilestones, 10),
        BadgeFixtureSpec("reading_books_15", BadgeFamily.ReadingMilestones, 15),
        BadgeFixtureSpec("reading_books_25", BadgeFamily.ReadingMilestones, 25),
        BadgeFixtureSpec("reading_books_50", BadgeFamily.ReadingMilestones, 50),
        BadgeFixtureSpec("reading_books_100", BadgeFamily.ReadingMilestones, 100),
        BadgeFixtureSpec("reading_books_150", BadgeFamily.ReadingMilestones, 150),
        BadgeFixtureSpec("reading_books_200", BadgeFamily.ReadingMilestones, 200),
        BadgeFixtureSpec("reading_books_250", BadgeFamily.ReadingMilestones, 250),
        BadgeFixtureSpec("reading_books_500", BadgeFamily.ReadingMilestones, 500),
        BadgeFixtureSpec("reading_books_1000", BadgeFamily.ReadingMilestones, 1000),
        BadgeFixtureSpec("duration_under_1_day", BadgeFamily.Duration),
        BadgeFixtureSpec("duration_under_2_days", BadgeFamily.Duration),
        BadgeFixtureSpec("duration_under_7_days", BadgeFamily.Duration),
        BadgeFixtureSpec("duration_under_30_days", BadgeFamily.Duration),
        BadgeFixtureSpec("duration_over_100_through_200_days", BadgeFamily.Duration),
        BadgeFixtureSpec("duration_over_200_through_365_days", BadgeFamily.Duration),
        BadgeFixtureSpec("duration_over_365_days", BadgeFamily.Duration),
    )
    val earned = if (responseName == "partialEarned") {
        mapOf(
            "first_book_added" to "2026-08-30T09:00:00Z",
            "first_club_created" to "2026-08-30T09:00:00Z",
            "library_books_2" to "2026-08-31T09:00:00Z",
            "reading_books_2" to "2026-08-29T09:00:00Z",
        )
    } else {
        emptyMap()
    }
    val items = specs.map { spec ->
        BadgeDefinition(
            id = spec.id,
            family = spec.family,
            title = spec.id,
            description = "",
            threshold = spec.threshold,
            earnedAt = earned[spec.id],
            seenAt = null,
        )
    }
    val families = if (responseName == "partialEarned") {
        listOf(
            BadgeFamilyProgress(BadgeFamily.FirstEvents, 2, null, null),
            BadgeFamilyProgress(BadgeFamily.LibraryMilestones, 2, 5, "library_books_5"),
            BadgeFamilyProgress(BadgeFamily.ReadingMilestones, 2, 5, "reading_books_5"),
            BadgeFamilyProgress(BadgeFamily.Duration, null, null, null),
        )
    } else {
        listOf(
            BadgeFamilyProgress(BadgeFamily.FirstEvents, 0, null, null),
            BadgeFamilyProgress(BadgeFamily.LibraryMilestones, 0, 2, "library_books_2"),
            BadgeFamilyProgress(BadgeFamily.ReadingMilestones, 0, 2, "reading_books_2"),
            BadgeFamilyProgress(BadgeFamily.Duration, null, null, null),
        )
    }
    return BadgesUiState(items = items, families = families, state = BadgesLoadState.Loaded)
}

private data class SharedReadingFixture(
    val snapshot: ClubSnapshot,
    val round: SharedReadingRound,
    val poll: SharedReadingPoll,
)

private enum class ClubVaultAction {
    Pending,
    Unowned,
    Owned,
}

private fun reactionsProduct(): ProductUiState {
    val product = parityProduct()
    val userBookId = READING_USER_BOOK_ID
    val clubBookId = "00000000-0000-4000-8000-000000000501"
    val entry = product.library.entries.first { it.id == userBookId }
    val annotations = listOf(
        UserBookAnnotation(
            annotationId = "00000000-0000-4000-8000-000000000601",
            ownerUserBookId = userBookId,
            text = "I underlined this twice.",
            reaction = "moved",
            visibility = "all_clubs",
            page = 0,
            totalPagesSnapshot = 300,
            createdAt = "2026-09-01T12:00:00Z",
            updatedAt = "2026-09-01T12:00:00Z",
        ),
        UserBookAnnotation(
            annotationId = "00000000-0000-4000-8000-000000000602",
            ownerUserBookId = userBookId,
            text = "The turn at the end surprised me.",
            reaction = "surprised",
            visibility = "private",
            page = 300,
            totalPagesSnapshot = 300,
            createdAt = "2026-09-03T12:00:00Z",
            updatedAt = "2026-09-03T12:00:00Z",
        ),
        UserBookAnnotation(
            annotationId = "00000000-0000-4000-8000-000000000603",
            ownerUserBookId = userBookId,
            reaction = "excited",
            visibility = "private",
            page = 300,
            totalPagesSnapshot = 300,
            createdAt = "2026-09-04T12:00:00Z",
            updatedAt = "2026-09-04T12:00:00Z",
        ),
        UserBookAnnotation(
            annotationId = "00000000-0000-4000-8000-000000000604",
            ownerUserBookId = userBookId,
            reaction = "confused",
            visibility = "private",
            page = 300,
            totalPagesSnapshot = 300,
            createdAt = "2026-09-05T12:00:00Z",
            updatedAt = "2026-09-05T12:00:00Z",
        ),
        UserBookAnnotation(
            annotationId = "00000000-0000-4000-8000-000000000605",
            ownerUserBookId = userBookId,
            text = "A whole-book feeling.",
            reaction = "future_reaction",
            visibility = "private",
            page = null,
            totalPagesSnapshot = 300,
            createdAt = "2026-09-06T12:00:00Z",
            updatedAt = "2026-09-06T12:00:00Z",
        ),
    )
    val updatedEntry = entry.copy(userBook = entry.userBook.copy(annotations = annotations, notes = annotations.mapNotNull { it.text }))
    val clubEntries = listOf(
        SharedClubBookEntry(
            membershipId = VIEWER_MEMBERSHIP_ID,
            user = ClubUser(id = "reader-1", name = "Avery"),
            annotations = listOf(
                SharedClubBookAnnotation(
                    annotationId = annotations[0].annotationId,
                    author = SharedClubBookAnnotationAuthor(
                        membershipId = VIEWER_MEMBERSHIP_ID,
                        profile = SharedClubBookAnnotationProfile("reader-1", "Avery"),
                    ),
                    text = annotations[0].text,
                    reaction = annotations[0].reaction,
                    page = 0,
                    totalPagesSnapshot = 300,
                    createdAt = annotations[0].createdAt,
                    updatedAt = annotations[0].updatedAt,
                ),
            ),
        ),
        SharedClubBookEntry(
            membershipId = "00000000-0000-4000-8000-000000000402",
            user = ClubUser(id = "reader-2", name = "Jo Rivera"),
            annotations = listOf(
                SharedClubBookAnnotation(
                    annotationId = "00000000-0000-4000-8000-000000000602",
                    author = SharedClubBookAnnotationAuthor(
                        membershipId = "00000000-0000-4000-8000-000000000402",
                        profile = SharedClubBookAnnotationProfile("reader-2", "Jo Rivera"),
                    ),
                    text = "A shared club thought 1.",
                    reaction = "sad",
                    page = 42,
                    totalPagesSnapshot = 300,
                    createdAt = "2026-09-02T12:00:00Z",
                    updatedAt = "2026-09-02T12:00:00Z",
                ),
                SharedClubBookAnnotation(
                    annotationId = "00000000-0000-4000-8000-000000000603",
                    author = SharedClubBookAnnotationAuthor(
                        membershipId = "00000000-0000-4000-8000-000000000402",
                        profile = SharedClubBookAnnotationProfile("reader-2", "Jo Rivera"),
                    ),
                    text = "Another shared club thought.",
                    reaction = "excited",
                    page = 42,
                    totalPagesSnapshot = 300,
                    createdAt = "2026-09-03T12:00:00Z",
                    updatedAt = "2026-09-03T12:00:00Z",
                ),
                SharedClubBookAnnotation(
                    annotationId = "00000000-0000-4000-8000-000000000604",
                    author = SharedClubBookAnnotationAuthor(
                        membershipId = "00000000-0000-4000-8000-000000000402",
                        profile = SharedClubBookAnnotationProfile("reader-2", "Jo Rivera"),
                    ),
                    text = "A third shared club thought.",
                    reaction = "confused",
                    page = 42,
                    totalPagesSnapshot = 300,
                    createdAt = "2026-09-04T12:00:00Z",
                    updatedAt = "2026-09-04T12:00:00Z",
                ),
                SharedClubBookAnnotation(
                    annotationId = "00000000-0000-4000-8000-000000000606",
                    author = SharedClubBookAnnotationAuthor(
                        membershipId = "00000000-0000-4000-8000-000000000403",
                        profile = null,
                    ),
                    text = "A member with a restricted profile.",
                    reaction = "moved",
                    page = 42,
                    totalPagesSnapshot = 300,
                    createdAt = "2026-09-05T12:00:00Z",
                    updatedAt = "2026-09-05T12:00:00Z",
                    profileRestricted = true,
                ),
                SharedClubBookAnnotation(
                    annotationId = "00000000-0000-4000-8000-000000000607",
                    author = SharedClubBookAnnotationAuthor(
                        membershipId = "00000000-0000-4000-8000-000000000402",
                        profile = SharedClubBookAnnotationProfile("reader-2", "Jo Rivera"),
                    ),
                    text = "Stale restricted note must stay hidden.",
                    reaction = "surprised",
                    page = 42,
                    totalPagesSnapshot = 300,
                    createdAt = "2026-09-06T12:00:00Z",
                    updatedAt = "2026-09-06T12:00:00Z",
                    notesRestricted = true,
                ),
                SharedClubBookAnnotation(
                    annotationId = "00000000-0000-4000-8000-000000000608",
                    author = SharedClubBookAnnotationAuthor(
                        membershipId = "00000000-0000-4000-8000-000000000402",
                        profile = SharedClubBookAnnotationProfile("reader-2", "Jo Rivera"),
                    ),
                    text = "A whole-book feeling.",
                    reaction = "future_reaction",
                    page = null,
                    totalPagesSnapshot = 300,
                    createdAt = "2026-09-07T12:00:00Z",
                    updatedAt = "2026-09-07T12:00:00Z",
                ),
            ),
        ),
    )
    return product.copy(
        library = product.library.copy(entries = product.library.entries.map { if (it.id == userBookId) updatedEntry else it }),
        clubs = product.clubs.copy(
            sharedEntries = product.clubs.sharedEntries + ("$AFTER_HOURS_ID:$clubBookId" to clubEntries),
        ),
    )
}

private fun clubVaultActionProduct(action: ClubVaultAction): ProductUiState {
    val product = parityProduct()
    val snapshot = product.clubs.snapshots.getValue(AFTER_HOURS_ID)
    val clubBookId = "00000000-0000-4000-8000-000000000501"
    val clubBook = snapshot.books.first { it.id == clubBookId }
    val sharedReadingClub = snapshot.club.copy(readingMode = "shared_reading")
    val viewerMembershipId = snapshot.club.viewerMembership?.id
    val viewerReading = snapshot.readings.first {
        it.clubBookId == clubBookId && it.clubMembershipId == viewerMembershipId
    }
    val pendingReading = viewerReading.copy(
        lifecycle = "pending",
        trackedPages = 0,
        outcome = null,
        startedAt = null,
        resolvedAt = null,
    )
    val updatedSnapshot = snapshot.copy(
        club = sharedReadingClub,
        readings = when (action) {
            ClubVaultAction.Pending -> snapshot.readings.map { reading ->
                if (reading.id == viewerReading.id) pendingReading else reading
            }
            ClubVaultAction.Unowned -> snapshot.readings.filterNot { reading ->
                reading.clubMembershipId == viewerMembershipId && reading.clubBookId == clubBookId
            }
            ClubVaultAction.Owned -> snapshot.readings
        }
    )
    val library = if (action in setOf(ClubVaultAction.Pending, ClubVaultAction.Unowned)) {
        product.library.copy(
            entries = product.library.entries.filterNot { entry ->
                entry.book.source == clubBook.book.source &&
                    (entry.book.id == clubBook.book.id || entry.book.externalId == clubBook.book.externalId)
            },
        )
    } else {
        product.library
    }
    return product.copy(
        library = library,
        clubs = product.clubs.copy(
            snapshots = product.clubs.snapshots + (AFTER_HOURS_ID to updatedSnapshot),
            sharedEntries = product.clubs.sharedEntries + (
                "$AFTER_HOURS_ID:$clubBookId" to listOf(
                    SharedClubBookEntry(
                        membershipId = "00000000-0000-4000-8000-000000000402",
                        user = ClubUser(id = "reader-2", name = "Jo Rivera"),
                        rating = 4.0,
                        notes = listOf("The quiet parts stayed with me."),
                        trackedPages = 118,
                    ),
                    SharedClubBookEntry(
                        membershipId = "00000000-0000-4000-8000-000000000403",
                        user = ClubUser(id = "reader-3", name = "Marina Costa"),
                        rating = null,
                        notes = listOf("I kept thinking about the margins."),
                        trackedPages = null,
                    ),
                )
            ),
        ),
    )
}

private fun sharedReadingFixture(): SharedReadingFixture {
    val firstBook = ClubBook(
        id = "00000000-0000-4000-8000-000000000711",
        clubId = AFTER_HOURS_ID,
        state = "available",
        book = fixtureBook(
            id = "00000000-0000-4000-8000-000000000721",
            externalId = "shared-reading-golden-1",
            title = "The Memory Police",
            author = "Yoko Ogawa",
            pages = 320,
        ),
    )
    val secondBook = ClubBook(
        id = "00000000-0000-4000-8000-000000000712",
        clubId = AFTER_HOURS_ID,
        state = "available",
        book = fixtureBook(
            id = "00000000-0000-4000-8000-000000000722",
            externalId = "shared-reading-golden-2",
            title = "The Dispossessed",
            author = "Ursula K. Le Guin",
            pages = 360,
        ),
    )
    val viewer = ClubMembership(
        id = VIEWER_MEMBERSHIP_ID,
        role = "owner",
        state = "active",
        user = ClubUser(id = "reader-1", name = "Avery"),
    )
    val club = Club(
        id = AFTER_HOURS_ID,
        name = "After Hours",
        description = "Books worth staying up for.",
        state = "open",
        readingMode = "shared_reading",
        createdAt = "2026-07-01T12:00:00Z",
        viewerMembership = viewer,
    )
    val round = SharedReadingRound(
        id = "00000000-0000-4000-8000-000000000701",
        clubId = club.id,
        clubBookId = firstBook.id,
        state = "active",
        startsAt = "2026-08-15T18:00:00Z",
        deadlineAt = "2026-09-15T18:00:00Z",
        durationDays = 31,
        lateJoinPolicySnapshot = "allowed",
        startedAt = "2026-08-15T18:00:00Z",
    )
    val poll = SharedReadingPoll(
        id = "00000000-0000-4000-8000-000000000702",
        clubId = club.id,
        state = "open",
        options = listOf(
            SharedReadingPollOption(firstBook.id, 4),
            SharedReadingPollOption(secondBook.id, 3),
        ),
        totalVotes = 7,
        viewerVoteClubBookId = firstBook.id,
        createdAt = "2026-09-01T18:00:00Z",
    )
    return SharedReadingFixture(
        snapshot = ClubSnapshot(
            club = club,
            memberships = listOf(viewer),
            membershipPolicy = ClubMembershipPolicy(12, 1),
            books = listOf(firstBook, secondBook),
            bookPolicy = ClubBookPolicy(8, 2),
            readings = emptyList(),
            sharedReadingRounds = listOf(round),
        ),
        round = round,
        poll = poll,
    )
}

private fun deckBooks(): List<ClubBook> = listOf(
    fixtureBook(
        id = "00000000-0000-4000-8000-000000000501",
        externalId = "golden-deck-1",
        title = "The Left Hand of Darkness",
        author = "Ursula K. Le Guin",
        pages = 304,
    ),
    fixtureBook(
        id = "00000000-0000-4000-8000-000000000502",
        externalId = "golden-deck-2",
        title = "Tomorrow, and Tomorrow, and Tomorrow",
        author = "Gabrielle Zevin",
        pages = 416,
    ),
    fixtureBook(
        id = "00000000-0000-4000-8000-000000000503",
        externalId = "golden-deck-3",
        title = "A Psalm for the Wild-Built",
        author = "Becky Chambers",
        pages = 160,
    ),
    fixtureBook(
        id = "00000000-0000-4000-8000-000000000504",
        externalId = "golden-deck-4",
        title = "Sea of Tranquility",
        author = "Emily St. John Mandel",
        pages = 272,
    ),
    fixtureBook(
        id = "00000000-0000-4000-8000-000000000505",
        externalId = "golden-deck-5",
        title = "Piranesi",
        author = "Susanna Clarke",
        pages = 272,
    ),
).mapIndexed { index, book ->
    ClubBook(
        id = "00000000-0000-4000-8000-00000000040$index",
        clubId = AFTER_HOURS_ID,
        state = "available",
        book = book,
    )
}

private fun homeCarouselProduct(): ProductUiState {
    val firstBook = fixtureBook(
        id = "00000000-0000-4000-8000-000000000031",
        externalId = "fixture-home-reading-one",
        title = "The Left Hand of Darkness",
        author = "Ursula K. Le Guin",
        pages = 304,
    )
    val secondBook = fixtureBook(
        id = "00000000-0000-4000-8000-000000000032",
        externalId = "fixture-home-reading-two",
        title = "Tomorrow, and Tomorrow, and Tomorrow",
        author = "Gabrielle Zevin",
        pages = 416,
    )
    val firstClubBook = fixtureBook(
        id = "00000000-0000-4000-8000-000000000041",
        externalId = "fixture-home-club-one",
        title = "Sea of Tranquility",
        author = "Emily St. John Mandel",
        pages = 272,
    )
    val secondClubBook = fixtureBook(
        id = "00000000-0000-4000-8000-000000000042",
        externalId = "fixture-home-club-two",
        title = "A Psalm for the Wild-Built",
        author = "Becky Chambers",
        pages = 160,
    )
    val firstViewer = ClubMembership(
        id = "00000000-0000-4000-8000-000000000421",
        role = "owner",
        state = "active",
        user = ClubUser(id = "reader-1", name = "Avery"),
    )
    val secondViewer = ClubMembership(
        id = "00000000-0000-4000-8000-000000000422",
        role = "member",
        state = "active",
        user = ClubUser(id = "reader-1", name = "Avery"),
    )
    val firstClub = Club(
        id = "00000000-0000-4000-8000-000000000221",
        name = "After Hours",
        description = "Books worth staying up for.",
        state = "open",
        viewerMembership = firstViewer,
    )
    val secondClub = Club(
        id = "00000000-0000-4000-8000-000000000222",
        name = "Sunday Margins",
        description = "Slow reads and loud notes.",
        state = "open",
        viewerMembership = secondViewer,
    )
    val firstSummary = ClubSummary(
        club = firstClub,
        memberCount = 8,
        bookCount = 3,
        viewerReading = ClubViewerReadingSummary(
            clubBookId = firstClubBook.id,
            book = firstClubBook,
            trackedPages = 72,
            readerCount = 4,
        ),
    )
    val secondSummary = ClubSummary(
        club = secondClub,
        memberCount = 5,
        bookCount = 2,
        viewerReading = ClubViewerReadingSummary(
            clubBookId = secondClubBook.id,
            book = secondClubBook,
            trackedPages = 80,
            readerCount = 2,
        ),
    )
    val base = parityProduct()
    return base.copy(
        library = base.library.copy(
            entries = listOf(
                fixtureEntry(
                    userBookId = "00000000-0000-4000-8000-000000000131",
                    book = firstBook,
                    status = "reading",
                    page = 74,
                    rating = null,
                    notes = emptyList(),
                ),
                fixtureEntry(
                    userBookId = "00000000-0000-4000-8000-000000000132",
                    book = secondBook,
                    status = "reading",
                    page = 218,
                    rating = null,
                    notes = emptyList(),
                ),
            ),
            clubs = listOf(firstClub, secondClub),
            filter = LibraryFilter.All,
        ),
        clubs = base.clubs.copy(
            isLoadingList = false,
            summaries = mapOf(firstClub.id to firstSummary, secondClub.id to secondSummary),
            snapshots = emptyMap(),
        ),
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

private fun restrictedClubProduct(): ProductUiState {
    val product = parityProduct()
    val snapshot = product.clubs.snapshots.getValue(AFTER_HOURS_ID)
    val restrictedClub = snapshot.club.copy(
        isRestricted = true,
        // Keep the rendered day count fixed while still exercising the creation-date path.
        createdAt = stableScreenshotClubCreatedAt(),
    )
    val restrictedMemberships = snapshot.memberships.map { membership ->
        membership.copy(user = membership.user?.copy(isRestricted = true))
    }
    val restrictedSnapshot = snapshot.copy(
        club = restrictedClub,
        memberships = restrictedMemberships,
    )
    return product.copy(
        library = product.library.copy(
            clubs = product.library.clubs.map { club ->
                if (club.id == AFTER_HOURS_ID) club.copy(isRestricted = true) else club
            },
        ),
        clubs = product.clubs.copy(
            snapshots = product.clubs.snapshots + (AFTER_HOURS_ID to restrictedSnapshot),
        ),
    )
}

private fun pastReadsProduct(): ProductUiState {
    val product = parityProduct()
    val snapshot = product.clubs.snapshots.getValue(AFTER_HOURS_ID)
    val pastBooks = listOf(
        ClubBook(
            id = "00000000-0000-4000-8000-000000000502",
            clubId = AFTER_HOURS_ID,
            state = "past_read",
            registeredAt = "2026-05-02T12:00:00Z",
            pastReadAt = "2026-06-01T12:00:00Z",
            book = fixtureBook(
                "00000000-0000-4000-8000-000000000012",
                "google-past-midnight-library",
                "The Midnight Library",
                "Matt Haig",
                304,
            ),
        ),
        ClubBook(
            id = "00000000-0000-4000-8000-000000000503",
            clubId = AFTER_HOURS_ID,
            state = "past_read",
            registeredAt = "2026-06-02T12:00:00Z",
            pastReadAt = "2026-07-01T12:00:00Z",
            book = fixtureBook(
                "00000000-0000-4000-8000-000000000013",
                "google-past-sea",
                "The House in the Cerulean Sea",
                "TJ Klune",
                400,
            ),
        ),
        ClubBook(
            id = "00000000-0000-4000-8000-000000000504",
            clubId = AFTER_HOURS_ID,
            state = "past_read",
            registeredAt = "2026-07-02T12:00:00Z",
            pastReadAt = "2026-08-01T12:00:00Z",
            book = fixtureBook(
                "00000000-0000-4000-8000-000000000014",
                "google-past-vanishing-half",
                "The Vanishing Half",
                "Brit Bennett",
                352,
            ),
        ),
    )
    val updatedSnapshot = snapshot.copy(
        books = listOf(snapshot.books.first()) + pastBooks,
        bookPolicy = ClubBookPolicy(maxAvailableClubBooks = 4, availableClubBooks = 1),
    )
    return product.copy(
        clubs = product.clubs.copy(
            snapshots = product.clubs.snapshots + (AFTER_HOURS_ID to updatedSnapshot),
        ),
    )
}

private fun pastReadPickerProduct(): ProductUiState {
    val product = pastReadsProduct()
    val snapshot = product.clubs.snapshots.getValue(AFTER_HOURS_ID)
    val searchResults = listOf(
        SearchBook(
            bookId = "00000000-0000-4000-8000-000000000701",
            source = "google_books",
            externalId = "google-past-search-1",
            title = "Piranesi",
            authors = listOf("Susanna Clarke"),
            pageCount = 272,
            publisher = "Bloomsbury",
            publishedDate = "2020",
            language = "en",
        ),
        SearchBook(
            bookId = "00000000-0000-4000-8000-000000000702",
            source = "google_books",
            externalId = "google-past-search-2",
            title = "A Gentleman in Moscow",
            authors = listOf("Amor Towles"),
            pageCount = 462,
            publisher = "Viking",
            publishedDate = "2016",
            language = "en",
        ),
        SearchBook(
            bookId = "00000000-0000-4000-8000-000000000703",
            source = "google_books",
            externalId = "google-past-search-3",
            title = "Sea of Tranquility",
            authors = listOf("Emily St. John Mandel"),
            pageCount = 272,
            publisher = "Knopf",
            publishedDate = "2022",
            language = "en",
        ),
    )
    return product.copy(
        clubs = product.clubs.copy(
            snapshots = product.clubs.snapshots + (
                AFTER_HOURS_ID to snapshot.copy(
                    bookPolicy = ClubBookPolicy(maxAvailableClubBooks = 4, availableClubBooks = 4),
                )
            ),
            bookPickerTerm = "book",
            bookPickerResults = searchResults,
            bookPickerHasSearched = true,
        ),
    )
}

private fun stableScreenshotClubCreatedAt(): String {
    val zone = ZoneId.systemDefault()
    return LocalDate.now(zone)
        .minusDays(67)
        .atTime(12, 0)
        .atZone(zone)
        .toInstant()
        .toString()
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

private fun libraryAlignmentProduct(): ProductUiState {
    val product = parityProduct()
    val entries = product.library.entries.mapIndexed { index, entry ->
        val book = when (index) {
            0 -> entry.book.copy(
                externalId = "alignment-clean-code",
                title = "Clean Code",
                authors = listOf("Robert C. Martin"),
                pageCount = 464,
            )
            1 -> entry.book.copy(
                externalId = "alignment-pragmatic-programmer",
                title = "The Pragmatic Programmer",
                authors = listOf("David Thomas", "Andrew Hunt"),
                pageCount = 352,
            )
            else -> entry.book
        }
        entry.copy(
            userBook = entry.userBook.copy(book = book),
            currentRecord = entry.currentRecord?.copy(book = book),
            history = entry.history.map { it.copy(book = book) },
        )
    }
    return product.copy(library = product.library.copy(entries = entries))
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

@PreviewTest
@Preview(name = "home-loading-en-light", widthDp = 393, heightDp = 852, locale = "en-rUS")
@Composable
fun HomeLoadingPreview() {
    SharedReadingCardPreview(darkTheme = false, backdrop = PageBackdrop.Home) { copy ->
        val language = ProductLanguage.EnglishUS
        HomeLoadingState(copy.text("homeLoading", language))
    }
}

@PreviewTest
@Preview(name = "library-loading-grid-en-light", widthDp = 393, heightDp = 852, locale = "en-rUS")
@Composable
fun LibraryLoadingGridPreview() {
    SharedReadingCardPreview(darkTheme = false) { copy ->
        val language = ProductLanguage.EnglishUS
        LibraryLoadingState(copy.text("libraryLoading", language))
    }
}

@PreviewTest
@Preview(name = "library-loading-list-en-dark", widthDp = 393, heightDp = 852, locale = "en-rUS", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
fun LibraryLoadingListPreview() {
    SharedReadingCardPreview(darkTheme = true) { copy ->
        val language = ProductLanguage.EnglishUS
        LibraryLoadingState(copy.text("libraryLoading", language), showsGrid = false)
    }
}

@PreviewTest
@Preview(name = "clubs-loading-en-light", widthDp = 393, heightDp = 852, locale = "en-rUS")
@Composable
fun ClubsLoadingPreview() {
    SharedReadingCardPreview(darkTheme = false) { copy ->
        val language = ProductLanguage.EnglishUS
        ClubsLoadingState(copy.text("clubsLoading", language))
    }
}

@PreviewTest
@Preview(name = "club-detail-loading-en-light", widthDp = 393, heightDp = 852, locale = "en-rUS")
@Composable
fun ClubDetailLoadingPreview() {
    SharedReadingCardPreview(darkTheme = false, backdrop = PageBackdrop.ClubDetail) { copy ->
        val language = ProductLanguage.EnglishUS
        ClubDetailLoadingState(copy.text("clubLoading", language))
    }
}

@PreviewTest
@Preview(name = "club-shared-loading-en-light", widthDp = 393, heightDp = 852, locale = "en-rUS")
@Composable
fun ClubSharedLoadingPreview() {
    SharedReadingCardPreview(darkTheme = false) { copy ->
        val language = ProductLanguage.EnglishUS
        SharedReadingBooksLoadingCard(copy.text("sharedReadingLoading", language))
    }
}

@PreviewTest
@Preview(name = "search-loading-pt-large-text", widthDp = 393, heightDp = 852, locale = "pt-rBR", fontScale = 1.5f)
@Composable
fun SearchLoadingPreview() {
    SharedReadingCardPreview(darkTheme = false) { copy ->
        val language = ProductLanguage.PortugueseBR
        SearchLoadingState(copy.text("searchLoading", language))
    }
}

@PreviewTest
@Preview(name = "club-book-picker-loading-en-light", widthDp = 393, heightDp = 852, locale = "en-rUS")
@Composable
fun ClubBookPickerLoadingPreview() {
    SharedReadingCardPreview(darkTheme = false) { copy ->
        val language = ProductLanguage.EnglishUS
        BookclubSearchLoadingRows(copy.text("clubLoading", language), showsDetails = false)
    }
}

@PreviewTest
@Preview(name = "club-vault-loading-en-light", widthDp = 393, heightDp = 852, locale = "en-rUS")
@Composable
fun ClubVaultLoadingPreview() {
    SharedReadingCardPreview(darkTheme = false) { copy ->
        val language = ProductLanguage.EnglishUS
        ClubVaultLoadingState(copy.text("clubVaultLoading", language))
    }
}

@PreviewTest
@Preview(name = "club-invitations-loading-en-light", widthDp = 393, heightDp = 852, locale = "en-rUS")
@Composable
fun ClubInvitationsLoadingPreview() {
    SharedReadingCardPreview(darkTheme = false) { copy ->
        val language = ProductLanguage.EnglishUS
        ClubInvitationsLoadingState(copy.text("clubInvitationsLoading", language))
    }
}

@PreviewTest
@Preview(name = "shared-reading-loading-en-light", widthDp = 393, heightDp = 852, locale = "en-rUS")
@Composable
fun SharedReadingLoadingPreview() {
    SharedReadingCardPreview(
        darkTheme = false,
        backdrop = PageBackdrop.Literary,
        topPadding = BookclubSpace.zero,
    ) { copy ->
        val language = ProductLanguage.EnglishUS
        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackLg)) {
            Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
                Text(
                    copy.text("sharedReadingTitle", language),
                    style = BookclubThemeValues.type.headlineMedium,
                )
                Text(
                    copy.text("sharedReadingSubtitle", language),
                    style = BookclubThemeValues.type.bodyMedium,
                    color = BookclubThemeValues.colors.onSurfaceVariant,
                )
            }
            SharedReadingLoadingState(copy.text("sharedReadingLoading", language), canManage = true)
        }
    }
}

@PreviewTest
@Preview(name = "personal-book-loading-en-light", widthDp = 393, heightDp = 852, locale = "en-rUS")
@Composable
fun PersonalBookLoadingPreview() {
    SharedReadingCardPreview(darkTheme = false) { copy ->
        val language = ProductLanguage.EnglishUS
        PersonalBookLoadingState(copy.text("libraryLoading", language))
    }
}
