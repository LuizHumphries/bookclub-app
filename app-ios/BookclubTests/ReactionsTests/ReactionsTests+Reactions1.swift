import Foundation
import XCTest
@testable import Bookclub

extension ReactionsTests {
    func testReactionKindMapsKnownValuesAndKeepsUnknownReadable() throws {
        XCTAssertEqual(ReactionKind(rawValue: "excited"), .excited)
        XCTAssertEqual(ReactionKind(rawValue: "future_reaction").rawValue, "future_reaction")
        XCTAssertEqual(ReactionKind(rawValue: "future_reaction").symbolName, "quote.bubble")

        let encoded = try JSONEncoder().encode(ReactionKind.surprised)
        XCTAssertEqual(String(decoding: encoded, as: UTF8.self), "\"surprised\"")
        XCTAssertEqual(try JSONDecoder().decode(ReactionKind.self, from: Data("\"future_reaction\"".utf8)).rawValue, "future_reaction")
    }

    func testFirstReactionCelebrationRequiresLoadedPersonalFeedsAndIsOneShot() {
        XCTAssertTrue(
            shouldCelebrateFirstReaction(
                hasPersonalBook: true,
                ownerAnnotationsLoaded: true,
                ownerPageReactionsLoaded: true,
                hasExistingReaction: false,
                alreadyCelebrated: false
            )
        )
        XCTAssertFalse(
            shouldCelebrateFirstReaction(
                hasPersonalBook: true,
                ownerAnnotationsLoaded: true,
                ownerPageReactionsLoaded: true,
                hasExistingReaction: true,
                alreadyCelebrated: false
            )
        )
        XCTAssertFalse(
            shouldCelebrateFirstReaction(
                hasPersonalBook: false,
                ownerAnnotationsLoaded: true,
                ownerPageReactionsLoaded: true,
                hasExistingReaction: false,
                alreadyCelebrated: false
            )
        )
        XCTAssertFalse(
            shouldCelebrateFirstReaction(
                hasPersonalBook: true,
                ownerAnnotationsLoaded: true,
                ownerPageReactionsLoaded: false,
                hasExistingReaction: false,
                alreadyCelebrated: false
            )
        )
        XCTAssertFalse(
            shouldCelebrateFirstReaction(
                hasPersonalBook: true,
                ownerAnnotationsLoaded: true,
                ownerPageReactionsLoaded: true,
                hasExistingReaction: false,
                alreadyCelebrated: true
            )
        )
    }

    func testReactionProjectionFiltersTextOnlyAndGroupsSparsePages() {
        let annotations = [
            makeReactionAnnotation(id: "text-only", reaction: nil, page: 1, createdAt: "2026-09-01T00:00:00Z", text: "Note"),
            makeReactionAnnotation(id: "page-zero", reaction: "excited", page: 0, createdAt: "2026-09-01T00:00:01Z"),
            makeReactionAnnotation(id: "page-two", reaction: "sad", page: 2, createdAt: "2026-09-01T00:00:02Z"),
            makeReactionAnnotation(id: "whole", reaction: "moved", page: nil, createdAt: "2026-09-01T00:00:03Z"),
        ]

        let groups = groupedReactions(reactionProjections(from: annotations))
        XCTAssertEqual(groups.map(\.page), [0, 2, nil])
        XCTAssertEqual(groups.flatMap(\.rows).map(\.annotationID), ["page-zero", "page-two", "whole"])
        XCTAssertEqual(reactionGroups(onPage: 1, from: groups), [])
        XCTAssertEqual(reactionGroups(onPage: 0, from: groups).first?.rows.count, 1)
    }

