import Foundation
import XCTest
@testable import Bookclub

extension ClubSafetyTests {
    func testSafetyReportReceiptRequiresClosedAtWhileAcceptingExplicitNull() throws {
        let decoder = JSONDecoder()
        let missing = Data(#"{"reportId":"report-1","status":"open","submittedAt":"2026-01-01T00:00:00Z","expiresAt":"2026-01-31T00:00:00Z"}"#.utf8)
        XCTAssertThrowsError(try decoder.decode(APISafetyReportReceipt.self, from: missing))

        let explicitNull = Data(#"{"reportId":"report-1","status":"open","submittedAt":"2026-01-01T00:00:00Z","closedAt":null,"expiresAt":"2026-01-31T00:00:00Z"}"#.utf8)
        XCTAssertNil(try decoder.decode(APISafetyReportReceipt.self, from: explicitNull).closedAt)
    }

    func testSafetyReportDraftRetriesSamePayloadAndRotatesOnlyAfterEditing() {
        var draft = SafetyReportDraft(
            target: .clubDetails(clubID: contractFixtureUUID(16)),
            clientMutationID: "report-intent-1"
        )
        draft.setReason(.harassment)
        draft.setExplanation("  The details  ")

        let first = draft.beginSubmission()
        XCTAssertEqual(first?.clientMutationID, "report-intent-1")
        XCTAssertEqual(first?.explanation, "The details")

        draft.markFailed()
        let retry = draft.retry()
        XCTAssertEqual(retry, first)

        draft.markFailed()
        draft.setExplanation("Updated details")
        XCTAssertNotEqual(draft.clientMutationID, "report-intent-1")
        let edited = draft.beginSubmission()
        XCTAssertEqual(edited?.explanation, "Updated details")
        XCTAssertNotEqual(edited?.clientMutationID, first?.clientMutationID)
    }

    func testSafetyReportDraftCancelDoesNotCreateASubmission() {
        var draft = SafetyReportDraft(
            target: .memberProfile(
                clubID: contractFixtureUUID(17),
                membershipID: contractFixtureUUID(18)
            ),
            clientMutationID: "report-cancel-1"
        )
        draft.setReason(.privacy)

        XCTAssertTrue(draft.cancel())
        XCTAssertNil(draft.beginSubmission())

        let inFlight = SafetyReportDraft(
            target: .clubDetails(clubID: contractFixtureUUID(19)),
            reason: .spam,
            clientMutationID: "report-in-flight-1"
        )
        var submitting = inFlight
        XCTAssertNotNil(submitting.beginSubmission())
        XCTAssertFalse(submitting.cancel())
    }

    func testSafetyReportErrorsKeepDistinctLocalizedStatusMessages() {
        let copy = BookclubCopy(language: .englishUS)
        for (status, expected) in [
            (400, copy.safetyReportBadRequest),
            (403, copy.safetyReportForbidden),
            (404, copy.safetyReportNotFound),
            (409, copy.safetyReportConflict),
            (429, copy.safetyReportRateLimited)
        ] {
            let error = APIClientError.http(
                status: status,
                code: APIErrorCode(rawValue: "TEST"),
                message: "server message"
            )
            XCTAssertEqual(safetyReportSubmissionMessage(for: error, copy: copy), expected)
        }
    }

    func testRestrictedClubProjectionsRetireIdentityAndSharedNotes() throws {
        let unrestrictedUser = try JSONDecoder().decode(
            APIClubUser.self,
            from: Data(#"{"id":"member-0","name":"Visible name","avatarPreset":"book-05"}"#.utf8)
        )
        XCTAssertFalse(unrestrictedUser.isRestricted)
        XCTAssertEqual(unrestrictedUser.name, "Visible name")
        XCTAssertEqual(unrestrictedUser.avatarPreset, "book-05")
        XCTAssertEqual(unrestrictedUser.avatarID, "member-0")

        let unrestrictedShared = try JSONDecoder().decode(
            APIClubBookShared.self,
            from: Data(#"{"membershipId":"membership-0","user":{"id":"member-0","name":"Visible name","avatarPreset":null},"rating":3.5,"notes":["visible note"],"trackedPages":90}"#.utf8)
        )
        XCTAssertFalse(unrestrictedShared.notesRestricted)
        XCTAssertEqual(unrestrictedShared.notes, ["visible note"])

        let metadataOnlyShared = try JSONDecoder().decode(
            APIClubBookShared.self,
            from: Data(#"{"membershipId":"membership-metadata","user":{"id":"member-metadata","name":"Metadata only","avatarPreset":null},"rating":null,"trackedPages":0}"#.utf8)
        )
        XCTAssertEqual(metadataOnlyShared.notes, [])
        XCTAssertFalse(metadataOnlyShared.notesRestricted)

        let user = try JSONDecoder().decode(
            APIClubUser.self,
            from: Data(#"{"id":"member-1","name":"Hidden name","avatarPreset":"book-05","isRestricted":true}"#.utf8)
        )
        XCTAssertNil(user.name)
        XCTAssertNil(user.avatarPreset)
        XCTAssertTrue(user.isRestricted)
        XCTAssertEqual(user.id, "member-1")
        XCTAssertEqual(user.avatarID, "")
        let otherRestrictedUser = APIClubUser(id: "member-2", name: "Other", avatarPreset: nil, isRestricted: true)
        XCTAssertEqual(user.avatarID, otherRestrictedUser.avatarID)

        let shared = try JSONDecoder().decode(
            APIClubBookShared.self,
            from: Data(#"{"membershipId":"membership-1","user":{"id":"member-1","name":"Hidden name","avatarPreset":"book-05","isRestricted":true},"rating":4.0,"notes":["private note"],"trackedPages":120,"notesRestricted":true}"#.utf8)
        )
        XCTAssertEqual(shared.notes, [])
        XCTAssertNil(shared.user.name)
        XCTAssertNil(shared.user.avatarPreset)
        XCTAssertTrue(shared.notesRestricted)
        XCTAssertEqual(try XCTUnwrap(shared.rating), 4.0)
        XCTAssertEqual(shared.trackedPages, 120)

        let annotation = try JSONDecoder().decode(
            APIClubBookAnnotation.self,
            from: Data(#"{"annotationId":"annotation-1","author":{"membershipId":"membership-1","profile":{"userId":"member-1","displayName":"Hidden name","avatarPreset":"book-05"}},"text":null,"reaction":null,"page":null,"totalPagesSnapshot":null,"createdAt":"2026-09-01T00:00:00Z","updatedAt":"2026-09-01T00:00:00Z","visibility":"club","notesRestricted":true,"profileRestricted":true}"#.utf8)
        )
        XCTAssertEqual(annotation.membershipId, "membership-1")
        XCTAssertTrue(annotation.user.isRestricted)
        XCTAssertNil(annotation.user.name)

        let unrestrictedClub = try JSONDecoder().decode(
            APIClubSuccessResponse.self,
            from: Data(#"{"id":"club-1","name":"Readers","description":"Description","avatarPreset":"book-07","state":"open","allowsReadingImport":true,"closedAt":null,"createdAt":"2026-01-01T00:00:00Z","updatedAt":"2026-01-02T00:00:00Z","viewerMembership":{"id":"membership-1","role":"member","state":"active","joinedAt":"2026-01-01T00:00:00Z","blockedAt":null,"createdAt":"2026-01-01T00:00:00Z","updatedAt":"2026-01-01T00:00:00Z"},"availableActions":[]}"#.utf8)
        )
        XCTAssertFalse(unrestrictedClub.isRestricted)
        XCTAssertEqual(unrestrictedClub.description, "Description")
        XCTAssertEqual(unrestrictedClub.avatarPreset, "book-07")
        XCTAssertEqual(unrestrictedClub.asAPIClub().avatarID, "club-1")
        XCTAssertEqual(ClubSummary(apiClub: unrestrictedClub.asAPIClub()).avatarID, "club-1")

        let restrictedClub = APIClub(
            id: "club-2", name: "Hidden Club", description: nil, avatarPreset: nil,
            state: .open, closedAt: nil, createdAt: nil, updatedAt: nil,
            viewerMembership: nil, availableActions: [], isRestricted: true
        )
        XCTAssertEqual(restrictedClub.id, "club-2")
        XCTAssertEqual(restrictedClub.avatarID, "")
        XCTAssertEqual(ClubSummary(apiClub: restrictedClub).avatarID, "")
    }
}
