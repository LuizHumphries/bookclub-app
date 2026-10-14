import Foundation
import SwiftUI

/// One visible reaction after source-specific restrictions and joins have been applied.
/// Personal annotations carry the full audience; Club annotations carry the public
/// membership/profile projection and may join a viewer's personal annotation by ID.
struct ReactionProjection: Identifiable, Hashable, Sendable {
    let annotationID: String
    let reaction: ReactionKind
    let text: String?
    let readingRecordID: String?
    let page: Int?
    let totalPagesSnapshot: Int?
    let audience: UserBookAnnotationAudience?
    let membershipID: String?
    let authorName: String?
    let authorImage: String?
    let isViewer: Bool
    let viewerIdentityKnown: Bool
    let profileRestricted: Bool
    let notesRestricted: Bool
    let createdAt: String
    let updatedAt: String

    var id: String { annotationID }

    init(personal annotation: APIUserBookAnnotation) {
        annotationID = annotation.annotationId
        reaction = ReactionKind(rawValue: annotation.reaction ?? "unknown")
        text = annotation.text
        readingRecordID = annotation.readingRecordId
        page = annotation.page
        totalPagesSnapshot = annotation.totalPagesSnapshot
        audience = annotation.audience
        membershipID = nil
        authorName = nil
        authorImage = nil
        isViewer = true
        viewerIdentityKnown = true
        profileRestricted = false
        notesRestricted = false
        createdAt = annotation.createdAt
        updatedAt = annotation.updatedAt
    }

    init?(
        club annotation: APIClubBookAnnotation,
        personal: APIUserBookAnnotation?,
        viewerMembershipID: String? = nil
    ) {
        // Restriction is authoritative even if an older cached response still has a
        // reaction or commentary value. Never let restricted content leak into groups.
        guard !annotation.notesRestricted,
              let rawReaction = annotation.reaction else {
            return nil
        }

        annotationID = annotation.annotationId
        reaction = ReactionKind(rawValue: rawReaction)
        text = annotation.text
        readingRecordID = personal?.readingRecordId
        page = annotation.page
        totalPagesSnapshot = annotation.totalPagesSnapshot
        audience = personal?.audience
        membershipID = annotation.membershipId
        authorName = annotation.profileRestricted ? nil : annotation.user.name
        authorImage = annotation.profileRestricted ? nil : annotation.user.image
        // A stable annotation join tells us which personal row belongs to the
        // viewer, but the Club snapshot's viewerMembership is the authority for
        // action eligibility. A missing snapshot must fail closed.
        isViewer = viewerMembershipID != nil && annotation.membershipId == viewerMembershipID
        viewerIdentityKnown = viewerMembershipID != nil
        profileRestricted = annotation.profileRestricted
        notesRestricted = annotation.notesRestricted
        createdAt = annotation.createdAt
        updatedAt = annotation.updatedAt
    }
}

struct ReactionGroup: Identifiable, Hashable, Sendable {
    let page: Int?
    let rows: [ReactionProjection]

    var id: String { page.map(String.init) ?? "whole-book" }
    var count: Int { rows.count }
    var newestDate: Date {
        rows.compactMap { APITimestamp.parse($0.createdAt) }.max() ?? .distantPast
    }
}

struct PageReactionFeedKey: Hashable {
    let start: Int
    let end: Int?

    init(start: Int, end: Int?) {
        self.start = start
        self.end = end == start ? nil : end
    }
}

/// One accordion section can contain both the legacy annotation projection and the
/// lossless PageReaction projection. Exact-page rows use the same key regardless of
/// their source; ranges remain one immutable section and whole-book rows stay last.
struct ReactionsFeedSection: Identifiable, Hashable {
    let page: Int?
    let pageEnd: Int?
    let legacyRows: [ReactionProjection]
    let pageRows: [APIPageReaction]

    var id: String { "\(page.map(String.init) ?? "whole")-\(pageEnd.map(String.init) ?? "single")" }
    var count: Int { legacyRows.count + pageRows.count }
    var startPage: Int { page ?? Int.max }
    var endPage: Int { pageEnd ?? page ?? Int.max }
    var newestDate: Date {
        (legacyRows.compactMap { APITimestamp.parse($0.createdAt) } +
            pageRows.compactMap { APITimestamp.parse($0.createdAt) }).max() ?? .distantPast
    }

    func contains(page requestedPage: Int) -> Bool {
        guard let page else { return false }
        return page...(pageEnd ?? page) ~= requestedPage
    }
}