    func testReactionGroupingLatestFirstAndStableTieBreaks() {
        let annotations = [
            makeReactionAnnotation(id: "z", reaction: "sad", page: 4, createdAt: "2026-09-01T00:00:10Z"),
            makeReactionAnnotation(id: "a", reaction: "sad", page: 4, createdAt: "2026-09-01T00:00:10Z"),
            makeReactionAnnotation(id: "page-three", reaction: "moved", page: 3, createdAt: "2026-09-01T00:00:20Z"),
            makeReactionAnnotation(id: "page-two", reaction: "excited", page: 2, createdAt: "2026-09-01T00:00:20Z"),
        ]
        let bookOrder = groupedReactions(reactionProjections(from: annotations), sort: .bookOrder)
        XCTAssertEqual(bookOrder.map(\.page), [2, 3, 4])
        XCTAssertEqual(bookOrder.last?.rows.map(\.annotationID), ["a", "z"])

        let latest = groupedReactions(reactionProjections(from: annotations), sort: .latestFirst)
        XCTAssertEqual(latest.map(\.page), [2, 3, 4])
        XCTAssertEqual(latest.last?.rows.map(\.annotationID), ["z", "a"])
    }

    func testPageReactionFeedMergesLegacyRangesAndAppliesPagePrivacyAndSort() throws {
        let legacy = groupedReactions(reactionProjections(from: [
            makeReactionAnnotation(
                id: "legacy-page-1",
                reaction: "moved",
                page: 1,
                createdAt: "2026-09-01T00:00:00Z"
            )
        ]))
        let reactions = try [
            makePageReactionFixture(
                id: "page-1",
                page: 1,
                visibility: "all_clubs",
                createdAt: "2026-09-01T00:00:01Z"
            ),
            makePageReactionFixture(
                id: "page-100",
                page: 100,
                visibility: "all_clubs",
                createdAt: "2026-09-03T00:00:00Z"
            ),
            makePageReactionFixture(
                id: "page-range",
                page: 2,
                endPage: 4,
                visibility: "private",
                createdAt: "2026-09-02T00:00:00Z"
            ),
            makePageReactionFixture(
                id: "page-single",
                page: 4,
                endPage: 4,
                visibility: "private",
                createdAt: "2026-09-02T00:00:01Z"
            )
        ]

        let bookOrder = orderedReactionsFeedSections(
            legacy: legacy,
            pageReactions: reactions,
            scope: .yours,
            sort: .bookOrder
        )
        XCTAssertEqual(bookOrder.map(\.startPage), [1, 2, 4, 100])

        let exactPage = orderedReactionsFeedSections(
            legacy: [],
            pageReactions: reactions,
            exactPage: 3,
            privacyFilter: .private,
            scope: .yours,
            sort: .bookOrder
        )
        XCTAssertEqual(exactPage.map(\.startPage), [2])

        let latest = orderedReactionsFeedSections(
            legacy: legacy,
            pageReactions: reactions,
            scope: .yours,
            sort: .latestFirst
        )
        XCTAssertEqual(latest.map(\.startPage), [100, 4, 2, 1])

        let normalizedSingleAndRange = latest.compactMap { section -> [APIPageReaction]? in
            guard section.page == 4 else { return nil }
            return section.pageRows
        }
        XCTAssertEqual(normalizedSingleAndRange.count, 1)
        XCTAssertEqual(normalizedSingleAndRange[0].map(\.reactionId), ["page-single"])
        XCTAssertEqual(latest.first(where: { $0.page == 100 })?.count, 1)

        let exactPageSection = bookOrder.first { $0.page == 1 }
        XCTAssertEqual(exactPageSection?.count, 2)
        if let exactPageSection {
            XCTAssertTrue(reactionFeedSectionRows(exactPageSection, isExpanded: false).legacyRows.isEmpty)
            XCTAssertEqual(reactionFeedSectionRows(exactPageSection, isExpanded: true).legacyRows.map(\.annotationID), ["legacy-page-1"])
            XCTAssertEqual(reactionFeedSectionRows(exactPageSection, isExpanded: true).pageRows.map(\.reactionId), ["page-1"])
        }
    }

    func testPageReactionGIFTimelineUsesPerFrameDelays() {
        let timeline = PageReactionGIFFrameTimeline(durations: [0.10, 0.40, 0.10])

        XCTAssertEqual(timeline.frameIndex(at: 0.05), 0)
        XCTAssertEqual(timeline.frameIndex(at: 0.11), 1)
        XCTAssertEqual(timeline.frameIndex(at: 0.49), 1)
        XCTAssertEqual(timeline.frameIndex(at: 0.51), 2)
        XCTAssertEqual(timeline.frameIndex(at: 0.61), 0)
        XCTAssertEqual(timeline.totalDuration, 0.60, accuracy: 0.001)
    }

    func testReactionPreviewCountsExpansionAndThreeHundredSparsePages() {
        let many = (0..<300).map { index in
            makeReactionAnnotation(
                id: "reaction-\(index)",
                reaction: "excited",
                page: index,
                createdAt: String(format: "2026-09-01T00:00:%02dZ", index % 60)
            )
        }
        let groups = groupedReactions(reactionProjections(from: many))
        XCTAssertEqual(groups.count, 300)
        XCTAssertEqual(groups.first?.page, 0)
        XCTAssertEqual(groups.last?.page, 299)

        let crowded = ReactionGroup(page: 8, rows: Array(groups.prefix(3).flatMap(\.rows)))
        XCTAssertEqual(reactionPreview(crowded, isExpanded: false).count, 2)
        XCTAssertEqual(reactionRemainingCount(crowded, isExpanded: false), 1)
        XCTAssertEqual(reactionPreview(crowded, isExpanded: true).count, 3)
        XCTAssertEqual(reactionRemainingCount(crowded, isExpanded: true), 0)
        XCTAssertTrue(reactionPreview(crowded, isExpanded: false, isCollapsed: true).isEmpty)
        XCTAssertEqual(reactionRemainingCount(crowded, isExpanded: true, isCollapsed: true), 0)
    }

    func testReactionAudienceHideBranchesAreExplicitAndFailClosed() {
        XCTAssertEqual(
            audienceAfterHidingFromClub(.selectedClubs(["club-a", "club-b"]), clubBookID: "club-a", eligibleClubBookIDs: []),
            .selectedClubs(["club-b"])
        )
        XCTAssertEqual(
            audienceAfterHidingFromClub(.selectedClubs(["club-a"]), clubBookID: "club-a", eligibleClubBookIDs: []),
            .private
        )
        XCTAssertEqual(
            audienceAfterHidingFromClub(.allClubs, clubBookID: "club-a", eligibleClubBookIDs: ["club-a", "club-b"]),
            .selectedClubs(["club-b"])
        )
        XCTAssertEqual(
            audienceAfterHidingFromClub(.allClubs, clubBookID: "club-a", eligibleClubBookIDs: ["club-a"]),
            .private
        )
        XCTAssertNil(audienceAfterHidingFromClub(.private, clubBookID: "club-a", eligibleClubBookIDs: ["club-a"]))
        XCTAssertNil(
            audienceAfterHidingFromClub(
                UserBookAnnotationAudience(visibility: .unknown("future")),
                clubBookID: "club-a",
                eligibleClubBookIDs: ["club-a"]
            )
        )
    }

    func testReactionClubProjectionUsesViewerMembershipAndSuppressesRestrictedContent() {
        let viewerProfile = APIClubBookAnnotation.Author.Profile(userId: "viewer-user", displayName: "Reader", image: nil)
        let memberProfile = APIClubBookAnnotation.Author.Profile(userId: "member-user", displayName: "Member", image: nil)
        let annotations = [
            APIClubBookAnnotation(
                annotationId: "viewer-reaction",
                author: .init(membershipId: "viewer-membership", profile: viewerProfile),
                text: "Viewer note",
                reaction: "moved",
                page: 4,
                totalPagesSnapshot: 100,
                createdAt: "2026-09-01T00:00:00Z",
                updatedAt: "2026-09-01T00:00:00Z",
                visibility: "club",
                notesRestricted: false,
                profileRestricted: false
            ),
            APIClubBookAnnotation(
                annotationId: "member-reaction",
                author: .init(membershipId: "member-membership", profile: memberProfile),
                text: "Member note",
                reaction: "excited",
                page: 4,
                totalPagesSnapshot: 100,
                createdAt: "2026-09-01T00:00:01Z",
                updatedAt: "2026-09-01T00:00:01Z",
                visibility: "club",
                notesRestricted: false,
                profileRestricted: false
            ),
            APIClubBookAnnotation(
                annotationId: "restricted-reaction",
                author: .init(membershipId: "member-membership", profile: memberProfile),
                text: "Do not leak",
                reaction: "sad",
                page: 5,
                totalPagesSnapshot: 100,
                createdAt: "2026-09-01T00:00:02Z",
                updatedAt: "2026-09-01T00:00:02Z",
                visibility: "club",
                notesRestricted: true,
                profileRestricted: false
            ),
        ]
        let personal = makeReactionAnnotation(id: "viewer-reaction", reaction: "moved", page: 4, createdAt: "2026-09-01T00:00:00Z", text: "Viewer note")
        let rows = reactionProjections(
            from: annotations,
            personalByID: [personal.annotationId: personal],
            viewerMembershipID: "viewer-membership"
        )
        XCTAssertEqual(rows.map(\.annotationID), ["viewer-reaction", "member-reaction"])
        XCTAssertTrue(rows[0].isViewer)
        XCTAssertFalse(rows[1].isViewer)
        XCTAssertEqual(rows[1].authorName, "Member")
        XCTAssertNil(rows.first(where: { $0.annotationID == "restricted-reaction" }))
    }

    func testViewerClubReactionVisibilityUsesAcceptedAudienceAndFailsClosed() {
        let profile = APIClubBookAnnotation.Author.Profile(userId: "viewer-user", displayName: "Reader", image: nil)
        let shared = APIClubBookAnnotation(
            annotationId: "viewer-reaction",
            author: .init(membershipId: "viewer-membership", profile: profile),
            text: "Viewer note",
            reaction: "moved",
            page: 4,
            totalPagesSnapshot: 100,
            createdAt: "2026-09-01T00:00:00Z",
            updatedAt: "2026-09-01T00:00:00Z",
            visibility: "club",
            notesRestricted: false,
            profileRestricted: false
        )
        let row = try! XCTUnwrap(
            ReactionProjection(
                club: shared,
                personal: nil,
                viewerMembershipID: "viewer-membership"
            )
        )

        XCTAssertFalse(viewerClubReactionIsVisible(row, personal: nil, clubBookID: "club-book"))
        XCTAssertFalse(
            viewerClubReactionIsVisible(
                row,
                personal: makeReactionAnnotation(
                    id: "viewer-reaction",
                    reaction: "moved",
                    page: 4,
                    createdAt: "2026-09-01T00:00:00Z",
                    visibility: "private"
                ),
                clubBookID: "club-book"
            )
        )
        XCTAssertTrue(
            viewerClubReactionIsVisible(
                row,
                personal: makeReactionAnnotation(
                    id: "viewer-reaction",
                    reaction: "moved",
                    page: 4,
                    createdAt: "2026-09-01T00:00:00Z",
                    visibility: "club",
                    clubBookIDs: ["club-book"]
                ),
                clubBookID: "club-book"
            )
        )
        XCTAssertFalse(
            viewerClubReactionIsVisible(
                row,
                personal: makeReactionAnnotation(
                    id: "viewer-reaction",
                    reaction: "moved",
                    page: 4,
                    createdAt: "2026-09-01T00:00:00Z",
                    visibility: "club",
                    clubBookIDs: ["another-club-book"]
                ),
                clubBookID: "club-book"
            )
        )
    }

    func testReactionsRouteRequiresOnlyTheIdentifiersForItsInitialScope() {
        XCTAssertTrue(ReactionsRoute(userBookID: "user-book", initialScope: .yours).isValid)
        XCTAssertTrue(ReactionsRoute(clubID: "club", clubBookID: "club-book", initialScope: .club).isValid)
        XCTAssertTrue(ReactionsRoute(userBookID: "user-book", clubID: "club", clubBookID: "club-book", initialScope: .club).isValid)
        XCTAssertFalse(ReactionsRoute(initialScope: .yours).isValid)
        XCTAssertFalse(ReactionsRoute(clubID: "club", initialScope: .club).isValid)
    }
}
