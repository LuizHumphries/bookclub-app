import Foundation
import SwiftUI
import UIKit
import XCTest
@testable import Bookclub

private func validInvitationToken(_ suffix: String = "fixture") -> String {
    let prefixLength = max(0, InvitationTokenPolicy.minimumLength - suffix.count)
    return String(repeating: "a", count: prefixLength) + suffix
}

private func contractFixtureUUID(_ suffix: Int) -> String {
    String(format: "00000000-0000-4000-8000-%012d", suffix)
}

private func makeInvitationFixture(
    id: String,
    clubID: String = contractFixtureUUID(1),
    status: String,
    createdAt: String = "2026-08-23T00:00:00Z",
    expiresAt: String = "2026-08-30T00:00:00Z",
    acceptedMembershipID: String? = nil,
    closedAt: String? = nil,
    closeReason: String? = nil
) throws -> APIClubInvitation {
    let payload: [String: Any] = [
        "id": id,
        "clubId": clubID,
        "creatorMembershipId": contractFixtureUUID(3),
        "acceptedMembershipId": acceptedMembershipID ?? NSNull(),
        "expiresAt": expiresAt,
        "closedAt": closedAt ?? NSNull(),
        "closeReason": closeReason ?? NSNull(),
        "createdAt": createdAt,
        "status": status
    ]
    let data = try JSONSerialization.data(withJSONObject: payload, options: [])
    return try JSONDecoder().decode(APIClubInvitation.self, from: data)
}

private func makePageReactionFixture(
    id: String,
    page: Int,
    endPage: Int? = nil,
    visibility: String = "private",
    createdAt: String,
    text: String = "A page reaction"
) throws -> APIPageReaction {
    let payload: [String: Any] = [
        "reactionId": id,
        "ownerUserBookId": "user-book-1",
        "bookPage": page,
        "bookPageEnd": endPage ?? NSNull(),
        "content": ["kind": "text", "text": text],
        "visibility": visibility,
        "clubBookIds": [],
        "author": NSNull(),
        "createdAt": createdAt,
        "updatedAt": createdAt,
        "contentRestricted": false,
        "profileRestricted": false
    ]
    return try JSONDecoder().decode(
        APIPageReaction.self,
        from: JSONSerialization.data(withJSONObject: payload, options: [])
    )
}

@MainActor
final class BookclubTests: XCTestCase {
    func testClubReactionsCardCopyAndStaticLabelContrast() {
        let english = BookclubCopy(language: .englishUS)
        let portuguese = BookclubCopy(language: .portugueseBR)

        XCTAssertEqual(english.clubReactionsTitle, "Reactions")
        XCTAssertEqual(portuguese.clubReactionsTitle, "Reações")
        XCTAssertEqual(english.bookClubReactionsAction, "Club reactions")
        XCTAssertEqual(portuguese.bookClubReactionsAction, "Reações do clube")
        XCTAssertEqual(english.reactionsSeeAll, "See all")
        XCTAssertEqual(portuguese.reactionsSeeAll, "Ver todas")
        XCTAssertEqual(english.reactionsPass(1), "Reading pass 1")
        XCTAssertEqual(english.reactionsPass(2), "Reading pass 2")
        XCTAssertEqual(portuguese.reactionsPass(1), "Leitura 1")
        XCTAssertEqual(portuguese.reactionsPass(2), "Leitura 2")
        XCTAssertEqual(clubReactionLabelOpacity(reducingTransparency: false, highContrast: false), 0.96)
        XCTAssertEqual(clubReactionLabelOpacity(reducingTransparency: true, highContrast: false), 1)
        XCTAssertEqual(clubReactionLabelOpacity(reducingTransparency: false, highContrast: true), 1)
    }

    func testClubNotesCopyDoesNotExposeVaultLanguage() {
        let english = BookclubCopy(language: .englishUS)
        let portuguese = BookclubCopy(language: .portugueseBR)

        XCTAssertEqual(english.clubVaultTitle, "Notes")
        XCTAssertEqual(portuguese.clubVaultTitle, "Anotações")
        XCTAssertEqual(english.clubVaultLoading, "Loading notes")
        XCTAssertEqual(portuguese.clubVaultLoading, "Carregando anotações")
        XCTAssertEqual(english.clubVaultEmptyTitle, "No shared notes yet")
        XCTAssertEqual(portuguese.clubVaultEmptyTitle, "Ainda não há anotações compartilhadas")
        XCTAssertEqual(english.clubVaultEmptyBody, "Notes from this club appear here.")
        XCTAssertEqual(portuguese.clubVaultEmptyBody, "As anotações deste clube aparecem aqui.")
        XCTAssertFalse(english.clubVaultTitle.localizedCaseInsensitiveContains("vault"))
        XCTAssertFalse(portuguese.clubVaultTitle.localizedCaseInsensitiveContains("cofre"))
        XCTAssertFalse(english.clubBookInUseBody.localizedCaseInsensitiveContains("ClubBook"))
        XCTAssertFalse(portuguese.clubBookInUseBody.localizedCaseInsensitiveContains("ClubReading"))
    }

    func testClubVaultPersonalControlsUseContextualNoteAudienceAndSafeFallback() {
        let eligible = [
            ClubBookAudienceOption(clubID: "club-a", clubName: "Readers", clubBookID: "club-book-a", bookID: "book-1")
        ]

        XCTAssertEqual(
            clubVaultDefaultNoteAudience(options: eligible, currentClubBookID: "club-book-a"),
            .selectedClubs(["club-book-a"])
        )
        XCTAssertEqual(
            clubVaultDefaultNoteAudience(options: eligible, currentClubBookID: "club-book-closed"),
            .allClubs
        )
        XCTAssertEqual(
            clubVaultDefaultNoteAudience(options: [], currentClubBookID: "club-book-a"),
            .allClubs
        )
    }

    func testClubVaultNoteCopyKeepsExplicitSaveActionsLocalized() {
        let english = BookclubCopy(language: .englishUS)
        let portuguese = BookclubCopy(language: .portugueseBR)

        XCTAssertEqual(english.clubVaultAddNote, "Add note")
        XCTAssertEqual(portuguese.clubVaultAddNote, "Adicionar nota")
        XCTAssertEqual(english.clubVaultPersonalRatingTitle, "Your rating")
        XCTAssertEqual(portuguese.clubVaultPersonalRatingTitle, "Sua avaliação")
        XCTAssertEqual(english.bookNoteSave, "Save")
        XCTAssertEqual(portuguese.bookNoteSave, "Salvar")
        XCTAssertEqual(english.bookNoteSaved(for: english.bookNoteAudiencePrivate), "Note added for Everything private")
        XCTAssertEqual(portuguese.bookNoteSaved(for: portuguese.bookNoteAudiencePrivate), "Anotação adicionada para Tudo privado")
    }

    func testClubReadCategoryAndCompletedStateCopyStayDistinct() {
        let english = BookclubCopy(language: .englishUS)
        let portuguese = BookclubCopy(language: .portugueseBR)

        XCTAssertEqual(english.clubAddBookMode, "To read")
        XCTAssertEqual(portuguese.clubAddBookMode, "Para ler")
        XCTAssertEqual(english.clubPastReadsTitle, "Read")
        XCTAssertEqual(portuguese.clubPastReadsTitle, "Lidos")
        XCTAssertEqual(english.clubReadingFinished, "Finished")
        XCTAssertEqual(portuguese.clubReadingFinished, "Concluído")
        XCTAssertNotEqual(english.clubPastReadsTitle, english.clubReadingFinished)
        XCTAssertNotEqual(portuguese.clubPastReadsTitle, portuguese.clubReadingFinished)
    }

    func testSharedReadingCompletionCopyAndTransitionAreLocalized() {
        let english = BookclubCopy(language: .englishUS)
        let portuguese = BookclubCopy(language: .portugueseBR)

        XCTAssertEqual(english.sharedReadingCompletionTitle, "You finished together")
        XCTAssertEqual(portuguese.sharedReadingCompletionTitle, "Vocês concluíram juntos")
        XCTAssertEqual(english.sharedReadingCompletionDone, "Done")
        XCTAssertEqual(portuguese.sharedReadingCompletionDone, "Concluído")
        XCTAssertTrue(sharedReadingDidFinalize(previousState: .active, currentState: .finalized))
        XCTAssertTrue(sharedReadingDidFinalize(previousState: .unknown("future"), currentState: .finalized))
        XCTAssertFalse(sharedReadingDidFinalize(previousState: .finalized, currentState: .finalized))
        XCTAssertFalse(sharedReadingDidFinalize(previousState: .scheduled, currentState: .active))
    }

    func testClubServiceSharedRetainsViewerAnnotationsFromClubProjection() async throws {
        let service = try makeAuthService()
        let clubService = ClubService(client: service.apiClient)

        MockURLProtocol.requestHandler = { request in
            switch request.url?.path {
            case "/v1/clubs/club-1/club-books/book-1/shared":
                return (
                    try Self.emptyResponse(for: request, status: 200),
                    Data("[]".utf8)
                )
            case "/v1/clubs/club-1/club-books/book-1/annotations":
                return (
                    try Self.emptyResponse(for: request, status: 200),
                    Data(#"{"items":[{"annotationId":"annotation-viewer","author":{"membershipId":"membership-viewer","profile":{"userId":"user-viewer","displayName":"Viewer","image":null}},"text":"Shared by viewer","reaction":null,"page":4,"totalPagesSnapshot":100,"createdAt":"2026-09-04T00:00:00Z","updatedAt":"2026-09-04T00:00:00Z","visibility":"club","notesRestricted":false,"profileRestricted":false}],"page":1,"limit":100,"hasNextPage":false}"#.utf8)
                )
            default:
                XCTFail("Unexpected ClubBook request: \(request.url?.path ?? "missing")")
                throw URLError(.badServerResponse)
            }
        }
        defer { MockURLProtocol.requestHandler = nil }

        let entries = try await clubService.shared(clubID: "club-1", clubBookID: "book-1")

        XCTAssertEqual(entries.map(\.membershipId), ["membership-viewer"])
        XCTAssertEqual(entries[0].notes, ["Shared by viewer"])
        XCTAssertEqual(entries[0].annotations.map(\.annotationId), ["annotation-viewer"])
    }

    func testPersonalNotePrivacyCopyUsesThreeModesInBothLanguages() {
        let english = BookclubCopy(language: .englishUS)
        let portuguese = BookclubCopy(language: .portugueseBR)

        XCTAssertEqual(english.bookNoteAudienceAllClubs, "All clubs")
        XCTAssertEqual(english.bookNoteAudiencePrivate, "Everything private")
        XCTAssertEqual(english.bookNoteAudiencePerClub, "Per club")
        XCTAssertEqual(english.bookNoteAudienceAccessibility("Per club (2)"), "Note privacy: Per club (2)")
        XCTAssertEqual(portuguese.bookNoteAudienceAllClubs, "Todos os clubes")
        XCTAssertEqual(portuguese.bookNoteAudiencePrivate, "Tudo privado")
        XCTAssertEqual(portuguese.bookNoteAudiencePerClub, "Por clube")
        XCTAssertEqual(
            portuguese.bookNoteAudienceAccessibility("Por clube (2)"),
            "Privacidade da anotação: Por clube (2)"
        )
        XCTAssertNotEqual(english.bookNotePrivacySaved, portuguese.bookNotePrivacySaved)
        XCTAssertNotEqual(english.bookNotePrivacySaveFailed, portuguese.bookNotePrivacySaveFailed)
    }

    func testEveryContractAPIErrorCodeHasBilingualLocalizedCopy() {
        let fallback = "fallback"
        let english = BookclubCopy(language: .englishUS)
        let portuguese = BookclubCopy(language: .portugueseBR)

        for code in APIErrorCode.knownValues {
            let englishMessage = english.apiErrorMessage(code: code, fallback: fallback)
            let portugueseMessage = portuguese.apiErrorMessage(code: code, fallback: fallback)

            XCTAssertNotEqual(englishMessage, fallback, code)
            XCTAssertNotEqual(portugueseMessage, fallback, code)
            XCTAssertNotEqual(englishMessage, english.apiErrorUnknown, code)
            XCTAssertNotEqual(portugueseMessage, portuguese.apiErrorUnknown, code)
            XCTAssertFalse(englishMessage.contains(code), code)
            XCTAssertFalse(portugueseMessage.contains(code), code)
            XCTAssertNotEqual(englishMessage, portugueseMessage, code)
        }
    }

    func testUnknownAndMissingAPIErrorCodesUseSafeLocalizedFallbacks() {
        let fallback = "fallback"
        let english = BookclubCopy(language: .englishUS)
        let portuguese = BookclubCopy(language: .portugueseBR)

        XCTAssertEqual(english.apiErrorMessage(code: nil, fallback: fallback), fallback)
        XCTAssertEqual(portuguese.apiErrorMessage(code: nil, fallback: fallback), fallback)
        let unknownEnglish = english.apiErrorMessage(code: "FUTURE_CODE", fallback: fallback)
        let unknownPortuguese = portuguese.apiErrorMessage(code: "FUTURE_CODE", fallback: fallback)
        XCTAssertNotEqual(unknownEnglish, fallback)
        XCTAssertNotEqual(unknownPortuguese, fallback)
        XCTAssertEqual(unknownEnglish, english.apiErrorUnknown)
        XCTAssertEqual(unknownPortuguese, portuguese.apiErrorUnknown)
    }

    func testSharedReadingUpdateErrorMessageUsesLocalizedCodeCopy() {
        let error = APIClientError.http(
            status: 409,
            code: APIErrorCode(rawValue: "SHARED_READING_ROUND_GATE_OPEN"),
            message: "Every remaining Club Reading must be Read or Abandoned before early finalization."
        )
        let copy = BookclubCopy(language: .englishUS)

        XCTAssertEqual(
            sharedReadingUpdateErrorMessage(
                error,
                copy: copy,
                fallback: copy.sharedReadingUpdateFailed
            ),
            copy.apiErrorRoundGateOpen
        )
    }

    func testSharedReadingUpdateErrorMessageUsesLocalizedCodeCopyWhenServerReasonIsBlank() {
        let error = APIClientError.http(
            status: 409,
            code: APIErrorCode(rawValue: "SHARED_READING_ROUND_GATE_OPEN"),
            message: "  \n"
        )
        let copy = BookclubCopy(language: .portugueseBR)

        XCTAssertEqual(
            sharedReadingUpdateErrorMessage(
                error,
                copy: copy,
                fallback: copy.sharedReadingUpdateFailed
            ),
            copy.apiErrorRoundGateOpen
        )
    }
    func testLegalAccessUsesConfiguredPublicDestinations() throws {
        let configuration = LegalAccessConfiguration(infoDictionary: [
            "BOOKCLUB_PRIVACY_POLICY_URL": "https://bookclub.example/privacy",
            "BOOKCLUB_TERMS_URL": "https://bookclub.example/terms",
            "BOOKCLUB_SUPPORT_EMAIL": "support@bookclub.example"
        ])

        XCTAssertEqual(configuration.privacyPolicyURL?.absoluteString, "https://bookclub.example/privacy")
        XCTAssertEqual(configuration.termsURL?.absoluteString, "https://bookclub.example/terms")
        let supportURL = try XCTUnwrap(configuration.supportURL)
        let components = try XCTUnwrap(URLComponents(url: supportURL, resolvingAgainstBaseURL: false))
        XCTAssertEqual(components.scheme, "mailto")
        XCTAssertEqual(components.path, "support@bookclub.example")
        XCTAssertNil(components.query)
    }

    func testLegalAccessRejectsMissingUnexpandedOrPrivateDestinations() {
        for value in [
            "", "$(BOOKCLUB_PRIVACY_POLICY_URL)", "http://bookclub.example/privacy",
            "file:///private/privacy.html", "javascript:alert(1)",
            "https://name:password@bookclub.example/privacy",
            "https://bookclub.example/privacy?token=secret",
            "https://bookclub.example/privacy#draft", "https:///privacy"
        ] {
            let configuration = LegalAccessConfiguration(infoDictionary: [
                "BOOKCLUB_PRIVACY_POLICY_URL": value,
                "BOOKCLUB_TERMS_URL": value
            ])
            XCTAssertNil(configuration.privacyPolicyURL, "Unexpected privacy destination for \(value)")
            XCTAssertNil(configuration.termsURL, "Unexpected terms destination for \(value)")
        }
        let missing = LegalAccessConfiguration(infoDictionary: [:])
        XCTAssertNil(missing.privacyPolicyURL)
        XCTAssertNil(missing.termsURL)
        XCTAssertNil(missing.supportURL)
    }

    func testLegalSupportRejectsInjectedRecipientsAndMessageHeaders() {
        for value in [
            "", "$(BOOKCLUB_SUPPORT_EMAIL)", "not-an-email", "@bookclub.example",
            "support@bookclub.example?bcc=someone@else.example",
            "support@bookclub.example#fragment", "support@bookclub.example\r\nBcc: other@else.example",
            "support@bookclub.example,other@else.example",
            "support@bookclub.example;other@else.example",
            "support,other@bookclub.example", "support:other@bookclub.example",
            "support@bookclub.example."
        ] {
            let configuration = LegalAccessConfiguration(infoDictionary: ["BOOKCLUB_SUPPORT_EMAIL": value])
            XCTAssertNil(configuration.supportURL, "Unexpected support URL for \(value)")
        }
    }

    func testSafetyReportTargetsEncodeOnlyTheirContractFields() throws {
        let targets: [(SafetyReportTarget, String, Set<String>)] = [
            (
                .sharedNote(
                    clubID: contractFixtureUUID(10),
                    clubBookID: contractFixtureUUID(11),
                    membershipID: contractFixtureUUID(12),
                    annotationID: contractFixtureUUID(16)
                ),
                "shared_note",
                ["type", "clubId", "clubBookId", "membershipId", "annotationId"]
            ),
            (
                .pageReaction(
                    clubID: contractFixtureUUID(17),
                    clubBookID: contractFixtureUUID(18),
                    membershipID: contractFixtureUUID(19),
                    reactionID: contractFixtureUUID(20)
                ),
                "page_reaction",
                ["type", "clubId", "clubBookId", "membershipId", "reactionId"]
            ),
            (
                .memberProfile(
                    clubID: contractFixtureUUID(13),
                    membershipID: contractFixtureUUID(14)
                ),
                "member_profile",
                ["type", "clubId", "membershipId"]
            ),
            (
                .clubDetails(clubID: contractFixtureUUID(15)),
                "club_details",
                ["type", "clubId"]
            )
        ]

        for (target, type, keys) in targets {
            let object = try XCTUnwrap(
                JSONSerialization.jsonObject(
                    with: JSONEncoder().encode(target),
                    options: []
                ) as? [String: Any]
            )
            XCTAssertEqual(object["type"] as? String, type)
            XCTAssertEqual(Set(object.keys), keys)
        }
    }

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
            from: Data(#"{"id":"member-0","name":"Visible name","image":"https://example.com/member-visible.png"}"#.utf8)
        )
        XCTAssertFalse(unrestrictedUser.isRestricted)
        XCTAssertEqual(unrestrictedUser.name, "Visible name")
        XCTAssertEqual(unrestrictedUser.image, "https://example.com/member-visible.png")

        let unrestrictedShared = try JSONDecoder().decode(
            APIClubBookShared.self,
            from: Data(#"{"membershipId":"membership-0","user":{"id":"member-0","name":"Visible name","image":null},"rating":3.5,"notes":["visible note"],"trackedPages":90}"#.utf8)
        )
        XCTAssertFalse(unrestrictedShared.notesRestricted)
        XCTAssertEqual(unrestrictedShared.notes, ["visible note"])

        let metadataOnlyShared = try JSONDecoder().decode(
            APIClubBookShared.self,
            from: Data(#"{"membershipId":"membership-metadata","user":{"id":"member-metadata","name":"Metadata only","image":null},"rating":null,"trackedPages":0}"#.utf8)
        )
        XCTAssertEqual(metadataOnlyShared.notes, [])
        XCTAssertFalse(metadataOnlyShared.notesRestricted)

        let user = try JSONDecoder().decode(
            APIClubUser.self,
            from: Data(#"{"id":"member-1","name":"Hidden name","image":"https://example.com/member.png","isRestricted":true}"#.utf8)
        )
        XCTAssertNil(user.name)
        XCTAssertNil(user.image)
        XCTAssertTrue(user.isRestricted)

        let shared = try JSONDecoder().decode(
            APIClubBookShared.self,
            from: Data(#"{"membershipId":"membership-1","user":{"id":"member-1","name":"Hidden name","image":"https://example.com/member.png","isRestricted":true},"rating":4.0,"notes":["private note"],"trackedPages":120,"notesRestricted":true}"#.utf8)
        )
        XCTAssertEqual(shared.notes, [])
        XCTAssertNil(shared.user.name)
        XCTAssertNil(shared.user.image)
        XCTAssertTrue(shared.notesRestricted)
        XCTAssertEqual(try XCTUnwrap(shared.rating), 4.0)
        XCTAssertEqual(shared.trackedPages, 120)

        let annotation = try JSONDecoder().decode(
            APIClubBookAnnotation.self,
            from: Data(#"{"annotationId":"annotation-1","author":{"membershipId":"membership-1","profile":{"userId":"member-1","displayName":"Hidden name","image":"https://example.com/member.png"}},"text":null,"reaction":null,"page":null,"totalPagesSnapshot":null,"createdAt":"2026-09-01T00:00:00Z","updatedAt":"2026-09-01T00:00:00Z","visibility":"club","notesRestricted":true,"profileRestricted":true}"#.utf8)
        )
        XCTAssertEqual(annotation.membershipId, "membership-1")
        XCTAssertTrue(annotation.user.isRestricted)
        XCTAssertNil(annotation.user.name)

        let unrestrictedClub = try JSONDecoder().decode(
            APIClubSuccessResponse.self,
            from: Data(#"{"id":"club-1","name":"Readers","description":"Description","image":"image-ref","state":"open","allowsReadingImport":true,"closedAt":null,"createdAt":"2026-01-01T00:00:00Z","updatedAt":"2026-01-02T00:00:00Z","viewerMembership":{"id":"membership-1","role":"member","state":"active","joinedAt":"2026-01-01T00:00:00Z","blockedAt":null,"createdAt":"2026-01-01T00:00:00Z","updatedAt":"2026-01-01T00:00:00Z"},"availableActions":[]}"#.utf8)
        )
        XCTAssertFalse(unrestrictedClub.isRestricted)
        XCTAssertEqual(unrestrictedClub.description, "Description")
        XCTAssertEqual(unrestrictedClub.image, "image-ref")
    }

    func testConfigurationReadsAPIBaseURL() throws {
        let configuration = try AppConfiguration(infoDictionary: [
            "API_BASE_URL": "https://api.example.com",
            "APP_LINK_BASE_URL": "https://links.example.com"
        ])

        XCTAssertEqual(configuration.apiBaseURL.absoluteString, "https://api.example.com")
        XCTAssertEqual(configuration.appLinkBaseURL.absoluteString, "https://links.example.com")
    }

    func testConfigurationRejectsMissingAPIBaseURL() {
        XCTAssertThrowsError(try AppConfiguration(infoDictionary: [:])) { error in
            XCTAssertEqual(error as? AppConfigurationError, .missingAPIBaseURL)
        }
    }

    func testConfigurationRejectsNonHTTPURL() {
        XCTAssertThrowsError(try AppConfiguration(infoDictionary: [
            "API_BASE_URL": "ftp://example.com",
            "APP_LINK_BASE_URL": "https://links.example.com"
        ])) { error in
            XCTAssertEqual(
                error as? AppConfigurationError,
                .invalidAPIBaseURL("ftp://example.com")
            )
        }
    }

    func testClubBookStateDecodesKnownAndUnknownValues() throws {
        let decoder = JSONDecoder()

        XCTAssertEqual(
            try decoder.decode(ClubBookState.self, from: Data(#""available""#.utf8)),
            .available
        )
        XCTAssertEqual(
            try decoder.decode(ClubBookState.self, from: Data(#""archived""#.utf8)),
            .archived
        )
        XCTAssertEqual(
            try decoder.decode(ClubBookState.self, from: Data(#""past_read""#.utf8)),
            .pastRead
        )
        XCTAssertEqual(
            try decoder.decode(ClubBookState.self, from: Data(#""future_state""#.utf8)),
            .unknown("future_state")
        )
    }

    func testSharedReadingRoundStatePreservesUnknownValues() throws {
        let decoder = JSONDecoder()
        let encoder = JSONEncoder()

        let state = try decoder.decode(
            SharedReadingRoundState.self,
            from: Data(#""future_state""#.utf8)
        )

        XCTAssertEqual(state, .unknown("future_state"))
        XCTAssertEqual(try encoder.encode(state), Data(#""future_state""#.utf8))
    }

    func testSharedReadingDrawLandsOnEveryPossibleWinner() throws {
        let books = (1...5).map { "book-\($0)" }
        for winner in books {
            let plan = try XCTUnwrap(SharedReadingDrawPlan(bookIDs: books, winnerID: winner))
            XCTAssertGreaterThan(plan.landingIndex, books.count)
            XCTAssertEqual(plan.bookID(at: plan.landingIndex), winner)
            XCTAssertEqual(plan.winnerID, winner)
            XCTAssertEqual(plan.bookID(at: plan.landingIndex + 1), books[(books.firstIndex(of: winner)! + 1) % books.count])
        }
        let only = try XCTUnwrap(SharedReadingDrawPlan(bookIDs: ["only"], winnerID: "only"))
        XCTAssertEqual(only.landingIndex, 0)
        XCTAssertNil(SharedReadingDrawPlan(bookIDs: [], winnerID: "missing"))
        XCTAssertNil(SharedReadingDrawPlan(bookIDs: books, winnerID: "missing"))
    }

    func testSharedReadingPollPreviewUsesTheExactStableContractShortlist() {
        let available = (1...5).map { makeTestClubBook(id: contractFixtureUUID($0), state: "available") }
        let archived = makeTestClubBook(id: contractFixtureUUID(99), state: "archived")
        let candidates = SharedReadingPollSelection.candidates(from: [archived, available[0]] + available)
        XCTAssertEqual(candidates.map(\.id), Array(available.prefix(4)).map(\.id))
        XCTAssertTrue(SharedReadingPollSelection.candidates(from: []).isEmpty)
        XCTAssertEqual(SharedReadingPollSelection.candidates(from: [available[0]]).count, 1)
    }

    func testSharedReadingPollStatePreservesUnknownValues() throws {
        let decoder = JSONDecoder()
        let encoder = JSONEncoder()

        let state = try decoder.decode(
            SharedReadingPollState.self,
            from: Data(#""future_state""#.utf8)
        )

        XCTAssertEqual(state, .unknown("future_state"))
        XCTAssertEqual(try encoder.encode(state), Data(#""future_state""#.utf8))
    }

    func testSharedReadingStartActionIsAvailableForFutureScheduledRound() {
        let future = makeSharedReadingRound(
            state: .scheduled,
            startsAt: "2099-09-08T12:00:01Z"
        )

        XCTAssertTrue(sharedReadingRoundCanStart(future))
        XCTAssertFalse(sharedReadingRoundCanStart(makeSharedReadingRound(state: .active)))
    }

    func testImmediateRoundGuidesOnlyItsPendingViewerToPersonalSelection() {
        let membershipID = contractFixtureUUID(30)
        let pending = makeClubReading(
            id: contractFixtureUUID(31),
            membershipID: membershipID,
            outcome: nil,
            lifecycle: "pending"
        )
        let active = makeSharedReadingRound(
            state: .active,
            readings: [pending]
        )
        let scheduled = makeSharedReadingRound(
            state: .scheduled,
            readings: [pending]
        )

        XCTAssertTrue(sharedReadingRoundNeedsParticipantSelection(active, viewerMembershipID: membershipID))
        XCTAssertFalse(sharedReadingRoundNeedsParticipantSelection(active, viewerMembershipID: contractFixtureUUID(32)))
        XCTAssertFalse(sharedReadingRoundNeedsParticipantSelection(scheduled, viewerMembershipID: membershipID))
        XCTAssertFalse(
            sharedReadingRoundNeedsParticipantSelection(
                makeSharedReadingRound(
                    state: .active,
                    readings: [makeClubReading(
                        id: contractFixtureUUID(31),
                        membershipID: membershipID,
                        outcome: "read",
                        lifecycle: "pending"
                    )]
                ),
                viewerMembershipID: membershipID
            )
        )
    }

    func testSharedReadingSelectionMutationIDIsStablePerIntentAndDifferentAcrossChoices() {
        let readingID = contractFixtureUUID(33)
        let recordID = contractFixtureUUID(34)

        XCTAssertEqual(
            sharedReadingSelectionMutationKey(
                readingID: readingID,
                selection: .importExisting,
                recordID: recordID
            ),
            sharedReadingSelectionMutationKey(
                readingID: readingID,
                selection: .importExisting,
                recordID: recordID
            )
        )
        XCTAssertNotEqual(
            sharedReadingSelectionMutationKey(
                readingID: readingID,
                selection: .startNew,
                recordID: nil
            ),
            sharedReadingSelectionMutationKey(
                readingID: readingID,
                selection: .importExisting,
                recordID: recordID
            )
        )
    }

    func testPendingClubReadingIsNotPresentedAsNotStarted() {
        let pending = ClubBookParticipationPresentation.resolve(
            bookState: .available,
            activeReading: nil,
            latestReading: makeClubReading(outcome: nil, lifecycle: "pending"),
            personalStatus: nil
        )

        XCTAssertEqual(pending.status, .pending)
        XCTAssertNil(pending.action)
    }

    func testSharedReadingClubBooksPrioritizesAnActiveSelectionOverAPoll() {
        let clubID = contractFixtureUUID(1)
        let scheduled = makeSharedReadingRound(
            id: contractFixtureUUID(2),
            clubID: clubID,
            bookID: contractFixtureUUID(3),
            state: .scheduled
        )
        let active = makeSharedReadingRound(
            id: contractFixtureUUID(4),
            clubID: clubID,
            bookID: contractFixtureUUID(5),
            state: .active
        )
        let poll = makeSharedReadingPoll(clubID: clubID)

        XCTAssertEqual(
            SharedReadingClubBooksPresentation.resolve(
                rounds: [scheduled, active],
                polls: [poll],
                canManage: false,
                hasLoaded: true,
                isLoading: false,
                hasError: false
            ),
            .selected(roundID: active.id, clubBookID: active.clubBookId)
        )
    }

    func testSharedReadingClubBooksShowsRoleAppropriateEmptySelectionStates() {
        let poll = makeSharedReadingPoll()

        XCTAssertEqual(
            SharedReadingClubBooksPresentation.resolve(
                rounds: [],
                polls: [poll],
                canManage: false,
                hasLoaded: true,
                isLoading: false,
                hasError: false
            ),
            .voting(pollID: poll.id)
        )
        XCTAssertEqual(
            SharedReadingClubBooksPresentation.resolve(
                rounds: [],
                polls: [],
                canManage: true,
                hasLoaded: true,
                isLoading: false,
                hasError: false
            ),
            .managerSelection
        )
        XCTAssertEqual(
            SharedReadingClubBooksPresentation.resolve(
                rounds: [],
                polls: [],
                canManage: false,
                hasLoaded: true,
                isLoading: false,
                hasError: false
            ),
            .memberWaiting
        )
    }

    func testSharedReadingClubBooksFailsClosedUntilItsStateLoads() {
        XCTAssertEqual(
            SharedReadingClubBooksPresentation.resolve(
                rounds: [],
                polls: [],
                canManage: true,
                hasLoaded: false,
                isLoading: true,
                hasError: false
            ),
            .loading
        )
        XCTAssertEqual(
            SharedReadingClubBooksPresentation.resolve(
                rounds: [],
                polls: [],
                canManage: true,
                hasLoaded: false,
                isLoading: false,
                hasError: true
            ),
            .unavailable
        )
    }

    func testClubBookCollectionCompactsOnlyMultiBookShelvesIntoADeck() {
        XCTAssertEqual(ClubBookCollectionPresentation.resolve(bookCount: 0), .empty)
        XCTAssertEqual(ClubBookCollectionPresentation.resolve(bookCount: 1), .single)
        XCTAssertEqual(ClubBookCollectionPresentation.resolve(bookCount: 2), .deck)
        XCTAssertEqual(ClubBookCollectionPresentation.resolve(bookCount: 7), .deck)
    }

    func testClubBookDeckAssignsEveryBookAVisibleFanSlot() {
        for count in 2...9 {
            let offsets = (0..<count).map {
                BookclubBookDeck.horizontalOffset(index: $0, count: count)
            }
            XCTAssertEqual(Set(offsets).count, count, "Expected \(count) distinct cover slots")
        }
    }

    func testClubBookDeckUsesSymmetricEvenAndOddEmphasis() {
        assertDeckScales(count: 2, expected: [0.9, 0.9])
        assertDeckScales(count: 3, expected: [0.9, 1, 0.9])
        assertDeckScales(count: 4, expected: [0.9, 0.95, 0.95, 0.9])
        assertDeckScales(count: 5, expected: [0.9, 0.95, 1, 0.95, 0.9])
        assertDeckRotations(count: 2, expected: [-6, 6])
        assertDeckRotations(count: 3, expected: [-6, 0, 6])
        assertDeckRotations(count: 4, expected: [-8, -4, 4, 8])
        assertDeckRotations(count: 5, expected: [-6, -3, 0, 3, 6])
    }

    private func assertDeckScales(count: Int, expected: [CGFloat]) {
        for (index, expectedScale) in expected.enumerated() {
            XCTAssertEqual(
                BookclubBookDeck.scale(index: index, count: count),
                expectedScale,
                accuracy: 0.001
            )
        }
    }

    private func assertDeckRotations(count: Int, expected: [Double]) {
        for (index, expectedRotation) in expected.enumerated() {
            XCTAssertEqual(
                BookclubBookDeck.rotation(index: index, count: count).degrees,
                expectedRotation,
                accuracy: 0.001
            )
        }
    }

    func testResolvedClubReadingKeepsItsOutcomeAndNeverOffersASecondClubUse() {
        for (rawOutcome, expectedStatus) in [
            ("read", ClubBookParticipationPresentation.Status.read),
            ("abandoned", .abandoned),
            ("withdrawn", .withdrawn),
            ("future_outcome", .unknownOutcome)
        ] {
            let presentation = ClubBookParticipationPresentation.resolve(
                bookState: .available,
                activeReading: nil,
                latestReading: makeClubReading(outcome: rawOutcome),
                personalStatus: .completed
            )

            XCTAssertEqual(presentation.status, expectedStatus, rawOutcome)
            XCTAssertNil(presentation.action, rawOutcome)
        }
    }

    func testClubActivityProjectionKeepsOnlyEachMembersLatestOpenReading() {
        let memberID = contractFixtureUUID(3)
        let older = makeClubReading(
            id: contractFixtureUUID(10),
            membershipID: memberID,
            bookID: contractFixtureUUID(20),
            outcome: nil,
            startedAt: "2026-08-24T00:00:00Z"
        )
        let newer = makeClubReading(
            id: contractFixtureUUID(11),
            membershipID: memberID,
            bookID: contractFixtureUUID(21),
            outcome: nil,
            startedAt: "2026-08-25T00:00:00Z"
        )
        let resolved = makeClubReading(
            id: contractFixtureUUID(12),
            membershipID: contractFixtureUUID(4),
            bookID: contractFixtureUUID(22),
            outcome: "read",
            startedAt: "2026-08-26T00:00:00Z"
        )

        let projection = latestOpenClubReadingsByMembership([older, resolved, newer])

        XCTAssertEqual(projection.count, 1)
        XCTAssertEqual(projection[memberID]?.id, newer.id)
    }

    func testClubActivityProjectionExcludesSuspendedReadings() {
        let activeMemberID = contractFixtureUUID(3)
        let suspendedMemberID = contractFixtureUUID(4)
        let active = makeClubReading(
            id: contractFixtureUUID(10),
            membershipID: activeMemberID,
            outcome: nil
        )
        let suspended = makeClubReading(
            id: contractFixtureUUID(11),
            membershipID: suspendedMemberID,
            outcome: nil,
            lifecycle: "suspended"
        )

        let projection = latestOpenClubReadingsByMembership([active, suspended])

        XCTAssertEqual(Set(projection.keys), [activeMemberID])
        XCTAssertEqual(projection[activeMemberID]?.id, active.id)
    }

    func testSuspendedFreeChoiceReadingIsPausedAndResumable() {
        let suspended = makeClubReading(outcome: nil, lifecycle: "suspended")

        let presentation = ClubBookParticipationPresentation.resolve(
            bookState: .available,
            activeReading: nil,
            latestReading: suspended,
            personalStatus: .paused
        )

        XCTAssertEqual(presentation.status, .paused)
        XCTAssertEqual(presentation.action, .resume)
    }

    func testClubLeaderboardOffersEveryClubBookAsFilter() {
        let firstBook = makeTestClubBook(id: contractFixtureUUID(20), state: "available")
        let secondBook = makeTestClubBook(id: contractFixtureUUID(21), state: "available")
        let firstMember = makeTestMembership(id: contractFixtureUUID(3), role: "owner")
        let secondMember = makeTestMembership(id: contractFixtureUUID(4), role: "member")
        let blockedMember = makeTestMembership(
            id: contractFixtureUUID(5),
            role: "member",
            state: "blocked"
        )
        let memberships = [firstMember, secondMember, blockedMember]
        let onlyActiveReading = makeClubReading(
            membershipID: firstMember.id,
            bookID: firstBook.id,
            outcome: nil
        )

        let projection = ClubLeaderboardProjection.resolve(
            books: [firstBook, secondBook],
            readings: [onlyActiveReading],
            memberships: memberships,
            scope: nil
        )
        let inactiveBookProjection = ClubLeaderboardProjection.resolve(
            books: [firstBook, secondBook],
            readings: [onlyActiveReading],
            memberships: memberships,
            scope: secondBook.id
        )
        let noActiveReadersProjection = ClubLeaderboardProjection.resolve(
            books: [firstBook, secondBook],
            readings: [],
            memberships: memberships,
            scope: nil
        )

        XCTAssertEqual(projection.scopes.map(\.id), [firstBook.id, secondBook.id])
        XCTAssertTrue(projection.hasActiveReaders)
        XCTAssertEqual(projection.displayedRank(at: 0), 1)
        XCTAssertEqual(inactiveBookProjection.scopes.map(\.id), [firstBook.id, secondBook.id])
        XCTAssertEqual(inactiveBookProjection.rows.map(\.id), [firstMember.id, secondMember.id])
        XCTAssertEqual(inactiveBookProjection.rows.map(\.pages), [0, 0])
        XCTAssertFalse(inactiveBookProjection.hasActiveReaders)
        XCTAssertEqual(
            inactiveBookProjection.rows.indices.map { inactiveBookProjection.displayedRank(at: $0) },
            [0, 0]
        )
        XCTAssertEqual(noActiveReadersProjection.scopes.map(\.id), [firstBook.id, secondBook.id])
        XCTAssertEqual(noActiveReadersProjection.rows.map(\.id), [firstMember.id, secondMember.id])
        XCTAssertEqual(noActiveReadersProjection.rows.map(\.pages), [0, 0])
        XCTAssertFalse(noActiveReadersProjection.hasActiveReaders)
        XCTAssertEqual(
            noActiveReadersProjection.rows.indices.map { noActiveReadersProjection.displayedRank(at: $0) },
            [0, 0]
        )
    }

    func testClubBookPolicyTravelsFromListResultIntoSnapshot() throws {
        let result = try JSONDecoder().decode(
            APIClubBooksResponse.self,
            from: Data(#"{"clubBooks":[],"policy":{"maxAvailableClubBooks":7,"availableClubBooks":3}}"#.utf8)
        )
        let snapshot = ClubSnapshot(
            club: makeTestClub(viewerMembership: makeTestMembership(role: "owner")),
            memberships: [makeTestMembership(role: "owner")],
            membershipPolicy: nil,
            clubBookPolicy: result.policy,
            books: result.clubBooks,
            readings: []
        )

        XCTAssertEqual(snapshot.clubBookPolicy?.maxAvailableClubBooks, 7)
        XCTAssertEqual(snapshot.clubBookPolicy?.availableClubBooks, 3)
    }

    func testClubBookPolicyRecognizesOnlyACompleteFullCapacity() {
        XCTAssertTrue(
            ClubBookPolicy(maxAvailableClubBooks: 4, availableClubBooks: 4).isAtCapacity
        )
        XCTAssertTrue(
            ClubBookPolicy(maxAvailableClubBooks: 4, availableClubBooks: 5).isAtCapacity
        )
        XCTAssertFalse(
            ClubBookPolicy(maxAvailableClubBooks: 4, availableClubBooks: 3).isAtCapacity
        )
        XCTAssertFalse(
            ClubBookPolicy(maxAvailableClubBooks: nil, availableClubBooks: 4).isAtCapacity
        )
    }

    func testClubBooksResultFetchesEveryPageAndRetainsCapacityPolicy() async throws {
        let authService = try makeAuthService()
        try authService.apiClient.tokenStore.save("session-token-club-books-pages")
        let service = ClubService(client: authService.apiClient)
        let clubID = contractFixtureUUID(1)
        let firstBookID = contractFixtureUUID(20)
        let secondBookID = contractFixtureUUID(21)
        let firstBook = Self.clubBookJSON(id: firstBookID, clubID: clubID)
        let secondBook = Self.clubBookJSON(id: secondBookID, clubID: clubID)
        var requestCount = 0

        MockURLProtocol.requestHandler = { request in
            requestCount += 1
            XCTAssertEqual(request.url?.path, "/v1/clubs/\(clubID)/club-books")
            XCTAssertEqual(request.url?.query, "page=\(requestCount)&limit=100")
            let body: Data
            if requestCount == 1 {
                body = Data(#"{"page":1,"limit":100,"hasNextPage":true,"clubBooks":[\#(String(decoding: firstBook, as: UTF8.self))],"policy":{"maxAvailableClubBooks":7,"availableClubBooks":5}}"#.utf8)
            } else {
                body = Data(#"{"page":2,"limit":100,"hasNextPage":false,"clubBooks":[\#(String(decoding: secondBook, as: UTF8.self))],"policy":{"maxAvailableClubBooks":7,"availableClubBooks":5}}"#.utf8)
            }
            return (try Self.emptyResponse(for: request, status: 200), body)
        }
        defer { MockURLProtocol.requestHandler = nil }

        let result = try await service.clubBooksResult(clubID: clubID)

        XCTAssertEqual(result.clubBooks.map(\.id), [firstBookID, secondBookID])
        XCTAssertEqual(result.policy?.maxAvailableClubBooks, 7)
        XCTAssertEqual(result.policy?.availableClubBooks, 5)
    }

    func testClubSummaryPublishesEveryViewerBookConnectionNotOnlyHomeFocus() {
        let viewer = makeTestMembership(role: "member")
        let current = makeTestClubBook(id: contractFixtureUUID(20), state: "available")
        let paused = makeTestClubBook(id: contractFixtureUUID(21), state: "available")
        let resolved = makeTestClubBook(id: contractFixtureUUID(22), state: "archived")
        let withdrawn = makeTestClubBook(id: contractFixtureUUID(23), state: "archived")
        let pending = makeTestClubBook(id: contractFixtureUUID(24), state: "available")
        let snapshot = ClubSnapshot(
            club: makeTestClub(viewerMembership: viewer),
            memberships: [viewer],
            membershipPolicy: nil,
            books: [current, paused, resolved, withdrawn, pending],
            readings: [
                makeClubReading(
                    id: contractFixtureUUID(30),
                    membershipID: viewer.id,
                    bookID: current.id,
                    outcome: nil
                ),
                // The Club wire cannot expose a private ReadingRecord's paused status, so
                // this remains an open ClubReading even though it is no longer Home focus.
                makeClubReading(
                    id: contractFixtureUUID(31),
                    membershipID: viewer.id,
                    bookID: paused.id,
                    outcome: nil
                ),
                makeClubReading(
                    id: contractFixtureUUID(32),
                    membershipID: viewer.id,
                    bookID: resolved.id,
                    outcome: "read"
                ),
                makeClubReading(
                    id: contractFixtureUUID(33),
                    membershipID: viewer.id,
                    bookID: withdrawn.id,
                    outcome: "withdrawn"
                ),
                makeClubReading(
                    id: contractFixtureUUID(34),
                    membershipID: viewer.id,
                    bookID: pending.id,
                    outcome: nil,
                    lifecycle: "pending"
                )
            ]
        )

        let connections = Dictionary(
            uniqueKeysWithValues: snapshot.summary.bookConnections.map {
                ($0.bookID, $0.hasViewerReading)
            }
        )
        XCTAssertEqual(connections[current.book.id], true)
        XCTAssertEqual(connections[paused.book.id], true)
        XCTAssertEqual(connections[resolved.book.id], true)
        XCTAssertEqual(connections[withdrawn.book.id], false)
        XCTAssertEqual(connections[pending.book.id], false)
    }

    func testHomeClubCardSeparatesClosedAndOpenNoBookStates() {
        let reading = ClubReading(
            book: BookSummary(
                id: contractFixtureUUID(40),
                title: "The visible book",
                author: "A Reader",
                coverURL: nil,
                pageCount: 240
            ),
            targetPage: 240,
            readerPage: 80
        )
        let owner = makeTestMembership(role: "owner")
        let blockedOwner = makeTestMembership(role: "owner", state: "blocked")
        let member = makeTestMembership(role: "member")
        let closedOwner = ClubSummary(
            apiClub: makeTestClub(
                state: .closed,
                viewerMembership: owner,
                availableActions: [.reopen]
            ),
            memberCount: 3,
            reading: reading
        )
        let closedMember = ClubSummary(
            apiClub: makeTestClub(
                state: .closed,
                viewerMembership: member,
                availableActions: [.reopen]
            ),
            memberCount: 3,
            reading: nil
        )
        let closedBlockedOwner = ClubSummary(
            apiClub: makeTestClub(
                state: .closed,
                viewerMembership: blockedOwner,
                availableActions: [.reopen]
            ),
            memberCount: 3,
            reading: nil
        )
        let closedOwnerWithoutAction = ClubSummary(
            apiClub: makeTestClub(state: .closed, viewerMembership: owner),
            memberCount: 3,
            reading: nil
        )
        let openWithoutBook = ClubSummary(
            apiClub: makeTestClub(state: .open, viewerMembership: member),
            memberCount: 3,
            reading: nil
        )
        let openWithBook = ClubSummary(
            apiClub: makeTestClub(state: .open, viewerMembership: member),
            memberCount: 3,
            reading: reading
        )

        XCTAssertEqual(HomeClubCardContent.resolve(closedOwner), .closed(canReopen: true))
        XCTAssertEqual(HomeClubCardContent.resolve(closedMember), .closed(canReopen: false))
        XCTAssertEqual(HomeClubCardContent.resolve(closedBlockedOwner), .closed(canReopen: false))
        XCTAssertEqual(HomeClubCardContent.resolve(closedOwnerWithoutAction), .closed(canReopen: false))
        XCTAssertEqual(HomeClubCardContent.resolve(openWithoutBook), .noBook)
        XCTAssertEqual(HomeClubCardContent.resolve(openWithBook), .reading)
    }

    func testHomeClosedClubAndReopenConfirmationCopyIsLocalized() {
        let english = BookclubCopy(language: .englishUS)
        let portuguese = BookclubCopy(language: .portugueseBR)

        XCTAssertEqual(english.homeClubClosed, "This club is closed.")
        XCTAssertEqual(portuguese.homeClubClosed, "Este clube está fechado.")
        XCTAssertEqual(english.clubReopenTitle("After Hours"), "Reopen After Hours?")
        XCTAssertEqual(portuguese.clubReopenTitle("Depois da Meia-Noite"), "Reabrir Depois da Meia-Noite?")
    }

    func testHomeGreetingUsesActiveReadingAndFallsBackForWantToRead() {
        let english = BookclubCopy(language: .englishUS)
        let portuguese = BookclubCopy(language: .portugueseBR)
        let active = makeLibraryEntry(id: "active", status: .reading)
        let wantToRead = makeLibraryEntry(id: "next", status: nil)

        XCTAssertEqual(
            homeGreetingText(copy: english, readings: [active], hour: 20),
            "Back to A book?"
        )
        XCTAssertEqual(
            homeGreetingText(copy: portuguese, readings: [active], hour: 20),
            "Voltar para A book?"
        )
        XCTAssertEqual(
            homeGreetingText(copy: english, readings: [wantToRead], hour: 8),
            "Good morning"
        )
        XCTAssertEqual(
            homeGreetingText(copy: portuguese, readings: [wantToRead], hour: 14),
            "Boa tarde"
        )
    }

    func testClubBookManagementCapabilityRequiresMatchingActiveOwnerOrAdminAndOpenClub() {
        let available = makeTestClubBook(state: "available")
        let owner = makeTestMembership(role: "owner")
        let admin = makeTestMembership(role: "admin")
        let member = makeTestMembership(role: "member")

        XCTAssertTrue(
            ClubBookManagementCapability.canManage(
                club: makeTestClub(viewerMembership: owner),
                memberships: [owner]
            )
        )
        XCTAssertTrue(
            ClubBookManagementCapability.canManage(
                club: makeTestClub(viewerMembership: admin),
                memberships: [admin]
            )
        )
        XCTAssertFalse(
            ClubBookManagementCapability.canManage(
                club: makeTestClub(viewerMembership: member),
                memberships: [member]
            )
        )
        XCTAssertFalse(
            ClubBookManagementCapability.canManage(
                club: makeTestClub(state: .closed, viewerMembership: owner),
                memberships: [owner]
            )
        )
        XCTAssertFalse(
            ClubBookManagementCapability.canManage(
                club: makeTestClub(viewerMembership: owner),
                memberships: []
            )
        )
        XCTAssertFalse(
            ClubBookManagementCapability.canManage(
                club: makeTestClub(viewerMembership: owner),
                memberships: [makeTestMembership(role: "owner", state: "blocked")]
            )
        )

        let contradictoryRole = APIClubMembership(
            id: owner.id,
            role: "admin",
            state: "active",
            joinedAt: nil,
            blockedAt: nil,
            createdAt: owner.createdAt,
            updatedAt: owner.updatedAt,
            user: nil,
            availableActions: nil
        )
        XCTAssertFalse(
            ClubBookManagementCapability.canManage(
                club: makeTestClub(viewerMembership: owner),
                memberships: [contradictoryRole]
            )
        )
        XCTAssertFalse(
            ClubBookManagementCapability.canArchive(
                book: makeTestClubBook(state: "future_state"),
                snapshot: ClubSnapshot(
                    club: makeTestClub(viewerMembership: owner),
                    memberships: [owner],
                    membershipPolicy: nil,
                    books: [available],
                    readings: []
                )
            )
        )
    }

    func testArchivePreservesClubReadingsAndUsesOneMutationIDOnAmbiguousRetry() async {
        let owner = makeTestMembership(role: "owner")
        let book = makeTestClubBook(state: "available")
        let archived = makeTestClubBook(id: book.id, state: "archived")
        let reading = makeClubReading(bookID: book.id, outcome: nil)
        let snapshot = ClubSnapshot(
            club: makeTestClub(viewerMembership: owner),
            memberships: [owner],
            membershipPolicy: nil,
            books: [book],
            readings: [reading]
        )
        let archivedSnapshot = snapshot.replacingClubBook(archived, matching: book.id)!
        var attempts = 0
        var mutationIDs: [String] = []

        let coordinator = ClubBookManagementCoordinator(
            snapshot: snapshot,
            clubBookID: book.id,
            archive: { _, _, mutationID in
                attempts += 1
                mutationIDs.append(mutationID)
                if attempts == 1 { throw URLError(.timedOut) }
                return archived
            },
            unarchive: { _, _, _ in archived },
            delete: { _, _, _ in },
            refresh: { archivedSnapshot },
            idProvider: { "archive-retry-id" }
        )

        XCTAssertTrue(coordinator.requestArchiveConfirmation())
        await coordinator.confirm()
        XCTAssertEqual(coordinator.phase, .retryableFailure)
        XCTAssertEqual(coordinator.retryTarget, .mutation)
        await coordinator.retry()

        XCTAssertEqual(mutationIDs, ["archive-retry-id", "archive-retry-id"])
        XCTAssertEqual(coordinator.phase, .succeeded)
        XCTAssertEqual(coordinator.snapshot.books.first?.typedState, .archived)
        XCTAssertEqual(coordinator.snapshot.readings, [reading])
    }

    func testAcceptedArchiveRefreshRetryCompletesMutationAfterFreshSnapshot() async {
        let owner = makeTestMembership(role: "owner")
        let book = makeTestClubBook(state: "available")
        let archived = makeTestClubBook(id: book.id, state: "archived")
        let snapshot = ClubSnapshot(
            club: makeTestClub(viewerMembership: owner),
            memberships: [owner],
            membershipPolicy: nil,
            books: [book],
            readings: []
        )
        let archivedSnapshot = snapshot.replacingClubBook(archived, matching: book.id)!
        var refreshCount = 0
        var archiveCount = 0
        var events: [ClubBookManagementEvent] = []

        let coordinator = ClubBookManagementCoordinator(
            snapshot: snapshot,
            clubBookID: book.id,
            archive: { _, _, _ in
                archiveCount += 1
                return archived
            },
            unarchive: { _, _, _ in book },
            delete: { _, _, _ in },
            refresh: {
                refreshCount += 1
                if refreshCount == 1 { throw URLError(.timedOut) }
                return archivedSnapshot
            },
            announce: { events.append($0) },
            idProvider: { "archive-refresh-id" }
        )

        XCTAssertTrue(coordinator.requestArchiveConfirmation())
        await coordinator.confirm()

        XCTAssertEqual(coordinator.phase, .retryableFailure)
        XCTAssertEqual(coordinator.failure, .refresh)
        XCTAssertEqual(coordinator.retryTarget, .refresh)

        await coordinator.retry()

        XCTAssertEqual(coordinator.phase, .succeeded)
        XCTAssertEqual(coordinator.completionEvent, .archived)
        XCTAssertNil(coordinator.failure)
        XCTAssertEqual(coordinator.retryTarget, .none)
        XCTAssertNil(coordinator.intent)
        XCTAssertNil(coordinator.pendingMutationID)
        XCTAssertEqual(coordinator.currentBook?.typedState, .archived)
        XCTAssertEqual(archiveCount, 1)
        XCTAssertEqual(events, [.refreshFailed, .archived])
    }

    func testAcceptedUnarchiveRefreshRetryCompletesMutationAfterFreshSnapshot() async {
        let owner = makeTestMembership(role: "owner")
        let archived = makeTestClubBook(state: "archived")
        let available = makeTestClubBook(id: archived.id, state: "available")
        let snapshot = ClubSnapshot(
            club: makeTestClub(viewerMembership: owner),
            memberships: [owner],
            membershipPolicy: nil,
            books: [archived],
            readings: []
        )
        let availableSnapshot = snapshot.replacingClubBook(available, matching: archived.id)!
        var refreshCount = 0
        var unarchiveCount = 0
        var events: [ClubBookManagementEvent] = []

        let coordinator = ClubBookManagementCoordinator(
            snapshot: snapshot,
            clubBookID: archived.id,
            archive: { _, _, _ in archived },
            unarchive: { _, _, _ in
                unarchiveCount += 1
                return available
            },
            delete: { _, _, _ in },
            refresh: {
                refreshCount += 1
                if refreshCount == 1 { throw URLError(.timedOut) }
                return availableSnapshot
            },
            announce: { events.append($0) },
            idProvider: { "unarchive-refresh-id" }
        )

        XCTAssertTrue(coordinator.requestMakeAvailable())
        XCTAssertFalse(coordinator.canDismiss)
        await coordinator.executePending()

        XCTAssertEqual(coordinator.phase, .retryableFailure)
        XCTAssertEqual(coordinator.failure, .refresh)
        XCTAssertEqual(coordinator.retryTarget, .refresh)
        XCTAssertFalse(coordinator.canDismiss)

        await coordinator.retry()

        XCTAssertEqual(coordinator.phase, .succeeded)
        XCTAssertEqual(coordinator.completionEvent, .unarchived)
        XCTAssertNil(coordinator.failure)
        XCTAssertEqual(coordinator.retryTarget, .none)
        XCTAssertNil(coordinator.intent)
        XCTAssertNil(coordinator.pendingMutationID)
        XCTAssertTrue(coordinator.canDismiss)
        XCTAssertEqual(coordinator.currentBook?.typedState, .available)
        XCTAssertEqual(unarchiveCount, 1)
        XCTAssertEqual(events, [.refreshFailed, .unarchived])
    }

    func testCancellingClubBookConfirmationMakesNoRequest() {
        let owner = makeTestMembership(role: "owner")
        let book = makeTestClubBook(state: "available")
        let snapshot = ClubSnapshot(
            club: makeTestClub(viewerMembership: owner),
            memberships: [owner],
            membershipPolicy: nil,
            books: [book],
            readings: []
        )
        var requests = 0
        let coordinator = ClubBookManagementCoordinator(
            snapshot: snapshot,
            clubBookID: book.id,
            archive: { _, _, _ in requests += 1; return book },
            unarchive: { _, _, _ in requests += 1; return book },
            delete: { _, _, _ in requests += 1 },
            refresh: { snapshot },
            idProvider: { "cancel-id" }
        )

        XCTAssertTrue(coordinator.requestArchiveConfirmation())
        coordinator.cancel()
        XCTAssertEqual(requests, 0)
        XCTAssertEqual(coordinator.phase, .idle)
    }

    func testNewClubBookActionGetsADifferentMutationID() async {
        let owner = makeTestMembership(role: "owner")
        let available = makeTestClubBook(state: "available")
        let archived = makeTestClubBook(id: available.id, state: "archived")
        let availableSnapshot = ClubSnapshot(
            club: makeTestClub(viewerMembership: owner),
            memberships: [owner],
            membershipPolicy: nil,
            books: [available],
            readings: []
        )
        let archivedSnapshot = availableSnapshot.replacingClubBook(archived, matching: available.id)!
        var ids: [String] = []

        let archiveCoordinator = ClubBookManagementCoordinator(
            snapshot: availableSnapshot,
            clubBookID: available.id,
            archive: { _, _, id in ids.append(id); return archived },
            unarchive: { _, _, id in ids.append(id); return available },
            delete: { _, _, _ in },
            refresh: { archivedSnapshot },
            idProvider: { "archive-new-id" }
        )
        XCTAssertTrue(archiveCoordinator.requestArchiveConfirmation())
        await archiveCoordinator.confirm()

        let unarchiveCoordinator = ClubBookManagementCoordinator(
            snapshot: archivedSnapshot,
            clubBookID: available.id,
            archive: { _, _, id in ids.append(id); return archived },
            unarchive: { _, _, id in ids.append(id); return available },
            delete: { _, _, _ in },
            refresh: { availableSnapshot },
            idProvider: { "unarchive-new-id" }
        )
        await unarchiveCoordinator.makeAvailable()

        XCTAssertEqual(ids, ["archive-new-id", "unarchive-new-id"])
    }

    func testClubBookMutationRejectsAResponseForAnotherIdentity() async {
        let owner = makeTestMembership(role: "owner")
        let book = makeTestClubBook(state: "available")
        let other = makeTestClubBook(id: contractFixtureUUID(21), state: "archived")
        let snapshot = ClubSnapshot(
            club: makeTestClub(viewerMembership: owner),
            memberships: [owner],
            membershipPolicy: nil,
            books: [book],
            readings: []
        )
        let coordinator = ClubBookManagementCoordinator(
            snapshot: snapshot,
            clubBookID: book.id,
            archive: { _, _, _ in other },
            unarchive: { _, _, _ in other },
            delete: { _, _, _ in },
            refresh: { snapshot },
            idProvider: { "identity-id" }
        )

        XCTAssertTrue(coordinator.requestArchiveConfirmation())
        await coordinator.confirm()

        XCTAssertEqual(coordinator.failure, .responseMismatch)
        XCTAssertEqual(coordinator.currentBook?.id, book.id)
        XCTAssertEqual(coordinator.currentBook?.typedState, .available)
    }

    func testClubBookDeleteRemovesOnlyAfter204AndLeavesPersonalDataUntouched() async {
        let owner = makeTestMembership(role: "owner")
        let book = makeTestClubBook(state: "available")
        let reading = makeClubReading(bookID: book.id, outcome: "withdrawn")
        let snapshot = ClubSnapshot(
            club: makeTestClub(viewerMembership: owner),
            memberships: [owner],
            membershipPolicy: nil,
            books: [book],
            readings: [reading]
        )
        let personal = makeLibraryEntry(id: "personal-book", status: .reading)
        var deleteCompleted = false
        var removeCalled = false

        let coordinator = ClubBookManagementCoordinator(
            snapshot: snapshot,
            clubBookID: book.id,
            archive: { _, _, _ in book },
            unarchive: { _, _, _ in book },
            delete: { _, _, _ in deleteCompleted = true },
            refresh: { snapshot.removingClubBook(id: book.id) },
            removeBook: {
                XCTAssertTrue(deleteCompleted)
                removeCalled = true
            },
            idProvider: { "delete-id" }
        )

        XCTAssertTrue(coordinator.requestDeleteConfirmation())
        await coordinator.confirm()

        XCTAssertTrue(removeCalled)
        XCTAssertTrue(coordinator.snapshot.books.isEmpty)
        XCTAssertEqual(coordinator.snapshot.readings, [reading])
        XCTAssertEqual(personal.userBook.id, "personal-book")
        XCTAssertEqual(personal.record?.status, .reading)
    }

    func testClubBookDeleteKeepsRemovalAndDismissalUntilRefreshAndLibraryReloadSucceed() async {
        let owner = makeTestMembership(role: "owner")
        let book = makeTestClubBook(state: "available")
        let reading = makeClubReading(bookID: book.id, outcome: "withdrawn")
        let snapshot = ClubSnapshot(
            club: makeTestClub(viewerMembership: owner),
            memberships: [owner],
            membershipPolicy: nil,
            books: [book],
            readings: [reading]
        )
        let removedSnapshot = snapshot.removingClubBook(id: book.id)
        var refreshCount = 0
        var reloadCount = 0
        var removeCount = 0
        var installedSnapshots = 0

        let coordinator = ClubBookManagementCoordinator(
            snapshot: snapshot,
            clubBookID: book.id,
            archive: { _, _, _ in book },
            unarchive: { _, _, _ in book },
            delete: { _, _, _ in },
            refresh: {
                refreshCount += 1
                if refreshCount == 1 { throw URLError(.timedOut) }
                return removedSnapshot
            },
            installSnapshot: { _ in installedSnapshots += 1 },
            removeBook: { removeCount += 1 },
            reloadLibrary: {
                reloadCount += 1
                return reloadCount > 1
            },
            idProvider: { "delete-refresh-id" }
        )

        XCTAssertTrue(coordinator.requestDeleteConfirmation())
        await coordinator.confirm()

        XCTAssertEqual(coordinator.phase, .retryableFailure)
        XCTAssertEqual(coordinator.failure, .refresh)
        XCTAssertEqual(coordinator.retryTarget, .refresh)
        XCTAssertTrue(coordinator.requiresExplicitResolution)
        XCTAssertFalse(coordinator.canDismiss)
        XCTAssertEqual(removeCount, 0)
        XCTAssertEqual(installedSnapshots, 0)

        XCTAssertFalse(coordinator.cancel())
        XCTAssertEqual(coordinator.phase, .retryableFailure)
        XCTAssertEqual(coordinator.retryTarget, .refresh)
        XCTAssertFalse(coordinator.canDismiss)
        XCTAssertEqual(removeCount, 0)

        await coordinator.retry()

        XCTAssertEqual(coordinator.phase, .retryableFailure)
        XCTAssertEqual(coordinator.failure, .refresh)
        XCTAssertEqual(coordinator.retryTarget, .refresh)
        XCTAssertTrue(coordinator.requiresExplicitResolution)
        XCTAssertFalse(coordinator.canDismiss)
        XCTAssertEqual(removeCount, 0)
        XCTAssertEqual(installedSnapshots, 0)

        await coordinator.retry()

        XCTAssertEqual(coordinator.phase, .succeeded)
        XCTAssertEqual(coordinator.completionEvent, .deleted)
        XCTAssertNil(coordinator.failure)
        XCTAssertEqual(coordinator.retryTarget, .none)
        XCTAssertEqual(refreshCount, 3)
        XCTAssertEqual(reloadCount, 2)
        XCTAssertEqual(removeCount, 1)
        XCTAssertEqual(installedSnapshots, 1)
        XCTAssertTrue(coordinator.snapshot.books.isEmpty)
    }

    func testClubBookInUseKeepsBookAndOffersArchiveWithoutWithdrawalCopy() async {
        let owner = makeTestMembership(role: "owner")
        let book = makeTestClubBook(state: "available")
        let snapshot = ClubSnapshot(
            club: makeTestClub(viewerMembership: owner),
            memberships: [owner],
            membershipPolicy: nil,
            books: [book],
            readings: [makeClubReading(bookID: book.id, outcome: "withdrawn")]
        )
        var archiveCalls = 0
        let coordinator = ClubBookManagementCoordinator(
            snapshot: snapshot,
            clubBookID: book.id,
            archive: { _, _, _ in
                archiveCalls += 1
                return self.makeTestClubBook(id: book.id, state: "archived")
            },
            unarchive: { _, _, _ in book },
            delete: { _, _, _ in
                throw APIClientError.http(
                    status: 409,
                    code: APIErrorCode(rawValue: "CLUB_BOOK_IN_USE"),
                    message: "in use"
                )
            },
            refresh: { snapshot },
            idProvider: { "delete-in-use-id" }
        )

        XCTAssertTrue(coordinator.requestDeleteConfirmation())
        await coordinator.confirm()

        XCTAssertEqual(coordinator.failure, .inUse)
        XCTAssertEqual(coordinator.currentBook?.id, book.id)
        XCTAssertTrue(coordinator.canOfferArchiveAlternative)
        XCTAssertTrue(coordinator.requestArchiveAlternative())
        XCTAssertEqual(coordinator.intent, .archive)
        XCTAssertEqual(archiveCalls, 0)

        let copy = BookclubCopy(language: .englishUS)
        XCTAssertFalse(copy.clubBookInUseBody.localizedCaseInsensitiveContains("withdraw"))
    }

    func testClubBookCapacityCopyUsesReturnedPolicyValues() {
        let copy = BookclubCopy(language: .englishUS)
        let policy = ClubBookPolicy(maxAvailableClubBooks: 9, availableClubBooks: 2)
        let message = copy.clubBookManagementFailure(.limitReached, policy: policy)

        XCTAssertTrue(message.contains("2"))
        XCTAssertTrue(message.contains("9"))
    }

    func testClubBookAddConflictUsesExplicitFullMessage() {
        let copy = BookclubCopy(language: .englishUS)
        let full = APIClientError.http(
            status: 409,
            code: .known("CLUB_BOOK_LIMIT_REACHED"),
            message: "The Club has reached its available Book limit."
        )
        let otherConflict = APIClientError.http(
            status: 409,
            code: .known("IDEMPOTENCY_KEY_REUSED"),
            message: "Mutation key was already used."
        )

        XCTAssertEqual(clubBookAddErrorMessage(for: full, copy: copy), copy.clubBookFull)
        XCTAssertEqual(clubBookAddErrorMessage(for: otherConflict, copy: copy), copy.apiErrorRequestAlreadyUsed)
    }

    func testClubBookLimitCopyIsBilingualAndKeepsOperationalGuidanceSeparate() {
        let english = BookclubCopy(language: .englishUS)
        let portuguese = BookclubCopy(language: .portugueseBR)

        XCTAssertEqual(english.clubBookLimitTitle, "More books, soon")
        XCTAssertEqual(portuguese.clubBookLimitTitle, "Mais livros, em breve")
        XCTAssertTrue(english.clubBookLimitBody.contains("up to 4"))
        XCTAssertTrue(english.clubBookLimitBody.contains("already finished"))
        XCTAssertTrue(portuguese.clubBookLimitBody.contains("4 livros"))
        XCTAssertTrue(portuguese.clubBookLimitBody.contains("já terminou"))
        XCTAssertTrue(english.clubBookLimitTiming.contains("Finish the current reading"))
        XCTAssertTrue(portuguese.clubBookLimitTiming.contains("Termine a leitura atual"))
        XCTAssertTrue(english.clubBookLimitTiming.contains("Paid memberships are coming soon"))
        XCTAssertTrue(portuguese.clubBookLimitTiming.contains("Assinaturas pagas chegam em breve"))
        XCTAssertEqual(english.clubBookFull, "This club is full. Archive a book before adding another.")
        XCTAssertEqual(portuguese.clubBookFull, "Este clube está cheio. Arquive um livro antes de adicionar outro.")
    }

    func testClubCreateLimitAndOtherFailuresUseLocalizedCodeCopy() {
        let english = BookclubCopy(language: .englishUS)
        let portuguese = BookclubCopy(language: .portugueseBR)
        let limit = APIClientError.http(
            status: 422,
            code: .known("USER_CLUB_LIMIT_REACHED"),
            message: "Club limit reached."
        )
        let otherFailure = APIClientError.http(
            status: 500,
            code: .known("INTERNAL_SERVER_ERROR"),
            message: "Try again later."
        )

        XCTAssertEqual(
            clubCreateErrorMessage(for: limit, copy: english),
            "You have reached your club limit."
        )
        XCTAssertEqual(
            clubCreateErrorMessage(for: limit, copy: portuguese),
            "Você atingiu o limite de clubes."
        )
        XCTAssertEqual(clubCreateErrorMessage(for: otherFailure, copy: english), english.apiErrorInternal)
    }

    func testClubsTabCreateAndEnterActionsUseFreeLimitAtTwoLoadedClubs() {
        XCTAssertFalse(isClubCreationBlockedByFreeLimit(clubCount: 0))
        XCTAssertFalse(isClubCreationBlockedByFreeLimit(clubCount: 1))
        XCTAssertTrue(isClubCreationBlockedByFreeLimit(clubCount: 2))
        XCTAssertTrue(isClubCreationBlockedByFreeLimit(clubCount: 3))
    }

    func testClubLimitSheetCopyIsBilingualAndOptimistic() {
        let english = BookclubCopy(language: .englishUS)
        let portuguese = BookclubCopy(language: .portugueseBR)

        XCTAssertEqual(english.clubLimitSheetTitle, "Two clubs, for now")
        XCTAssertEqual(portuguese.clubLimitSheetTitle, "Dois clubes, por enquanto")
        XCTAssertTrue(english.clubLimitSheetBody.contains("Free tier"))
        XCTAssertTrue(portuguese.clubLimitSheetBody.contains("plano gratuito"))
        XCTAssertTrue(english.clubLimitSheetTiming.contains("coming soon"))
        XCTAssertTrue(portuguese.clubLimitSheetTiming.contains("em breve"))
        XCTAssertEqual(english.clubLimitSheetCTA, "Got it")
        XCTAssertEqual(portuguese.clubLimitSheetCTA, "Entendi")
        XCTAssertEqual(english.clubLimitSheetTag, "Coming soon")
        XCTAssertEqual(portuguese.clubLimitSheetTag, "Em breve")
    }

    func testClubBookServiceEpochFenceKeepsPreMutationLoadsAndLetsPostMutationDetailWin() throws {
        let service = ClubService(client: try makeAuthService().apiClient)
        let owner = makeTestMembership(role: "owner")
        let book = makeTestClubBook(state: "available")
        let archived = makeTestClubBook(id: book.id, state: "archived")
        let reading = makeClubReading(bookID: book.id, outcome: nil)
        let club = makeTestClub(viewerMembership: owner)

        func snapshot(
            books: [APIClubBook],
            epoch: UInt64,
            generation: UInt64? = nil
        ) -> ClubSnapshot {
            ClubSnapshot(
                club: club,
                memberships: [owner],
                membershipPolicy: nil,
                clubBookLoadEpoch: epoch,
                clubBookLoadGeneration: generation,
                books: books,
                readings: [reading]
            )
        }

        _ = service.store(snapshot(books: [book], epoch: 0))
        let preMutationEpoch = service.clubBookLoadEpoch(for: club.id)
        _ = try XCTUnwrap(service.adoptReturnedClubBook(archived, clubID: club.id))

        let fenced = service.store(snapshot(books: [book], epoch: preMutationEpoch))
        XCTAssertEqual(fenced.books.first?.typedState, .archived)

        let postMutationEpoch = service.clubBookLoadEpoch(for: club.id)
        let olderPostMutationLoad = service.beginClubBookCollectionLoad(for: club.id)
        let newerPostMutationLoad = service.beginClubBookCollectionLoad(for: club.id)
        let postMutation = service.store(
            snapshot(
                books: [book],
                epoch: postMutationEpoch,
                generation: newerPostMutationLoad
            )
        )
        _ = service.store(
            snapshot(
                books: [archived],
                epoch: postMutationEpoch,
                generation: olderPostMutationLoad
            )
        )
        XCTAssertEqual(postMutation.books.first?.typedState, .available)
        XCTAssertEqual(service.snapshot(for: club.id)?.books.first?.typedState, .available)
        let detailProjection = ClubDetailProjection()
        detailProjection.apply(postMutation)
        XCTAssertEqual(detailProjection.books.first?.typedState, .available)
        XCTAssertEqual(detailProjection.readings, [reading])

        let preDeleteLoad = service.beginClubBookCollectionLoad(for: club.id)
        let preDeleteEpoch = service.clubBookLoadEpoch(for: club.id)
        _ = service.adoptDeletedClubBook(clubID: club.id, clubBookID: book.id)
        XCTAssertTrue(
            service.store(
                snapshot(
                    books: [book],
                    epoch: preDeleteEpoch,
                    generation: preDeleteLoad
                )
            ).books.isEmpty
        )

        let postDeleteEpoch = service.clubBookLoadEpoch(for: club.id)
        let olderPostDeleteLoad = service.beginClubBookCollectionLoad(for: club.id)
        let newerPostDeleteLoad = service.beginClubBookCollectionLoad(for: club.id)
        XCTAssertTrue(
            service.store(
                snapshot(
                    books: [],
                    epoch: postDeleteEpoch,
                    generation: newerPostDeleteLoad
                )
            ).books.isEmpty
        )
        XCTAssertTrue(
            service.store(
                snapshot(
                    books: [book],
                    epoch: postDeleteEpoch,
                    generation: olderPostDeleteLoad
                )
            ).books.isEmpty
        )
        XCTAssertTrue(service.snapshot(for: club.id)?.books.isEmpty == true)
    }

    func testAdoptingFinishedClubBookReleasesCapacityBeforeAFailedRefresh() throws {
        let service = ClubService(client: try makeAuthService().apiClient)
        let owner = makeTestMembership(role: "owner")
        let available = makeTestClubBook(state: "available")
        let finished = makeTestClubBook(id: available.id, state: "past_read")
        let club = makeTestClub(viewerMembership: owner)
        let snapshot = ClubSnapshot(
            club: club,
            memberships: [owner],
            membershipPolicy: nil,
            clubBookPolicy: ClubBookPolicy(maxAvailableClubBooks: 4, availableClubBooks: 4),
            books: [available],
            readings: []
        )

        _ = service.store(snapshot)
        let adopted = try XCTUnwrap(service.adoptReturnedClubBook(finished, clubID: club.id))

        XCTAssertEqual(adopted.books.first?.typedState, .pastRead)
        XCTAssertEqual(adopted.clubBookPolicy?.availableClubBooks, 3)
        XCTAssertTrue(adopted.clubBookPolicy?.isAtCapacity == false)
        // A failed follow-up collection must leave the accepted terminal projection
        // available for the next render and retry path.
        XCTAssertEqual(service.snapshot(for: club.id)?.books.first?.typedState, .pastRead)
        XCTAssertEqual(service.snapshot(for: club.id)?.clubBookPolicy?.availableClubBooks, 3)
    }

    func testDirectUnarchiveKeepsMutationIDAcrossAmbiguousRetryAndBlocksDismissal() async {
        let owner = makeTestMembership(role: "owner")
        let archived = makeTestClubBook(state: "archived")
        let available = makeTestClubBook(id: archived.id, state: "available")
        let snapshot = ClubSnapshot(
            club: makeTestClub(viewerMembership: owner),
            memberships: [owner],
            membershipPolicy: nil,
            books: [archived],
            readings: []
        )
        let availableSnapshot = snapshot.replacingClubBook(available, matching: archived.id)!
        var attempts = 0
        var mutationIDs: [String] = []

        let coordinator = ClubBookManagementCoordinator(
            snapshot: snapshot,
            clubBookID: archived.id,
            archive: { _, _, _ in archived },
            unarchive: { _, _, mutationID in
                attempts += 1
                mutationIDs.append(mutationID)
                if attempts == 1 { throw URLError(.timedOut) }
                return available
            },
            delete: { _, _, _ in },
            refresh: { availableSnapshot },
            idProvider: { "direct-unarchive-id" }
        )

        XCTAssertTrue(coordinator.requestMakeAvailable())
        XCTAssertEqual(coordinator.phase, .unarchiving)
        XCTAssertFalse(coordinator.canDismiss)
        await coordinator.executePending()

        XCTAssertEqual(coordinator.retryTarget, .mutation)
        XCTAssertFalse(coordinator.canDismiss)
        XCTAssertEqual(coordinator.pendingMutationID, "direct-unarchive-id")
        await coordinator.retry()

        XCTAssertEqual(mutationIDs, ["direct-unarchive-id", "direct-unarchive-id"])
        XCTAssertEqual(coordinator.phase, .succeeded)
        XCTAssertEqual(coordinator.snapshot.books.first?.typedState, .available)
    }

    func testInUseResolutionSurvivesRefreshFailureAndRetryOffersArchiveOnly() async {
        let owner = makeTestMembership(role: "owner")
        let book = makeTestClubBook(state: "available")
        let snapshot = ClubSnapshot(
            club: makeTestClub(viewerMembership: owner),
            memberships: [owner],
            membershipPolicy: nil,
            books: [book],
            readings: [makeClubReading(bookID: book.id, outcome: nil)]
        )
        var refreshCount = 0
        var deleteCount = 0
        let coordinator = ClubBookManagementCoordinator(
            snapshot: snapshot,
            clubBookID: book.id,
            archive: { _, _, _ in self.makeTestClubBook(id: book.id, state: "archived") },
            unarchive: { _, _, _ in book },
            delete: { _, _, _ in
                deleteCount += 1
                throw APIClientError.http(
                    status: 409,
                    code: APIErrorCode(rawValue: "CLUB_BOOK_IN_USE"),
                    message: "in use"
                )
            },
            refresh: {
                refreshCount += 1
                if refreshCount == 1 { throw URLError(.timedOut) }
                return snapshot
            },
            idProvider: { "in-use-refresh-id" }
        )

        XCTAssertTrue(coordinator.requestDeleteConfirmation())
        await coordinator.confirm()
        XCTAssertEqual(deleteCount, 1)
        XCTAssertEqual(coordinator.failure, .refresh)
        XCTAssertEqual(coordinator.resolutionFailure, .inUse)
        XCTAssertEqual(coordinator.retryTarget, .refresh)

        await coordinator.retry()
        XCTAssertEqual(coordinator.failure, .inUse)
        XCTAssertEqual(coordinator.resolutionFailure, .inUse)
        XCTAssertTrue(coordinator.canOfferArchiveAlternative)
        XCTAssertEqual(deleteCount, 1)
        XCTAssertEqual(coordinator.currentBook?.id, book.id)
    }

    func testConfigurationRejectsMissingAppLinkBaseURL() {
        XCTAssertThrowsError(try AppConfiguration(infoDictionary: [
            "API_BASE_URL": "https://api.example.com"
        ])) { error in
            XCTAssertEqual(error as? AppConfigurationError, .missingAppLinkBaseURL)
        }
    }

    func testConfigurationRejectsUntrustedAppLinkBaseURL() {
        for value in [
            "http://links.example.com",
            "https:///invite",
            "https://user:password@links.example.com",
            "https://links.example.com/invite?token=secret",
            "https://links.example.com/#fragment"
        ] {
            XCTAssertThrowsError(try AppConfiguration(infoDictionary: [
                "API_BASE_URL": "https://api.example.com",
                "APP_LINK_BASE_URL": value
            ])) { error in
                XCTAssertEqual(error as? AppConfigurationError, .invalidAppLinkBaseURL(value))
            }
        }
    }

    func testConfigurationAllowsAnAppLinkBasePathWhileTrustingItsAuthority() throws {
        let configuration = try AppConfiguration(infoDictionary: [
            "API_BASE_URL": "https://api.example.com",
            "APP_LINK_BASE_URL": "https://links.example.com/auth"
        ])

        XCTAssertEqual(configuration.appLinkBaseURL.absoluteString, "https://links.example.com/auth")
        XCTAssertEqual(
            AppDeepLink(
                url: URL(string: "https://links.example.com/invite?token=invite-token-aaaaaaaaaaaaaaaaaaaa")!,
                allowedHTTPSBaseURL: configuration.appLinkBaseURL
            ),
            .clubInvitation(token: "invite-token-aaaaaaaaaaaaaaaaaaaa")
        )
    }

    func testInvitationIssueCapabilityAllowsActiveOwnerWhenMembershipIsFull() {
        let club = makeTestClub(
            viewerMembership: makeTestMembership(role: "owner"),
            availableActions: []
        )
        let fullPolicy = ClubMembershipPolicy(maxMembershipsPerClub: 5, totalMemberships: 5)
        let snapshot = ClubSnapshot(
            club: club,
            memberships: [makeTestMembership(role: "owner")],
            membershipPolicy: fullPolicy,
            books: [],
            readings: []
        )

        XCTAssertTrue(ClubAccess.canIssueInvitation(club: snapshot.club))
    }

    func testInvitationIssueCapabilityAllowsActiveAdminWithoutMembershipPolicy() {
        let club = makeTestClub(viewerMembership: makeTestMembership(role: "admin"))

        XCTAssertTrue(ClubAccess.canIssueInvitation(club: club))
    }

    func testInvitationIssueCapabilityRequiresActiveOwnerOrAdminInOpenClub() {
        let member = makeTestMembership(role: "member")

        XCTAssertFalse(
            ClubAccess.canIssueInvitation(
                club: makeTestClub(viewerMembership: member)
            )
        )
        XCTAssertFalse(
            ClubAccess.canIssueInvitation(
                club: makeTestClub(viewerMembership: makeTestMembership(role: "owner", state: "blocked"))
            )
        )
        XCTAssertFalse(
            ClubAccess.canIssueInvitation(
                club: makeTestClub(viewerMembership: makeTestMembership(role: "admin", state: "inactive"))
            )
        )
        XCTAssertFalse(
            ClubAccess.canIssueInvitation(
                club: makeTestClub(state: .closed, viewerMembership: makeTestMembership(role: "owner"))
            )
        )
    }

    func testInvitationIssueCapabilityFailsClosedWithoutViewerMembership() {
        XCTAssertFalse(ClubAccess.canIssueInvitation(club: makeTestClub()))
        XCTAssertFalse(ClubAccess.canIssueInvitation(club: nil))
    }

    func testBookSearchDescriptionRemovesHTMLMarkup() {
        let description = BookDescriptionFormatter.plainText(
            from: "<p>A <b>bold</b> idea.<br><i>Keep reading.</i></p>"
        )

        XCTAssertEqual(description, "A bold idea.\n\nKeep reading.")
    }

    func testSelectingAnotherTabClearsSearchBookDetailRoute() {
        var navigation = AppShellNavigationState(
            selectedTab: .search,
            path: [.searchBook("google-volume-id")]
        )

        navigation.selectTab(.library)

        XCTAssertEqual(navigation.selectedTab, .library)
        XCTAssertTrue(navigation.path.isEmpty)
    }

    func testSelectingCurrentTabReturnsToItsRoot() {
        var navigation = AppShellNavigationState(
            selectedTab: .clubs,
            path: [
                .club("club-id"),
                .sharedReading("club-id")
            ]
        )

        navigation.selectTab(.clubs)

        XCTAssertEqual(navigation.selectedTab, .clubs)
        XCTAssertTrue(navigation.path.isEmpty)
    }

    func testAuthorResultsMatchTheStructuredAuthorInsteadOfLooseSearchHits() throws {
        let matching = try makeSearchItem(
            externalID: "matching-author",
            authors: ["José Saramago"]
        )
        let unrelated = try makeSearchItem(
            externalID: "unrelated-author",
            authors: ["José Silva"]
        )

        XCTAssertTrue(matching.matchesAuthor("Jose Saramago"))
        XCTAssertFalse(unrelated.matchesAuthor("Jose Saramago"))
    }

    func testSearchRecognizesBooksAlreadyInLibraryAfterStoreRefresh() throws {
        let item = try makeSearchItem(externalID: "existing-book")
        let entry = makeLibraryEntry(id: "existing-book", status: nil)
        let store = LibraryStore(books: [entry])
        let model = SearchViewModel(libraryStore: store)

        XCTAssertTrue(model.isAdded(item))

        store.books = []
        XCTAssertFalse(model.isAdded(item))

        store.books = [entry]
        XCTAssertTrue(model.isAdded(item))
    }

    func testSearchMatchesLibraryByCatalogueBookID() throws {
        let item = try makeSearchItem(
            externalID: "search-external-id",
            bookID: "catalogue-book"
        )
        let entry = makeLibraryEntry(
            id: "user-book",
            status: nil,
            externalID: "library-external-id",
            bookID: "catalogue-book"
        )
        let model = SearchViewModel(libraryStore: LibraryStore(books: [entry]))

        XCTAssertTrue(model.isAdded(item))
    }

    func testSearchRetiresAddedOverlayAfterLibraryHandoffAndDeletion() throws {
        let item = try makeSearchItem(
            externalID: "existing-book",
            bookID: "catalogue-book"
        )
        let entry = makeLibraryEntry(
            id: "user-book",
            status: nil,
            externalID: "existing-book",
            bookID: "catalogue-book"
        )
        let store = LibraryStore()
        let model = SearchViewModel(libraryStore: store)
        model.addedIDs.insert(item.id)
        model.addedBook = entry.userBook
        _ = store.insert(entry.userBook)

        _ = model.consumeAddedBook()
        XCTAssertFalse(model.addedIDs.contains(item.id))
        XCTAssertTrue(model.isAdded(item))

        store.books = []
        XCTAssertFalse(model.isAdded(item))
    }

    func testSearchSerializesAddsUntilTheFirstBookIsHandedToShell() async throws {
        let first = try makeSearchItem(externalID: "first-book")
        let second = try makeSearchItem(externalID: "second-book")
        let firstGate = InvitationAcceptanceGate()
        let secondGate = InvitationAcceptanceGate()
        let requestCounter = RequestCounter()
        let requestStarted = expectation(description: "first add started")
        let secondRequestStarted = expectation(description: "second add started")
        let authService = try makeAuthService()

        MockURLProtocol.asyncRequestHandler = { request in
            XCTAssertEqual(request.url?.path, "/v1/user-books")
            let requestNumber = await requestCounter.next()
            if requestNumber == 1 {
                requestStarted.fulfill()
                await firstGate.wait()
            } else {
                secondRequestStarted.fulfill()
                await secondGate.wait()
            }
            return (
                try Self.emptyResponse(for: request, status: 201),
                Self.userBookResponseData(
                    externalID: requestNumber == 1 ? "first-book" : "second-book"
                )
            )
        }
        defer { MockURLProtocol.asyncRequestHandler = nil }

        let model = SearchViewModel(service: BookSearchService(client: authService.apiClient))
        model.add(first, language: .englishUS)
        await fulfillment(of: [requestStarted], timeout: 1)

        XCTAssertTrue(model.isAdding(first))
        model.add(second, language: .englishUS)
        XCTAssertFalse(model.isAdding(second))
        XCTAssertTrue(model.isAddingAny)

        await firstGate.open()
        for _ in 0..<100 where model.addedBook == nil {
            try? await Task.sleep(for: .milliseconds(10))
        }

        let requestCount = await requestCounter.count()
        XCTAssertEqual(requestCount, 1)
        XCTAssertEqual(model.addedBook?.book.externalId, "first-book")
        XCTAssertTrue(model.isAddingAny)

        // A second tap stays blocked while the shell still owns the first handoff.
        model.add(second, language: .englishUS)
        XCTAssertFalse(model.isAdding(second))
        let requestCountBeforeConsumption = await requestCounter.count()
        XCTAssertEqual(requestCountBeforeConsumption, 1)

        // Simulate AppShell consuming its one-slot handoff. A new add is enabled only
        // after that slot is cleared.
        let handedOff = model.consumeAddedBook()
        XCTAssertEqual(handedOff?.book.externalId, "first-book")
        XCTAssertFalse(model.isAddingAny)
        model.add(second, language: .englishUS)
        await fulfillment(of: [secondRequestStarted], timeout: 1)
        XCTAssertTrue(model.isAdding(second))

        await secondGate.open()
        for _ in 0..<100 where model.addedBook == nil {
            try? await Task.sleep(for: .milliseconds(10))
        }
        XCTAssertEqual(model.addedBook?.book.externalId, "second-book")
        XCTAssertTrue(model.isAddingAny)
        _ = model.consumeAddedBook()
        XCTAssertFalse(model.isAddingAny)
    }

    func testSearchIgnoresOldFirstPageFailureAfterAReplacementQuery() async throws {
        let gateA = InvitationAcceptanceGate()
        let gateB = InvitationAcceptanceGate()
        let requestAStarted = expectation(description: "search A started")
        let requestBStarted = expectation(description: "search B started")
        let authService = try makeAuthService()

        MockURLProtocol.asyncRequestHandler = { request in
            let query = URLComponents(url: try XCTUnwrap(request.url), resolvingAgainstBaseURL: false)
                .flatMap { $0.queryItems?.first(where: { $0.name == "query" })?.value }
            switch query {
            case "old query":
                requestAStarted.fulfill()
                await gateA.wait()
                throw URLError(.notConnectedToInternet)
            case "new query":
                requestBStarted.fulfill()
                await gateB.wait()
                return (
                    try Self.emptyResponse(for: request, status: 200),
                    Data(#"{"items":[],"page":1,"hasNextPage":false}"#.utf8)
                )
            default:
                XCTFail("Unexpected search query")
                return (
                    try Self.emptyResponse(for: request, status: 500),
                    Data()
                )
            }
        }
        defer { MockURLProtocol.asyncRequestHandler = nil }

        let model = SearchViewModel(service: BookSearchService(client: authService.apiClient))
        model.term = "old query"
        model.submit(language: .englishUS)
        await fulfillment(of: [requestAStarted], timeout: 1)

        model.term = "new query"
        model.submit(language: .englishUS)
        await fulfillment(of: [requestBStarted], timeout: 1)
        XCTAssertTrue(model.isSearching)

        await gateA.open()
        try await Task.sleep(for: .milliseconds(50))
        XCTAssertTrue(model.isSearching)
        XCTAssertEqual(model.submittedTerm, "")
        XCTAssertNil(model.errorMessage)
        XCTAssertTrue(model.results.isEmpty)

        await gateB.open()
        for _ in 0..<100 where model.isSearching {
            try? await Task.sleep(for: .milliseconds(10))
        }
        XCTAssertFalse(model.isSearching)
        XCTAssertEqual(model.submittedTerm, "new query")
        XCTAssertNil(model.errorMessage)
    }

    func testPendingMutationJournalSurvivesRestartWithExactSafeFieldsAndPhase() throws {
        let persistence = InMemoryPendingMutationJournalDataStore()
        let safeIntent = PendingMutationIntentDescriptor.searchAdd(
            itemID: "search-item-1",
            externalID: "google-book-123"
        )
        let now = Date(timeIntervalSince1970: 1_000)
        let journal = KeychainPendingMutationJournal(dataStore: persistence, maxEntries: 2) { now }

        journal.save(mutationID: "mutation-a", intent: safeIntent, accountID: "account-a", createdAt: now)
        journal.mark(mutationID: "mutation-a", intent: safeIntent, accountID: "account-a", phase: .retryable)
        let recovered = try XCTUnwrap(journal.recoverableIntents(accountID: "account-a").first)
        XCTAssertEqual(recovered.operation, "user-book.add")
        XCTAssertEqual(recovered.target, "search-item-1")
        XCTAssertEqual(recovered.payload, "google-book-123")
        XCTAssertEqual(recovered.mutationID, "mutation-a")
        XCTAssertEqual(recovered.createdAt, now)
        XCTAssertEqual(recovered.phase, .retryable)

        XCTAssertTrue(
            String(decoding: try XCTUnwrap(persistence.data), as: UTF8.self)
                .contains("google-book-123")
        )

        let restarted = KeychainPendingMutationJournal(dataStore: persistence, maxEntries: 2) { now }
        XCTAssertEqual(restarted.mutationID(for: safeIntent, accountID: "account-a"), "mutation-a")
        restarted.mark(mutationID: "mutation-a", intent: safeIntent, accountID: "account-a", phase: .completed)
        XCTAssertEqual(
            restarted.latest(for: safeIntent, accountID: "account-a")?.phase,
            .completed
        )
        XCTAssertTrue(restarted.recoverableIntents(accountID: "account-a").isEmpty)
        XCTAssertFalse(
            String(decoding: try XCTUnwrap(persistence.data), as: UTF8.self)
                .contains("invite-token-must-stay-memory-only")
        )
    }

    func testReadingStartDescriptorRetainsPreviousRecordIdentity() {
        let firstPass = PendingMutationIntentDescriptor.library(key: "reading-start:book-1")
        let replacementPass = PendingMutationIntentDescriptor.library(
            key: "reading-start:book-1:record-7"
        )

        XCTAssertEqual(firstPass?.operation, "reading.start")
        XCTAssertEqual(firstPass?.target, "book-1")
        XCTAssertNil(firstPass?.payload)
        XCTAssertEqual(replacementPass?.operation, "reading.start")
        XCTAssertEqual(replacementPass?.target, "book-1")
        XCTAssertEqual(replacementPass?.payload, "record-7")
        XCTAssertNotEqual(firstPass, replacementPass)
    }

    func testAnnotationMutationDescriptorsClassifyTextAndIDsSeparately() {
        let create = PendingMutationIntentDescriptor.library(
            key: "user-book-annotation-create:book-1:private:thought"
        )
        XCTAssertEqual(create?.operation, "user-book.annotation.create")
        XCTAssertEqual(create?.target, "book-1")
        XCTAssertEqual(create?.payload, "private:thought")
        XCTAssertEqual(create?.classification, .sensitive)

        let deletion = PendingMutationIntentDescriptor.library(
            key: "user-book-annotation-delete:book-1:annotation-7"
        )
        XCTAssertEqual(deletion?.operation, "user-book.annotation.delete")
        XCTAssertEqual(deletion?.target, "book-1")
        XCTAssertEqual(deletion?.payload, "annotation-7")
        XCTAssertEqual(deletion?.classification, .safe)
    }

    func testSensitiveMutationDescriptorNeverReachesProtectedJournal() throws {
        let persistence = InMemoryPendingMutationJournalDataStore()
        let sensitive = PendingMutationIntentDescriptor.sensitive(
            operation: "invitation.accept",
            target: "invitation-token",
            payload: "invite-token-must-stay-memory-only"
        )
        let journal = KeychainPendingMutationJournal(dataStore: persistence)
        journal.save(
            mutationID: "mutation-secret",
            intent: sensitive,
            accountID: "account-a",
            createdAt: Date(timeIntervalSince1970: 1_000)
        )
        XCTAssertNil(persistence.data)
        XCTAssertNil(journal.mutationID(for: sensitive, accountID: "account-a"))
    }

    func testExpiredMutationRequiresExplicitReconciliationBeforeNewID() throws {
        let persistence = InMemoryPendingMutationJournalDataStore()
        let intent = PendingMutationIntentDescriptor.searchAdd(itemID: "item-1", externalID: "book-1")
        var current = Date(timeIntervalSince1970: 1_000)
        let journal = KeychainPendingMutationJournal(
            dataStore: persistence,
            now: { current }
        )
        journal.save(mutationID: "old-id", intent: intent, accountID: "account-a", createdAt: current)
        current = current.addingTimeInterval(KeychainPendingMutationJournal.maxAge + 1)

        XCTAssertTrue(journal.isExpired(intent: intent, accountID: "account-a"))
        XCTAssertNil(journal.mutationID(for: intent, accountID: "account-a"))
        XCTAssertEqual(journal.expiredIntents(accountID: "account-a").first?.phase, .expired)

        journal.reconcileExpired(
            intent: intent,
            accountID: "account-a",
            newMutationID: "new-id",
            createdAt: current
        )
        XCTAssertEqual(journal.mutationID(for: intent, accountID: "account-a"), "new-id")
    }

    func testExpiredCorrectionPairStaysRetainedUntilExplicitRetry() throws {
        let persistence = InMemoryPendingMutationJournalDataStore()
        let now = Date(timeIntervalSince1970: 1_000)
        let journal = KeychainPendingMutationJournal(dataStore: persistence, maxEntries: 2) { now }
        let deletion = PendingMutationIntentDescriptor(
            operation: "reading.correction.delete", target: "record-old", payload: "book-1"
        )
        let replacement = PendingMutationIntentDescriptor(
            operation: "reading.correction.start", target: "book-1", payload: "record-old"
        )
        journal.save(mutationID: "delete-id", intent: deletion, accountID: "account-a", createdAt: now)
        journal.save(mutationID: "replacement-id", intent: replacement, accountID: "account-a", createdAt: now)
        journal.mark(mutationID: "delete-id", intent: deletion, accountID: "account-a", phase: .completed)
        journal.mark(mutationID: "replacement-id", intent: replacement, accountID: "account-a", phase: .expired)

        let terminal = PendingMutationIntentDescriptor.searchAdd(itemID: "terminal", externalID: "book-terminal")
        journal.save(mutationID: "terminal-id", intent: terminal, accountID: "account-a", createdAt: now)
        XCTAssertEqual(
            journal.latest(for: replacement, accountID: "account-a")?.phase,
            .expired
        )
        XCTAssertEqual(
            journal.latest(for: deletion, accountID: "account-a")?.phase,
            .completed
        )
    }

    func testCompletedCorrectionPairIsEvictedAsAGroup() throws {
        let persistence = InMemoryPendingMutationJournalDataStore()
        let now = Date(timeIntervalSince1970: 1_000)
        let journal = KeychainPendingMutationJournal(dataStore: persistence, maxEntries: 4)
        let oldDeletion = PendingMutationIntentDescriptor(
            operation: "reading.correction.delete", target: "record-old", payload: "book-1"
        )
        let oldReplacement = PendingMutationIntentDescriptor(
            operation: "reading.correction.start", target: "book-1", payload: "record-old"
        )
        let newDeletion = PendingMutationIntentDescriptor(
            operation: "reading.correction.delete", target: "record-new", payload: "book-1"
        )
        let newReplacement = PendingMutationIntentDescriptor(
            operation: "reading.correction.start", target: "book-1", payload: "record-new"
        )
        journal.save(mutationID: "old-delete", intent: oldDeletion, accountID: "account-a", createdAt: now)
        journal.save(mutationID: "old-replacement", intent: oldReplacement, accountID: "account-a", createdAt: now)
        journal.save(mutationID: "new-delete", intent: newDeletion, accountID: "account-a", createdAt: now)
        journal.save(mutationID: "new-replacement", intent: newReplacement, accountID: "account-a", createdAt: now)
        journal.mark(mutationID: "new-delete", intent: newDeletion, accountID: "account-a", phase: .completed)
        journal.mark(mutationID: "new-replacement", intent: newReplacement, accountID: "account-a", phase: .completed)

        let terminal = PendingMutationIntentDescriptor.searchAdd(itemID: "terminal", externalID: "book-terminal")
        journal.save(mutationID: "terminal", intent: terminal, accountID: "account-a", createdAt: now)

        XCTAssertNil(journal.latest(for: oldReplacement, accountID: "account-a"))
        XCTAssertNil(journal.latest(for: oldDeletion, accountID: "account-a"))
        XCTAssertNil(journal.latest(for: newReplacement, accountID: "account-a"))
        XCTAssertNil(journal.latest(for: newDeletion, accountID: "account-a"))
    }

    func testExpiredLibraryActionRefreshesBeforeMintingAFreshMutationID() async throws {
        let tokenStore = InMemoryTokenStore()
        try tokenStore.save("session-token-expired-library-action")
        let authService = try makeAuthService(tokenStore: tokenStore)
        let entry = makeLibraryEntry(id: "expired-library-action", status: nil)
        let persistence = InMemoryPendingMutationJournalDataStore()
        var current = Date(timeIntervalSince1970: 1_000)
        let journal = KeychainPendingMutationJournal(dataStore: persistence, now: { current })
        let scope = PendingMutationAccountScope(accountID: "account-a", journal: journal)
        let intent = PendingMutationIntentDescriptor.library(key: "reading-start:expired-library-action:new")!
        journal.save(mutationID: "expired-id", intent: intent, accountID: "account-a", createdAt: current)
        current = current.addingTimeInterval(KeychainPendingMutationJournal.maxAge + 1)
        let store = LibraryStore(
            service: UserBookService(client: authService.apiClient),
            books: [entry],
            pendingMutationJournal: journal,
            pendingMutationAccountScope: scope
        )

        do {
            _ = try await store.startReading(id: entry.id)
            XCTFail("An expired mutation must require reconciliation")
        } catch is PendingMutationExpiredError {
            // The stale id is blocked before any POST.
        }
        XCTAssertTrue(store.mutationReconciliationRequired)

        let userBookObject = String(
            decoding: Self.userBookResponseData(externalID: entry.id),
            as: UTF8.self
        ).replacingOccurrences(of: "user-book-expired-library-action", with: entry.id)
        let userBookList = Data(
            ("{\"items\":[" + userBookObject + "],\"page\":1,\"hasNextPage\":false}").utf8
        )
        var postedMutationID: String?
        MockURLProtocol.requestHandler = { request in
            switch request.url?.path {
            case "/v1/user-books":
                return (try Self.emptyResponse(for: request, status: 200), userBookList)
            case "/v1/reading-records":
                return (
                    try Self.emptyResponse(for: request, status: 200),
                    Data(#"{"items":[],"page":1,"hasNextPage":false}"#.utf8)
                )
            case "/v1/user-books/expired-library-action/reading-records":
                let body = try XCTUnwrap(MockURLProtocol.bodyData(for: request))
                let payload = try XCTUnwrap(JSONSerialization.jsonObject(with: body) as? [String: String])
                postedMutationID = payload["clientMutationId"]
                return (
                    try Self.emptyResponse(for: request, status: 201),
                    Data(#"{"id":"record-after-reconciliation","userBookId":"expired-library-action","status":"reading","currentPage":0,"totalPagesSnapshot":100,"startedAt":"2026-08-03T00:00:00Z","completedAt":null,"updatedAt":"2026-08-03T00:00:00Z","book":{"id":"book-expired-library-action","source":"google_books","externalId":"expired-library-action","title":"A book","subtitle":null,"description":null,"authors":["An author"],"pageCount":100,"publisher":"Publisher","publishedDate":null,"mainCategory":null,"categories":[],"coverImageUrl":null,"language":"en","averageRating":null,"ratingsCount":null}}"#.utf8)
                )
            default:
                XCTFail("Unexpected request: \(request.url?.path ?? "missing path")")
                throw URLError(.badURL)
            }
        }
        defer { MockURLProtocol.requestHandler = nil }

        let reconciled = await store.reconcileExpiredMutations()
        XCTAssertTrue(reconciled)
        XCTAssertFalse(store.mutationReconciliationRequired)
        _ = try await store.startReading(id: entry.id)

        XCTAssertNotEqual(postedMutationID, "expired-id")
        XCTAssertEqual(journal.latest(for: intent, accountID: "account-a")?.phase, .completed)
    }

    func testExpiredReconciliationPreservesAnUnrelatedInFlightMutationID() async throws {
        let tokenStore = InMemoryTokenStore()
        try tokenStore.save("session-token-inflight-reconciliation")
        let authService = try makeAuthService(tokenStore: tokenStore)
        let entry = makeLibraryEntry(id: "inflight-library-action", status: nil)
        let persistence = InMemoryPendingMutationJournalDataStore()
        let journal = KeychainPendingMutationJournal(dataStore: persistence)
        let scope = PendingMutationAccountScope(accountID: "account-a", journal: journal)
        let store = LibraryStore(
            service: UserBookService(client: authService.apiClient),
            books: [entry],
            pendingMutationJournal: journal,
            pendingMutationAccountScope: scope
        )
        let postGate = InvitationAcceptanceGate()
        let postStarted = expectation(description: "reading start is in flight")
        var postedMutationID: String?
        let userBookObject = String(
            decoding: Self.userBookResponseData(externalID: entry.id),
            as: UTF8.self
        ).replacingOccurrences(of: "user-book-inflight-library-action", with: entry.id)
        let userBookList = Data(
            ("{\"items\":[" + userBookObject + "],\"page\":1,\"hasNextPage\":false}").utf8
        )
        MockURLProtocol.asyncRequestHandler = { request in
            switch request.url?.path {
            case "/v1/user-books":
                return (try Self.emptyResponse(for: request, status: 200), userBookList)
            case "/v1/reading-records":
                return (
                    try Self.emptyResponse(for: request, status: 200),
                    Data(#"{"items":[],"page":1,"hasNextPage":false}"#.utf8)
                )
            case "/v1/user-books/inflight-library-action/reading-records":
                let body = try XCTUnwrap(MockURLProtocol.bodyData(for: request))
                let payload = try XCTUnwrap(JSONSerialization.jsonObject(with: body) as? [String: String])
                postedMutationID = payload["clientMutationId"]
                postStarted.fulfill()
                await postGate.wait()
                return (
                    try Self.emptyResponse(for: request, status: 201),
                    Data(#"{"id":"record-inflight","userBookId":"inflight-library-action","status":"reading","currentPage":0,"totalPagesSnapshot":100,"startedAt":"2026-08-03T00:00:00Z","completedAt":null,"updatedAt":"2026-08-03T00:00:00Z","book":{"id":"book-inflight-library-action","source":"google_books","externalId":"inflight-library-action","title":"A book","subtitle":null,"description":null,"authors":["An author"],"pageCount":100,"publisher":"Publisher","publishedDate":null,"mainCategory":null,"categories":[],"coverImageUrl":null,"language":"en","averageRating":null,"ratingsCount":null}}"#.utf8)
                )
            default:
                XCTFail("Unexpected request: \(request.url?.path ?? "missing path")")
                throw URLError(.badURL)
            }
        }
        defer { MockURLProtocol.asyncRequestHandler = nil }

        let pendingStart = Task { try await store.startReading(id: entry.id) }
        await fulfillment(of: [postStarted], timeout: 1)
        let reconciled = await store.reconcileExpiredMutations()
        XCTAssertTrue(reconciled)
        await postGate.open()
        _ = try await pendingStart.value

        let intent = PendingMutationIntentDescriptor.library(key: "reading-start:inflight-library-action:new")!
        XCTAssertEqual(journal.latest(for: intent, accountID: "account-a")?.phase, .completed)
        XCTAssertNotNil(postedMutationID)
    }

    func testPendingMutationAccountScopeClearsOldAccountOnRebindAndSignOut() throws {
        let persistence = InMemoryPendingMutationJournalDataStore()
        let intent = PendingMutationIntentDescriptor.searchAdd(itemID: "item-1", externalID: "book-1")
        let journal = KeychainPendingMutationJournal(dataStore: persistence)
        let scope = PendingMutationAccountScope(journal: journal)

        scope.bind("account-a")
        journal.save(
            mutationID: "account-a-id",
            intent: intent,
            accountID: "account-a",
            createdAt: Date()
        )
        scope.bind("account-b")
        XCTAssertNil(journal.mutationID(for: intent, accountID: "account-a"))

        journal.save(
            mutationID: "account-b-id",
            intent: intent,
            accountID: "account-b",
            createdAt: Date()
        )
        scope.bind(nil)
        XCTAssertNil(journal.mutationID(for: intent, accountID: "account-b"))
    }

    func testSignInValidationRequiresEmailAndPassword() {
        let model = AccountViewModel()

        XCTAssertFalse(model.validateSignIn())
        XCTAssertEqual(model.validationMessage, "Enter a valid email, like you@example.com.")
        XCTAssertEqual(model.invalidField, .email)

        model.email = "reader@example.com"
        XCTAssertFalse(model.validateSignIn())
        XCTAssertEqual(model.validationMessage, "Enter your password.")
        XCTAssertEqual(model.invalidField, .password)

        model.password = "correct-horse"
        XCTAssertTrue(model.validateSignIn())
        XCTAssertNil(model.validationMessage)
        XCTAssertNil(model.invalidField)
    }

    func testCreateAccountValidationChecksMatchingPassword() {
        let model = AccountViewModel()
        model.name = "Alex Reader"
        model.email = "reader@example.com"
        model.password = "correct-horse"
        model.confirmPassword = "different-password"

        XCTAssertFalse(model.validateCreateAccount())
        XCTAssertEqual(model.validationMessage, "The passwords don't match.")
        XCTAssertEqual(model.invalidField, .confirmPassword)

        model.confirmPassword = model.password
        XCTAssertTrue(model.validateCreateAccount())
    }

    func testPasswordResetRequestsLinkAndUsesNonEnumeratingSuccessMessage() async throws {
        let authService = try makeAuthService()
        MockURLProtocol.requestHandler = { request in
            XCTAssertEqual(request.httpMethod, "POST")
            XCTAssertEqual(request.url?.path, "/v1/auth/password-reset")
            XCTAssertNil(request.value(forHTTPHeaderField: "Authorization"))

            let body = try XCTUnwrap(MockURLProtocol.bodyData(for: request))
            let json = try XCTUnwrap(
                JSONSerialization.jsonObject(with: body) as? [String: String]
            )
            XCTAssertEqual(json["email"], "reader@example.com")

            return (try Self.emptyResponse(for: request, status: 202), Data())
        }
        defer { MockURLProtocol.requestHandler = nil }

        let model = AccountViewModel(authService: authService)
        model.email = " Reader@Example.COM "

        let resetRequested = await model.requestPasswordReset()
        XCTAssertTrue(resetRequested)
        XCTAssertEqual(
            model.infoMessage,
            "If an account exists for this address, a reset link is on its way."
        )
        XCTAssertFalse(model.isSubmitting)
    }

    func testPasswordResetFailureProjectsLocalizedActionableNoticeAndStopsSubmitting() async throws {
        let authService = try makeAuthService()
        MockURLProtocol.requestHandler = { request in
            XCTAssertEqual(request.httpMethod, "POST")
            XCTAssertEqual(request.url?.path, "/v1/auth/password-reset")
            let response = try XCTUnwrap(
                HTTPURLResponse(
                    url: try XCTUnwrap(request.url),
                    statusCode: 429,
                    httpVersion: nil,
                    headerFields: ["Content-Type": "application/json"]
                )
            )
            let body = try JSONSerialization.data(
                withJSONObject: [
                    "code": "TOO_MANY_REQUESTS",
                    "message": "Try again later."
                ]
            )
            return (response, body)
        }
        defer { MockURLProtocol.requestHandler = nil }

        let model = AccountViewModel(authService: authService)
        model.email = "reader@example.com"

        let requested = await model.requestPasswordReset(language: .portugueseBR)
        XCTAssertFalse(requested)
        XCTAssertEqual(
            model.validationMessage,
            BookclubCopy(language: .portugueseBR).apiErrorTooManyRequests
        )
        XCTAssertNil(model.invalidField)
        XCTAssertFalse(model.isSubmitting)
    }

    func testPasswordResetSameTokenReplacementStartsFreshLifetime() {
        let model = AccountViewModel()
        let firstGeneration = model.beginPasswordReset(token: "same-token")
        model.password = "password-a"
        model.confirmPassword = "password-a"
        model.resetPasswordSucceeded = true
        model.infoMessage = BookclubCopy(language: .englishUS).resetPasswordSuccess

        let replacementGeneration = model.replacePasswordReset(token: "same-token")

        XCTAssertNotEqual(replacementGeneration, firstGeneration)
        XCTAssertEqual(model.password, "")
        XCTAssertEqual(model.confirmPassword, "")
        XCTAssertFalse(model.resetPasswordSucceeded)
        XCTAssertNil(model.infoMessage)
        XCTAssertEqual(
            model.passwordResetRequestID(for: "same-token"),
            replacementGeneration
        )

        // The view task is only an idempotent ensure for the already-staged link.
        model.password = "password-b"
        XCTAssertEqual(model.beginPasswordReset(token: "same-token"), replacementGeneration)
        XCTAssertEqual(model.password, "password-b")
    }

    func testAuthLinkCopySeparatesVerificationAndResetSuccessAndTerminalHeaders() {
        let english = BookclubCopy(language: .englishUS)
        let portuguese = BookclubCopy(language: .portugueseBR)

        XCTAssertEqual(english.verificationConfirmedTitle, "Email verified")
        XCTAssertEqual(english.resetPasswordConfirmedTitle, "Password updated")
        XCTAssertNotEqual(english.verificationConfirmedTitle, english.resetPasswordConfirmedTitle)
        XCTAssertEqual(portuguese.verificationConfirmedTitle, "E-mail confirmado")
        XCTAssertEqual(portuguese.resetPasswordConfirmedTitle, "Senha atualizada")
        XCTAssertNotEqual(portuguese.verificationConfirmedTitle, portuguese.resetPasswordConfirmedTitle)
        XCTAssertEqual(portuguese.verificationLinkExpiredTitle, "Link de confirmação indisponível")
        XCTAssertEqual(portuguese.resetPasswordLinkExpiredTitle, "O link de redefinição expirou")
        XCTAssertNotEqual(english.verificationLinkConnectivityTitle, english.verificationTitle)
        XCTAssertNotEqual(english.resetPasswordLinkConnectivityTitle, english.resetPasswordTitle)
        XCTAssertNotEqual(portuguese.verificationLinkConnectivityTitle, portuguese.verificationTitle)
        XCTAssertNotEqual(portuguese.resetPasswordLinkConnectivityTitle, portuguese.resetPasswordTitle)
        XCTAssertFalse(portuguese.verificationLinkExpired.contains("Conta"))
        XCTAssertTrue(portuguese.verificationLinkExpired.contains("e-mail"))
    }

    func testEmailVerificationTerminalAndConnectivityStatesGateRetry() async throws {
        let authService = try makeAuthService()
        let model = AccountViewModel(authService: authService)
        defer { MockURLProtocol.requestHandler = nil }

        for (token, code, expectedState) in [
            ("expired-token", "TOKEN_EXPIRED", AuthLinkResultState.terminalExpiredOrUsed),
            ("malformed-token", "INVALID_TOKEN", AuthLinkResultState.terminalMalformed)
        ] {
            MockURLProtocol.requestHandler = { request in
                let response = try Self.emptyResponse(for: request, status: 400)
                return (response, Data("{\"code\":\"\(code)\",\"message\":\"opaque\"}".utf8))
            }
            let operationID = model.replaceEmailVerification(token: token)
            await model.confirmEmailVerification(token: token, operationID: operationID)
            XCTAssertEqual(model.emailConfirmationResultState, expectedState)
            XCTAssertFalse(model.emailConfirmationResultState == .retryableConnectivity)
        }

        MockURLProtocol.requestHandler = { _ in
            throw URLError(.notConnectedToInternet)
        }
        let operationID = model.replaceEmailVerification(token: "offline-token")
        await model.confirmEmailVerification(token: "offline-token", operationID: operationID)
        XCTAssertEqual(model.emailConfirmationResultState, .retryableConnectivity)
    }

    func testValidVerificationLinkSucceedsForColdAndWarmSessions() async throws {
        for warmSession in [false, true] {
            let tokenStore = InMemoryTokenStore()
            let authService = try makeAuthService(tokenStore: tokenStore)
            if warmSession {
                try tokenStore.save("session-token-warm")
                authService.currentUser = AuthUser(
                    id: "user-warm",
                    name: "Reader",
                    email: "reader@example.com",
                    emailVerified: false,
                    image: nil
                )
            }

            MockURLProtocol.requestHandler = { request in
                switch request.url?.path {
                case "/v1/auth/email-verification/confirm":
                    XCTAssertNil(request.value(forHTTPHeaderField: "Authorization"))
                    return (try Self.emptyResponse(for: request, status: 204), Data())
                case "/v1/auth/me" where warmSession:
                    XCTAssertEqual(
                        request.value(forHTTPHeaderField: "Authorization"),
                        "Bearer session-token-warm"
                    )
                    return (
                        try Self.emptyResponse(for: request, status: 200),
                        Data(#"{"user":{"id":"user-warm","name":"Reader","email":"reader@example.com","emailVerified":true,"image":null}}"#.utf8)
                    )
                default:
                    XCTFail("Unexpected auth request: \(request.url?.path ?? "missing")")
                    throw URLError(.badServerResponse)
                }
            }
            let model = AccountViewModel(authService: authService)
            let operationID = model.replaceEmailVerification(token: "opaque-verification-token")
            await model.confirmEmailVerification(
                token: "opaque-verification-token",
                operationID: operationID
            )

            XCTAssertEqual(model.emailConfirmationResultState, .succeeded)
            XCTAssertTrue(model.emailConfirmationSucceeded)
            XCTAssertEqual(authService.isAuthenticated, warmSession)

            let duplicateOperationID = model.beginEmailVerification(token: "opaque-verification-token")
            XCTAssertEqual(duplicateOperationID, operationID)
            await model.confirmEmailVerification(
                token: "opaque-verification-token",
                operationID: duplicateOperationID
            )
            XCTAssertEqual(model.emailConfirmationResultState, .succeeded)
        }
        MockURLProtocol.requestHandler = nil
    }

    func testAuthLinkRetryAndRecoveryActionsExposeOnlyTheAllowedRoutes() {
        XCTAssertTrue(authLinkRetryIsAvailable(.retryableConnectivity))
        XCTAssertFalse(authLinkRetryIsAvailable(.terminalExpiredOrUsed))
        XCTAssertFalse(authLinkRetryIsAvailable(.terminalMalformed))
        XCTAssertFalse(authLinkRetryIsAvailable(.failed))
        XCTAssertTrue(authLinkNeedsRecovery(.terminalExpiredOrUsed))
        XCTAssertTrue(authLinkNeedsRecovery(.terminalMalformed))
        XCTAssertFalse(authLinkNeedsRecovery(.retryableConnectivity))
        XCTAssertEqual(
            accountRecoveryRoute(for: .verifyEmail(token: "opaque-token")),
            .verificationRecovery
        )
        XCTAssertEqual(
            accountRecoveryRoute(for: .passwordReset(token: "opaque-token")),
            .forgotPassword
        )
        XCTAssertEqual(authLinkBackRoute(), .signIn)
    }

    func testPasswordResetIgnoresResultAfterTheResetScreenIsReplaced() async throws {
        let gateA = InvitationAcceptanceGate()
        let gateB = InvitationAcceptanceGate()
        let requestAStarted = expectation(description: "password reset A started")
        let requestBStarted = expectation(description: "password reset B started")
        let authService = try makeAuthService()

        MockURLProtocol.asyncRequestHandler = { request in
            XCTAssertEqual(request.url?.path, "/v1/auth/password-reset/confirm")
            let body = try XCTUnwrap(
                MockURLProtocol.bodyData(for: request)
                    .flatMap { try? JSONSerialization.jsonObject(with: $0) as? [String: Any] }
            )
            let token = try XCTUnwrap(body["token"] as? String)
            switch token {
            case "token-a":
                requestAStarted.fulfill()
                await gateA.wait()
            case "token-b":
                requestBStarted.fulfill()
                await gateB.wait()
            default:
                XCTFail("Unexpected reset token")
            }
            return (try Self.emptyResponse(for: request, status: 200), Data())
        }
        defer { MockURLProtocol.asyncRequestHandler = nil }

        let model = AccountViewModel(authService: authService)
        let operationA = model.beginPasswordReset(token: "token-a")
        model.password = "password-a"
        model.confirmPassword = "password-a"
        let taskA = Task {
            await model.resetPassword(
                token: "token-a",
                language: .englishUS,
                operationID: operationA
            )
        }

        await fulfillment(of: [requestAStarted], timeout: 1)
        XCTAssertTrue(model.isResettingPassword)

        // A new deep link replaces the screen while A is still in flight.
        let operationB = model.beginPasswordReset(token: "token-b")
        model.password = "password-b"
        model.confirmPassword = "password-b"
        let taskB = Task {
            await model.resetPassword(
                token: "token-b",
                language: .englishUS,
                operationID: operationB
            )
        }

        await fulfillment(of: [requestBStarted], timeout: 1)
        XCTAssertTrue(model.isResettingPassword)
        XCTAssertEqual(model.password, "password-b")
        XCTAssertEqual(model.confirmPassword, "password-b")

        await gateA.open()
        let staleResult = await taskA.value
        XCTAssertFalse(staleResult)
        XCTAssertEqual(model.password, "password-b")
        XCTAssertEqual(model.confirmPassword, "password-b")
        XCTAssertFalse(model.resetPasswordSucceeded)
        XCTAssertNil(model.validationMessage)
        XCTAssertNil(model.infoMessage)
        XCTAssertTrue(model.isResettingPassword)

        await gateB.open()
        let currentResult = await taskB.value
        XCTAssertTrue(currentResult)
        XCTAssertEqual(model.password, "")
        XCTAssertEqual(model.confirmPassword, "")
        XCTAssertTrue(model.resetPasswordSucceeded)
        XCTAssertEqual(model.infoMessage, BookclubCopy(language: .englishUS).resetPasswordSuccess)
        XCTAssertFalse(model.isResettingPassword)
    }

    func testPortugueseAccountValidationUsesPortugueseCopy() {
        let model = AccountViewModel()

        XCTAssertFalse(model.validateSignIn(language: .portugueseBR))
        XCTAssertEqual(
            model.validationMessage,
            "Digite um e-mail válido, como voce@exemplo.com."
        )

        model.email = "leitor@exemplo.com"
        model.password = "senha-correta"

        XCTAssertTrue(model.validateSignIn(language: .portugueseBR))
        XCTAssertNil(model.validationMessage)
    }

    func testEditingAFieldClearsOnlyItsOwnError() {
        let model = AccountViewModel()

        XCTAssertFalse(model.validateSignIn())
        XCTAssertEqual(model.invalidField, .email)

        // A different field being edited must not wipe the message the reader
        // still needs to see.
        model.fieldDidChange(.password)
        XCTAssertEqual(model.invalidField, .email)

        model.fieldDidChange(.email)
        XCTAssertNil(model.invalidField)
        XCTAssertNil(model.validationMessage)
    }

    func testLanguageMapsFromRegion() {
        XCTAssertEqual(AppLanguage.forRegion("BR"), .portugueseBR)
        XCTAssertEqual(AppLanguage.forRegion("br"), .portugueseBR)
        XCTAssertEqual(AppLanguage.forRegion("US"), .englishUS)
        XCTAssertEqual(AppLanguage.forRegion("PT"), .englishUS)
        XCTAssertEqual(AppLanguage.forRegion(nil), .englishUS)
    }

    func testSettingsAdoptsLanguageFromResolvedRegion() async {
        let settings = makeSettings(region: "BR")
        await settings.refreshLanguage()

        XCTAssertEqual(settings.language, .portugueseBR)
    }

    func testSettingsFallsBackToEnglishWhenRegionIsUnknown() async {
        let settings = makeSettings(region: nil)
        await settings.refreshLanguage()

        XCTAssertEqual(settings.language, .englishUS)
    }

    func testChosenLanguageSurvivesTheRegionRefresh() async {
        let defaults = makeDefaults()
        let settings = makeSettings(region: "BR", defaults: defaults)

        settings.setLanguage(.englishUS)
        await settings.refreshLanguage()

        XCTAssertEqual(settings.language, .englishUS)
        XCTAssertEqual(makeSettings(region: "BR", defaults: defaults).language, .englishUS)
    }

    func testThemeDefaultsToLightAndIsRemembered() {
        let defaults = makeDefaults()
        let settings = makeSettings(region: "US", defaults: defaults)
        XCTAssertEqual(settings.theme, .light)

        settings.theme = .dark

        XCTAssertEqual(makeSettings(region: "US", defaults: defaults).theme, .dark)
    }

    func testReadingHistoryKeepsEarlierPassesAndCalculatesDuration() throws {
        let book = APIBook(
            id: "book-1", source: "google_books", externalId: "book-1",
            title: "A book", subtitle: nil, description: nil, authors: ["A reader"],
            pageCount: 100, publisher: "Publisher", publishedDate: nil,
            mainCategory: nil, categories: [], coverImageUrl: nil, language: "en",
            averageRating: nil, ratingsCount: nil
        )
        let previous = APIReadingRecord(
            id: "reading-1", userBookId: "user-book-1", status: .completed,
            currentPage: 100, totalPagesSnapshot: 100,
            startedAt: "2026-08-01T00:00:00Z", completedAt: "2026-08-03T00:00:00Z",
            updatedAt: "2026-08-03T00:00:00Z", book: book
        )
        let current = APIReadingRecord(
            id: "reading-2", userBookId: "user-book-1", status: .reading,
            currentPage: 12, totalPagesSnapshot: 100,
            startedAt: "2026-08-04T00:00:00Z", completedAt: nil,
            updatedAt: "2026-08-04T00:00:00Z", book: book
        )
        let entry = LibraryBook(
            userBook: APIUserBook(
                id: "user-book-1", origin: "personal", rating: nil, notes: [],
                createdAt: "2026-08-01T00:00:00Z", updatedAt: "2026-08-04T00:00:00Z", book: book
            ),
            record: current,
            history: [current, previous]
        )

        XCTAssertEqual(entry.previousReadings.map(\.id), ["reading-1"])
        XCTAssertEqual(try XCTUnwrap(previous.elapsedDuration), 172_800, accuracy: 0.1)

        let wantToRead = LibraryBook(
            userBook: APIUserBook(
                id: "user-book-2", origin: "personal", rating: nil, notes: [],
                createdAt: "2026-08-05T00:00:00Z", updatedAt: "2026-08-05T00:00:00Z", book: book
            ),
            record: nil
        )
        let store = LibraryStore(books: [wantToRead])

        XCTAssertTrue(wantToRead.isWantToRead)
        XCTAssertEqual(store.entries(for: .wantToRead).map(\.id), ["user-book-2"])
        XCTAssertEqual(store.activeReading?.id, "user-book-2")
    }

    func testHomeReadingProjectionPagesAllReadingThenPausedThenOneWantToRead() {
        let readings = [
            makeLibraryEntry(id: "reading-1", status: .reading),
            makeLibraryEntry(id: "reading-2", status: .reading),
            makeLibraryEntry(id: "paused-1", status: .paused),
            makeLibraryEntry(id: "finished", status: .completed),
            makeLibraryEntry(id: "abandoned", status: .abandoned),
            makeLibraryEntry(id: "want-1", status: nil),
            makeLibraryEntry(id: "want-2", status: nil),
        ]

        XCTAssertEqual(
            LibraryStore(books: readings).homeReadings.map(\.id),
            ["reading-1", "reading-2"]
        )

        let pausedOnly = readings.filter { $0.status != .reading }
        XCTAssertEqual(
            LibraryStore(books: pausedOnly).homeReadings.map(\.id),
            ["paused-1"]
        )

        let wantOnly = readings.filter { $0.status == nil }
        XCTAssertEqual(
            LibraryStore(books: wantOnly).homeReadings.map(\.id),
            ["want-1"]
        )
    }

    func testHomeClubsKeepBehindClubFirstAndPageRemainingOrder() {
        let behind = ClubSummary(
            id: "club-behind", name: "Behind", memberCount: 2, isOwner: false,
            reading: ClubReading(
                book: BookSummary(id: "book-behind", title: "Behind", author: "Author", coverURL: nil, pageCount: 100),
                targetPage: 80, readerPage: 20
            )
        )
        let first = ClubSummary(
            id: "club-first", name: "First", memberCount: 2, isOwner: false,
            reading: ClubReading(
                book: BookSummary(id: "book-first", title: "First", author: "Author", coverURL: nil, pageCount: 100),
                targetPage: 80, readerPage: 80
            )
        )
        let last = ClubSummary(
            id: "club-last", name: "Last", memberCount: 2, isOwner: false,
            reading: nil
        )

        let store = LibraryStore(clubs: [first, last, behind])
        XCTAssertEqual(store.homeClubs.map(\.id), ["club-behind", "club-first", "club-last"])
        XCTAssertEqual(store.focusClub?.id, "club-behind")
    }

    func testHomeCarouselCopyLocalizesAccessiblePageValue() {
        let english = BookclubCopy(language: .englishUS)
        let portuguese = BookclubCopy(language: .portugueseBR)

        XCTAssertEqual(english.homeCarouselPage(1, 2), "1/2")
        XCTAssertEqual(portuguese.homeCarouselPage(1, 2), "1/2")
        XCTAssertEqual(english.homeCarouselPageAccessibility(1, 2), "Item 1 of 2")
        XCTAssertEqual(portuguese.homeCarouselPageAccessibility(1, 2), "Item 1 de 2")
    }

    func testLibraryQuerySortsAndFiltersAgainstTheSelectedRecordAndLocalDate() throws {
        func book(_ id: String, _ title: String, _ categories: [String]) -> APIBook {
            APIBook(
                id: id, source: "google_books", externalId: id, title: title, subtitle: nil,
                description: nil, authors: ["Author"], pageCount: 336, publisher: "Publisher",
                publishedDate: nil, mainCategory: nil, categories: categories, coverImageUrl: nil,
                language: "en", averageRating: nil, ratingsCount: nil
            )
        }

        let b1 = book("b1", "Élan", [" Fantasy ", "fantasy"])
        let b2 = book("b2", "A book", ["Fantasy"])
        let b3 = book("b3", "The book", [])
        let b1Record = APIReadingRecord(
            id: "r1", userBookId: "b1", status: .completed, currentPage: 336, totalPagesSnapshot: 336,
            startedAt: "2026-01-01T00:00:00Z", completedAt: "2024-02-29T12:00:00.000Z",
            updatedAt: "2026-09-03T00:00:00Z", book: b1
        )
        let b2Old = APIReadingRecord(
            id: "r2-old", userBookId: "b2", status: .completed, currentPage: 336, totalPagesSnapshot: 336,
            startedAt: "2020-01-01T00:00:00Z", completedAt: "2020-01-01T00:00:00Z",
            updatedAt: "2026-01-01T00:00:00Z", book: b2
        )
        let b2Current = APIReadingRecord(
            id: "r2", userBookId: "b2", status: .paused, currentPage: 12, totalPagesSnapshot: 336,
            startedAt: "2026-09-01T00:00:00Z", completedAt: nil,
            updatedAt: "2026-09-02T00:00:00Z", book: b2
        )
        let b3Record = APIReadingRecord(
            id: "r3", userBookId: "b3", status: .completed, currentPage: 336, totalPagesSnapshot: 336,
            startedAt: "2026-01-01T00:00:00Z", completedAt: nil,
            updatedAt: "2026-09-04T00:00:00Z", book: b3
        )
        let entries = [
            LibraryBook(
                userBook: APIUserBook(id: "b1", origin: "personal", rating: nil, notes: [], createdAt: "2026-01-01T00:00:00Z", updatedAt: "2026-09-01T00:00:00Z", book: b1),
                record: b1Record, history: [b1Record]
            ),
            LibraryBook(
                userBook: APIUserBook(id: "b2", origin: "personal", rating: nil, notes: [], createdAt: "2024-03-01T01:00:00Z", updatedAt: "2026-09-05T00:00:00Z", book: b2),
                record: b2Current, history: [b2Old, b2Current]
            ),
            LibraryBook(
                userBook: APIUserBook(id: "b3", origin: "personal", rating: nil, notes: [], createdAt: "2026-03-01T00:00:00Z", updatedAt: "2026-08-01T00:00:00Z", book: b3),
                record: b3Record, history: [b3Record]
            )
        ]
        var calendar = Calendar(identifier: .gregorian)
        calendar.timeZone = TimeZone(identifier: "America/Sao_Paulo")!

        XCTAssertEqual(LibraryQuery(sort: .latestActivity).applying(to: entries, filter: .all).map(\.id), ["b2", "b3", "b1"])
        XCTAssertEqual(LibraryQuery(sort: .dateAdded).applying(to: entries, filter: .all).map(\.id), ["b3", "b1", "b2"])
        XCTAssertEqual(LibraryQuery(sort: .titleAZ).applying(to: entries, filter: .all).map(\.id), ["b2", "b1", "b3"])
        XCTAssertEqual(LibraryQuery(sort: .titleZA).applying(to: entries, filter: .all).map(\.id), ["b3", "b1", "b2"])
        XCTAssertEqual(
            LibraryQuery(date: .year(2024)).applying(to: entries, filter: .all, calendar: calendar).map(\.id),
            ["b2", "b1"]
        )
        XCTAssertEqual(
            LibraryQuery(date: .custom(start: calendar.date(from: DateComponents(year: 2024, month: 2, day: 29))!, end: calendar.date(from: DateComponents(year: 2024, month: 2, day: 29))!))
                .applying(to: entries, filter: .all, calendar: calendar).map(\.id),
            ["b2", "b1"]
        )
        XCTAssertEqual(
            LibraryQuery(genre: .unknown).applying(to: entries, filter: .all).map(\.id),
            ["b3"]
        )
        XCTAssertEqual(
            LibraryQuery(genre: .category("fantasy"), date: .year(2024))
                .applying(to: entries, filter: .finished, calendar: calendar).map(\.id),
            ["b1"]
        )
        let specialCaseBook = book("b4", "Straße", ["  FANTASY\u{00A0}  "])
        let specialCaseEntry = LibraryBook(
            userBook: APIUserBook(
                id: "b4", origin: "personal", rating: nil, notes: [],
                createdAt: "2026-01-01T00:00:00Z", updatedAt: "2026-01-01T00:00:00Z",
                book: specialCaseBook
            ),
            record: nil
        )
        XCTAssertEqual(
            LibraryQuery(genre: .category("fantasy"))
                .applying(to: [specialCaseEntry], filter: .all).map(\.id),
            ["b4"]
        )
        XCTAssertEqual(entries[1].selectedLibraryDate, APITimestamp.parse("2024-03-01T01:00:00Z"))
        XCTAssertNil(entries[2].selectedLibraryDate)
    }

    func testLibraryQueryEmptyResetClearsOnlyGenreAndDateFilters() {
        let query = LibraryQuery(sort: .titleZA, genre: .unknown, date: .year(2024))

        XCTAssertTrue(query.hasContentFilters)
        let cleared = query.withoutContentFilters
        XCTAssertEqual(cleared.sort, .titleZA)
        XCTAssertFalse(cleared.hasContentFilters)
    }

    func testDeleteReadingRecordUsesAuthenticatedDeleteAndMutationID() async throws {
        let tokenStore = InMemoryTokenStore()
        try tokenStore.save("session-token-1")
        let configuration = try AppConfiguration(infoDictionary: [
            "API_BASE_URL": "https://bookclub-api-staging.vercel.app",
            "APP_LINK_BASE_URL": "https://bookclub-api-staging.vercel.app"
        ])
        let sessionConfiguration = URLSessionConfiguration.ephemeral
        sessionConfiguration.protocolClasses = [MockURLProtocol.self]
        let client = APIClient(
            baseURL: configuration.apiBaseURL,
            session: URLSession(configuration: sessionConfiguration),
            tokenStore: tokenStore
        )
        let service = UserBookService(client: client)
        defer { MockURLProtocol.requestHandler = nil }

        MockURLProtocol.requestHandler = { request in
            XCTAssertEqual(request.httpMethod, "DELETE")
            XCTAssertEqual(request.url?.path, "/v1/reading-records/reading-1")
            XCTAssertEqual(
                request.value(forHTTPHeaderField: "Authorization"),
                "Bearer session-token-1"
            )

            let body = try XCTUnwrap(MockURLProtocol.bodyData(for: request))
            let json = try XCTUnwrap(
                JSONSerialization.jsonObject(with: body) as? [String: String]
            )
            XCTAssertFalse(json["clientMutationId"]?.isEmpty ?? true)

            return (try Self.emptyResponse(for: request, status: 204), Data())
        }

        try await service.deleteReadingRecord(recordID: "reading-1")
    }

    func testAPIClientRejectsResponseCookiesAndScopesLegacyCookieCleanup() async throws {
        let baseURL = URL(string: "https://bookclub-api-staging.vercel.app")!
        let unrelatedURL = URL(string: "https://unrelated.example")!
        let storage = HTTPCookieStorage.shared
        let legacyCookie = try XCTUnwrap(HTTPCookie(properties: [
            .domain: baseURL.host!,
            .path: "/",
            .name: "legacy-session",
            .value: "remove-me"
        ]))
        let unrelatedCookie = try XCTUnwrap(HTTPCookie(properties: [
            .domain: unrelatedURL.host!,
            .path: "/",
            .name: "unrelated-session",
            .value: "keep-me"
        ]))
        storage.setCookie(legacyCookie)
        storage.setCookie(unrelatedCookie)
        defer {
            storage.deleteCookie(legacyCookie)
            storage.deleteCookie(unrelatedCookie)
            storage.cookies?.filter { $0.name == "response-session" }.forEach(storage.deleteCookie)
            MockURLProtocol.requestHandler = nil
        }

        let sessionConfiguration = URLSessionConfiguration.ephemeral
        sessionConfiguration.protocolClasses = [MockURLProtocol.self]
        sessionConfiguration.httpCookieStorage = storage
        sessionConfiguration.httpShouldSetCookies = true
        sessionConfiguration.httpCookieAcceptPolicy = .always
        let client = APIClient(
            baseURL: baseURL,
            session: URLSession(configuration: sessionConfiguration),
            tokenStore: InMemoryTokenStore()
        )

        XCTAssertFalse(
            storage.cookies(for: baseURL)?.contains { $0.name == "legacy-session" } == true
        )
        XCTAssertTrue(
            storage.cookies(for: unrelatedURL)?.contains { $0.name == "unrelated-session" } == true
        )

        var requestCount = 0
        var cookieHeaders: [String?] = []
        MockURLProtocol.requestHandler = { request in
            requestCount += 1
            cookieHeaders.append(request.value(forHTTPHeaderField: "Cookie"))
            let headers = requestCount == 1
                ? ["Set-Cookie": "response-session=must-not-leak; Path=/"]
                : nil
            return (
                try XCTUnwrap(HTTPURLResponse(
                    url: try XCTUnwrap(request.url),
                    statusCode: 200,
                    httpVersion: nil,
                    headerFields: headers
                )),
                Data("true".utf8)
            )
        }

        _ = try await client.get(path: "v1/auth/me", response: Bool.self)
        _ = try await client.get(path: "v1/auth/me", response: Bool.self)

        XCTAssertEqual(requestCount, 2)
        XCTAssertTrue(cookieHeaders.allSatisfy { $0 == nil })
    }

    func testAPIClientDiscardsLateUnauthorizedResponseAfterSessionReplacement() async throws {
        let tokenStore = InMemoryTokenStore()
        try tokenStore.save("old-session")
        let gate = InvitationAcceptanceGate()
        let responseStarted = expectation(description: "old response started")
        var invalidationCount = 0
        let invalidation = APIClientSessionInvalidation()
        let configuration = try AppConfiguration(infoDictionary: [
            "API_BASE_URL": "https://bookclub-api-staging.vercel.app",
            "APP_LINK_BASE_URL": "https://bookclub-api-staging.vercel.app"
        ])
        let sessionConfiguration = URLSessionConfiguration.ephemeral
        sessionConfiguration.protocolClasses = [MockURLProtocol.self]
        let client = APIClient(
            baseURL: configuration.apiBaseURL,
            session: URLSession(configuration: sessionConfiguration),
            tokenStore: tokenStore,
            sessionInvalidation: invalidation
        )
        invalidation.handler = { _ in invalidationCount += 1 }
        MockURLProtocol.asyncRequestHandler = { request in
            XCTAssertEqual(request.value(forHTTPHeaderField: "Authorization"), "Bearer old-session")
            responseStarted.fulfill()
            await gate.wait()
            return (
                try XCTUnwrap(HTTPURLResponse(
                    url: try XCTUnwrap(request.url),
                    statusCode: 401,
                    httpVersion: nil,
                    headerFields: nil
                )),
                Data(#"{"code":"UNAUTHORIZED","message":"expired"}"#.utf8)
            )
        }
        defer {
            MockURLProtocol.asyncRequestHandler = nil
            MockURLProtocol.requestHandler = nil
        }

        let pending = Task {
            _ = try await client.get(
                path: "v1/auth/me",
                response: AuthUser.self,
                authenticated: true
            )
        }
        await fulfillment(of: [responseStarted], timeout: 1)
        try tokenStore.save("new-session")
        await gate.open()

        do {
            _ = try await pending.value
            XCTFail("A response from the old bearer must be cancelled")
        } catch is CancellationError {
            // Expected: the response is stale before 401 handling can run.
        }
        XCTAssertEqual(invalidationCount, 0)
        XCTAssertEqual(try tokenStore.read(), "new-session")
    }

    func testAPIClientDiscardsLateSuccessBeforeDecodingAfterSessionReplacement() async throws {
        let tokenStore = InMemoryTokenStore()
        try tokenStore.save("old-session")
        let gate = InvitationAcceptanceGate()
        let responseStarted = expectation(description: "old response started")
        let configuration = try AppConfiguration(infoDictionary: [
            "API_BASE_URL": "https://bookclub-api-staging.vercel.app",
            "APP_LINK_BASE_URL": "https://bookclub-api-staging.vercel.app"
        ])
        let sessionConfiguration = URLSessionConfiguration.ephemeral
        sessionConfiguration.protocolClasses = [MockURLProtocol.self]
        let client = APIClient(
            baseURL: configuration.apiBaseURL,
            session: URLSession(configuration: sessionConfiguration),
            tokenStore: tokenStore
        )
        MockURLProtocol.asyncRequestHandler = { request in
            responseStarted.fulfill()
            await gate.wait()
            return (
                try XCTUnwrap(HTTPURLResponse(
                    url: try XCTUnwrap(request.url),
                    statusCode: 200,
                    httpVersion: nil,
                    headerFields: nil
                )),
                Data("this is deliberately not JSON".utf8)
            )
        }
        defer {
            MockURLProtocol.asyncRequestHandler = nil
            MockURLProtocol.requestHandler = nil
        }

        let pending = Task {
            _ = try await client.get(
                path: "v1/auth/me",
                response: AuthUser.self,
                authenticated: true
            )
        }
        await fulfillment(of: [responseStarted], timeout: 1)
        try tokenStore.save("new-session")
        await gate.open()

        do {
            _ = try await pending.value
            XCTFail("A success from the old bearer must be cancelled")
        } catch is CancellationError {
            // Expected: stale success is rejected before body decoding.
        } catch {
            XCTFail("Expected cancellation, got \(error)")
        }
    }

    func testNoteDeletionRemovesOnlyTheConfirmedOccurrence() {
        let notes = ["First note", "Repeated note", "Middle note", "Repeated note", "Last note"]
        let deletion = BookNoteDeletion(index: 3, notes: notes)

        XCTAssertEqual(deletion.remainingNotes(in: notes), ["First note", "Repeated note", "Middle note", "Last note"])
        XCTAssertNil(deletion.remainingNotes(in: Array(notes.dropFirst())))
        XCTAssertNil(BookNoteDeletion(index: -1, notes: notes).remainingNotes(in: notes))
        XCTAssertNil(BookNoteDeletion(index: notes.count, notes: notes).remainingNotes(in: notes))
        XCTAssertEqual(BookNoteDeletion(index: 0, notes: ["Only note"]).remainingNotes(in: ["Only note"]), [])
    }

    func testNoteDeletionRejectsStaleConfirmationBeforeRequesting() async throws {
        let authService = try makeAuthService(tokenStore: InMemoryTokenStore())
        let entry = makeLibraryEntry(id: "note-book", status: .reading, notes: ["New note", "Kept note"])
        let store = LibraryStore(service: UserBookService(client: authService.apiClient), books: [entry])
        MockURLProtocol.requestHandler = { _ in
            XCTFail("A stale confirmation must not send a notes replacement")
            throw URLError(.cancelled)
        }
        defer { MockURLProtocol.requestHandler = nil }

        do {
            try await store.deleteNote(BookNoteDeletion(index: 0, notes: ["Old note", "Kept note"]), for: entry.id)
            XCTFail("Expected the changed notes to invalidate confirmation")
        } catch BookNoteDeletionError.notesChanged {
            XCTAssertEqual(store.book(id: entry.id)?.notes, entry.notes)
        }
    }

    func testNoteDeletionKeepsNotesOnFailureAndAppliesConfirmedSuccess() async throws {
        let authService = try makeAuthService(tokenStore: InMemoryTokenStore())
        let notes = ["First note", "Remove this note", "Last note"]
        var entry = makeLibraryEntry(id: "note-book", status: .reading)
        entry.userBook.annotations = notes.enumerated().map { offset, text in
            APIUserBookAnnotation(
                annotationId: "annotation-\(offset + 1)",
                ownerUserBookId: entry.id,
                readingRecordId: entry.record?.id,
                text: text,
                reaction: nil,
                visibility: "private",
                clubBookIds: [],
                page: nil,
                totalPagesSnapshot: nil,
                createdAt: "2026-08-0\(offset + 1)T00:00:00Z",
                updatedAt: "2026-08-0\(offset + 1)T00:00:00Z"
            )
        }
        let store = LibraryStore(service: UserBookService(client: authService.apiClient), books: [entry])
        let deletion = BookNoteDeletion(index: 1, notes: notes, annotationID: "annotation-2")
        defer { MockURLProtocol.requestHandler = nil }

        MockURLProtocol.requestHandler = { _ in throw URLError(.notConnectedToInternet) }
        do {
            try await store.deleteNote(deletion, for: entry.id)
            XCTFail("Expected deletion failure")
        } catch {
            XCTAssertEqual(store.book(id: entry.id)?.notes, notes)
        }

        MockURLProtocol.requestHandler = { request in
            XCTAssertEqual(request.httpMethod, "DELETE")
            XCTAssertEqual(request.url?.path, "/v1/user-books/note-book/annotations/annotation-2")
            let body = try XCTUnwrap(MockURLProtocol.bodyData(for: request))
            let payload = try XCTUnwrap(JSONSerialization.jsonObject(with: body) as? [String: Any])
            XCTAssertNotNil(payload["clientMutationId"] as? String)
            return (try Self.emptyResponse(for: request, status: 204), Data())
        }

        try await store.deleteNote(deletion, for: entry.id)
        XCTAssertEqual(store.book(id: entry.id)?.notes, ["First note", "Last note"])
        XCTAssertEqual(store.book(id: entry.id)?.record, entry.record)
    }

    func testUserBookAnnotationsLoadAllPagesAndKeepEmptyListsSuccessful() async throws {
        let service = try makeAuthService()
        let annotationJSON = { (id: String, text: String) in
            "{\"annotationId\":\"\(id)\",\"ownerUserBookId\":\"book-1\",\"readingRecordId\":null,\"text\":\"\(text)\",\"reaction\":null,\"visibility\":\"private\",\"clubBookIds\":[],\"page\":null,\"totalPagesSnapshot\":null,\"createdAt\":\"2026-09-0\(id.suffix(1))T00:00:00Z\",\"updatedAt\":\"2026-09-01T00:00:00Z\"}"
        }
        let firstBody = "{\"items\":[\(annotationJSON("1", "First"))],\"page\":1,\"limit\":100,\"hasNextPage\":true}"
        let secondBody = "{\"items\":[\(annotationJSON("2", "Second"))],\"page\":2,\"limit\":100,\"hasNextPage\":false}"
        var requests = 0
        MockURLProtocol.requestHandler = { request in
            requests += 1
            guard let url = request.url,
                  let query = url.query,
                  let page = query.components(separatedBy: "&").first?
                    .split(separator: "=").last.map(String.init) else {
                throw URLError(.badURL)
            }
            let body: String
            switch page {
            case "1": body = firstBody
            case "2": body = secondBody
            default: throw URLError(.badURL)
            }
            return (try Self.emptyResponse(for: request, status: 200), Data(body.utf8))
        }
        defer { MockURLProtocol.requestHandler = nil }

        let userBookService = UserBookService(client: service.apiClient)
        let annotations = try await userBookService.listAnnotations(userBookId: "book-1")
        XCTAssertEqual(requests, 2)
        XCTAssertEqual(annotations.map(\.annotationId), ["1", "2"])
        XCTAssertEqual(annotations.map(\.text), ["First", "Second"])
    }

    func testUserBookAnnotationsEmptyPageMarksLibraryNotesLoaded() async throws {
        let service = try makeAuthService()
        let entry = makeLibraryEntry(id: "empty-notes-book", status: .reading)
        let store = LibraryStore(
            service: UserBookService(client: service.apiClient),
            books: [entry]
        )
        MockURLProtocol.requestHandler = { request in
            XCTAssertEqual(request.httpMethod, "GET")
            XCTAssertEqual(request.url?.path, "/v1/user-books/empty-notes-book/annotations")
            return (
                try Self.emptyResponse(for: request, status: 200),
                Data(#"{"items":[],"page":1,"limit":100,"hasNextPage":false}"#.utf8)
            )
        }
        defer { MockURLProtocol.requestHandler = nil }

        try await store.loadBookDetails(id: entry.id)

        let loaded = try XCTUnwrap(store.book(id: entry.id))
        XCTAssertTrue(loaded.notesLoaded)
        XCTAssertEqual(loaded.notes, [])
    }

    func testUserBookAnnotationAudienceValidatesModesAndCanonicalizesIDs() {
        XCTAssertTrue(UserBookAnnotationAudience.allClubs.isValid)
        XCTAssertTrue(UserBookAnnotationAudience.private.isValid)
        XCTAssertEqual(
            UserBookAnnotationAudience.selectedClubs(["club-b", "club-a", "club-a"]).clubBookIDs,
            ["club-a", "club-b"]
        )
        XCTAssertFalse(UserBookAnnotationAudience.selectedClubs([]).isValid)
        XCTAssertFalse(
            UserBookAnnotationAudience(visibility: .private, clubBookIDs: ["club-a"]).isValid
        )
        XCTAssertFalse(
            UserBookAnnotationAudience(visibility: .allClubs, clubBookIDs: ["club-a"]).isValid
        )
    }

    func testUserBookAnnotationPerClubDraftPreservesIDsAndStartsOtherModesEmpty() {
        let perClub = UserBookAnnotationAudience.selectedClubs(["club-b", "club-a"])

        XCTAssertEqual(UserBookAnnotationAudience.perClubDraft(from: perClub), perClub)
        XCTAssertEqual(
            UserBookAnnotationAudience.perClubDraft(from: .allClubs),
            UserBookAnnotationAudience.selectedClubs([])
        )
        XCTAssertEqual(
            UserBookAnnotationAudience.perClubDraft(from: .private),
            UserBookAnnotationAudience.selectedClubs([])
        )
    }

    func testNotePrivacyModeSeparatesGlobalPolicyFromNewAnnotationAudience() {
        XCTAssertEqual(
            UserBookNotePrivacyMode.allClubs.defaultNewNoteAudience,
            .allClubs
        )
        XCTAssertEqual(
            UserBookNotePrivacyMode.allPrivate.defaultNewNoteAudience,
            .private
        )
        XCTAssertEqual(
            UserBookNotePrivacyMode.perClub.defaultNewNoteAudience,
            .private
        )
    }

    func testUserBookAnnotationCreateDefaultsToAllClubsAndSendsAudience() async throws {
        let service = try makeAuthService()
        var requests: [URLRequest] = []
        MockURLProtocol.requestHandler = { request in
            requests.append(request)
            XCTAssertEqual(request.httpMethod, "POST")
            return (
                try Self.emptyResponse(for: request, status: 201),
                Data(#"{"annotationId":"annotation-all","ownerUserBookId":"book-1","readingRecordId":null,"text":"A note","reaction":null,"visibility":"all_clubs","clubBookIds":[],"page":null,"totalPagesSnapshot":null,"createdAt":"2026-09-01T00:00:00Z","updatedAt":"2026-09-01T00:00:00Z"}"#.utf8)
            )
        }
        defer { MockURLProtocol.requestHandler = nil }

        let created = try await UserBookService(client: service.apiClient).createAnnotation(
            userBookId: "book-1",
            text: "A note",
            mutationID: "mutation-all-clubs"
        )

        XCTAssertEqual(created.audience, .allClubs)
        let body = try XCTUnwrap(MockURLProtocol.bodyData(for: requests[0]))
        let payload = try XCTUnwrap(JSONSerialization.jsonObject(with: body) as? [String: Any])
        XCTAssertEqual(payload["visibility"] as? String, "all_clubs")
        XCTAssertEqual(payload["clubBookIds"] as? [String], [])
        XCTAssertEqual(payload["clientMutationId"] as? String, "mutation-all-clubs")
    }

    func testUserBookAnnotationCreateIsPrivateAndDeleteUsesExactID() async throws {
        let service = try makeAuthService()
        var requests: [URLRequest] = []
        MockURLProtocol.requestHandler = { request in
            requests.append(request)
            if request.httpMethod == "POST" {
                return (try Self.emptyResponse(for: request, status: 201), Data(#"{"annotationId":"annotation-1","ownerUserBookId":"book-1","readingRecordId":null,"text":"A note","reaction":null,"visibility":"private","clubBookIds":[],"page":null,"totalPagesSnapshot":null,"createdAt":"2026-09-01T00:00:00Z","updatedAt":"2026-09-01T00:00:00Z"}"#.utf8))
            }
            return (try Self.emptyResponse(for: request, status: 204), Data())
        }
        defer { MockURLProtocol.requestHandler = nil }

        let userBookService = UserBookService(client: service.apiClient)
        let created = try await userBookService.createPrivateAnnotation(
            userBookId: "book-1", text: "A note", mutationID: "mutation-create"
        )
        try await userBookService.deleteAnnotation(
            userBookId: "book-1", annotationID: created.annotationId, mutationID: "mutation-delete"
        )

        XCTAssertEqual(requests.map(\.httpMethod), ["POST", "DELETE"])
        XCTAssertEqual(requests[0].url?.path, "/v1/user-books/book-1/annotations")
        let createBody = try XCTUnwrap(MockURLProtocol.bodyData(for: requests[0]))
        let createPayload = try XCTUnwrap(JSONSerialization.jsonObject(with: createBody) as? [String: Any])
        XCTAssertEqual(createPayload["text"] as? String, "A note")
        XCTAssertEqual(createPayload["visibility"] as? String, "private")
        XCTAssertEqual(requests[1].url?.path, "/v1/user-books/book-1/annotations/annotation-1")
        let deleteBody = try XCTUnwrap(MockURLProtocol.bodyData(for: requests[1]))
        let deletePayload = try XCTUnwrap(JSONSerialization.jsonObject(with: deleteBody) as? [String: Any])
        XCTAssertEqual(deletePayload["clientMutationId"] as? String, "mutation-delete")
    }

    func testAnnotationLoadAndSaveFailurePreserveLastGoodProjection() async throws {
        let service = try makeAuthService()
        let annotation = try JSONDecoder().decode(
            APIUserBookAnnotation.self,
            from: Data(#"{"annotationId":"annotation-1","ownerUserBookId":"book-1","readingRecordId":null,"text":"Saved","reaction":null,"visibility":"private","clubBookIds":[],"page":null,"totalPagesSnapshot":null,"createdAt":"2026-09-01T00:00:00Z","updatedAt":"2026-09-01T00:00:00Z"}"#.utf8)
        )
        let entry = makeLibraryEntry(id: "book-1", status: .reading, notes: [])
        var hydrated = entry
        hydrated.userBook.annotations = [annotation]
        let store = LibraryStore(service: UserBookService(client: service.apiClient), books: [hydrated])
        MockURLProtocol.requestHandler = { _ in throw URLError(.notConnectedToInternet) }
        defer { MockURLProtocol.requestHandler = nil }

        do { try await store.loadBookDetails(id: hydrated.id); XCTFail("Expected annotation load failure") } catch { }
        XCTAssertEqual(store.book(id: hydrated.id)?.notes, ["Saved"])
        do { _ = try await store.addNote("Draft", for: hydrated.id); XCTFail("Expected annotation save failure") } catch { }
        XCTAssertEqual(store.book(id: hydrated.id)?.notes, ["Saved"])
    }

    func testReadAgainCreatesNewPassAndKeepsCompletedRecord() async throws {
        let tokenStore = InMemoryTokenStore()
        try tokenStore.save("session-token-return-to-reading")
        let authService = try makeAuthService(tokenStore: tokenStore)
        var finished = makeLibraryEntry(id: "finished-book", status: .completed)
        finished.history = [try XCTUnwrap(finished.record)]
        let store = LibraryStore(
            service: UserBookService(client: authService.apiClient),
            books: [finished]
        )

        MockURLProtocol.requestHandler = { request in
            switch request.url?.path {
            case "/v1/user-books/finished-book/reading-records":
                XCTAssertEqual(request.httpMethod, "POST")
                let body = try XCTUnwrap(MockURLProtocol.bodyData(for: request))
                let json = try XCTUnwrap(
                    JSONSerialization.jsonObject(with: body) as? [String: String]
                )
                XCTAssertEqual(json["entryMode"], "live")
                XCTAssertFalse(json["clientMutationId"]?.isEmpty ?? true)
                return (
                    try Self.emptyResponse(for: request, status: 201),
                    Data(#"{"id":"record-returned","userBookId":"finished-book","status":"reading","currentPage":0,"totalPagesSnapshot":100,"startedAt":"2026-08-03T00:00:00Z","completedAt":null,"updatedAt":"2026-08-03T00:00:00Z","book":{"id":"book-finished-book","source":"google_books","externalId":"finished-book","title":"A book","subtitle":null,"description":null,"authors":["An author"],"pageCount":100,"publisher":"Publisher","publishedDate":null,"mainCategory":null,"categories":[],"coverImageUrl":null,"language":"en","averageRating":null,"ratingsCount":null}}"#.utf8)
                )
            case "/v1/reading-records/record-finished-book/reset":
                return (
                    try Self.emptyResponse(for: request, status: 409),
                    Data(#"{"code":"INVALID_READING_RECORD_TRANSITION","message":"Completed reading records are final."}"#.utf8)
                )
            default:
                XCTFail("Unexpected request: \(request.url?.path ?? "missing path")")
                throw URLError(.badURL)
            }
        }
        defer { MockURLProtocol.requestHandler = nil }

        let result = try await store.startReading(id: "finished-book")
        let reopened = try XCTUnwrap(result)

        XCTAssertEqual(reopened.record?.id, "record-returned")
        XCTAssertEqual(reopened.status, .reading)
        XCTAssertEqual(reopened.currentPage, 0)
        XCTAssertEqual(reopened.previousReadings.map(\.id), ["record-finished-book"])
    }

    func testDidNotFinishReplacesMistakenCompletionWithActiveReading() async throws {
        let tokenStore = InMemoryTokenStore()
        try tokenStore.save("session-token-did-not-finish")
        let authService = try makeAuthService(tokenStore: tokenStore)
        var finished = makeLibraryEntry(id: "mistaken-finish", status: .completed)
        let mistakenCompletion = try XCTUnwrap(finished.record)
        let previousCompletion = APIReadingRecord(
            id: "record-previous", userBookId: finished.id, status: .completed,
            currentPage: 100, totalPagesSnapshot: 100,
            startedAt: "2026-07-01T00:00:00Z",
            completedAt: "2026-07-02T00:00:00Z",
            updatedAt: "2026-07-02T00:00:00Z", book: finished.book
        )
        finished.history = [previousCompletion, mistakenCompletion]
        let journalPersistence = InMemoryPendingMutationJournalDataStore()
        let pendingMutationJournal = KeychainPendingMutationJournal(dataStore: journalPersistence)
        let pendingMutationAccountScope = PendingMutationAccountScope(
            accountID: "account-a",
            journal: pendingMutationJournal
        )
        let store = LibraryStore(
            service: UserBookService(client: authService.apiClient),
            books: [finished],
            pendingMutationJournal: pendingMutationJournal,
            pendingMutationAccountScope: pendingMutationAccountScope
        )
        let requestCounter = RequestCounter()

        MockURLProtocol.asyncRequestHandler = { request in
            let requestNumber = await requestCounter.next()
            switch request.url?.path {
            case "/v1/reading-records/record-mistaken-finish":
                XCTAssertEqual(requestNumber, 1)
                XCTAssertEqual(request.httpMethod, "DELETE")
                let body = try XCTUnwrap(MockURLProtocol.bodyData(for: request))
                let json = try XCTUnwrap(
                    JSONSerialization.jsonObject(with: body) as? [String: String]
                )
                XCTAssertFalse(json["clientMutationId"]?.isEmpty ?? true)
                return (try Self.emptyResponse(for: request, status: 204), Data())
            case "/v1/user-books/mistaken-finish/reading-records":
                XCTAssertEqual(requestNumber, 2)
                XCTAssertEqual(request.httpMethod, "POST")
                return (
                    try Self.emptyResponse(for: request, status: 201),
                    Data(#"{"id":"record-corrected","userBookId":"mistaken-finish","status":"reading","currentPage":0,"totalPagesSnapshot":100,"startedAt":"2026-08-03T00:00:00Z","completedAt":null,"updatedAt":"2026-08-03T00:00:00Z","book":{"id":"book-mistaken-finish","source":"google_books","externalId":"mistaken-finish","title":"A book","subtitle":null,"description":null,"authors":["An author"],"pageCount":100,"publisher":"Publisher","publishedDate":null,"mainCategory":null,"categories":[],"coverImageUrl":null,"language":"en","averageRating":null,"ratingsCount":null}}"#.utf8)
                )
            case "/v1/reading-records/record-mistaken-finish/reset":
                return (
                    try Self.emptyResponse(for: request, status: 409),
                    Data(#"{"code":"INVALID_READING_RECORD_TRANSITION","message":"Completed reading records are final."}"#.utf8)
                )
            default:
                XCTFail("Unexpected request: \(request.url?.path ?? "missing path")")
                throw URLError(.badURL)
            }
        }
        defer { MockURLProtocol.asyncRequestHandler = nil }

        let result = try await store.correctMistakenCompletion(id: "mistaken-finish")
        let corrected = try XCTUnwrap(result)

        let completedRequestCount = await requestCounter.count()
        XCTAssertEqual(completedRequestCount, 2)
        XCTAssertEqual(corrected.record?.id, "record-corrected")
        XCTAssertEqual(corrected.status, .reading)
        XCTAssertEqual(corrected.currentPage, 0)
        XCTAssertEqual(corrected.previousReadings.map(\.id), ["record-previous"])
        let persistedJournal = String(
            decoding: try XCTUnwrap(journalPersistence.data),
            as: UTF8.self
        )
        XCTAssertTrue(persistedJournal.contains("reading.correction.delete"))
        XCTAssertTrue(persistedJournal.contains("reading.correction.start"))
        XCTAssertTrue(persistedJournal.contains("\"phase\":\"completed\""))
    }

    func testRestartedCompletionCorrectionUsesOriginalRecordAfterOlderHistoryBecomesCurrent() async throws {
        let tokenStore = InMemoryTokenStore()
        try tokenStore.save("session-token-restarted-correction")
        let authService = try makeAuthService(tokenStore: tokenStore)
        let finished = makeLibraryEntry(id: "restarted-correction", status: .completed)
        let oldRecord = try XCTUnwrap(finished.record)
        let olderRecord = APIReadingRecord(
            id: "record-older",
            userBookId: finished.id,
            status: .completed,
            currentPage: 80,
            totalPagesSnapshot: 100,
            startedAt: "2026-07-01T00:00:00Z",
            completedAt: "2026-07-02T00:00:00Z",
            updatedAt: "2026-07-02T00:00:00Z",
            book: finished.book
        )
        let reloaded = LibraryBook(
            userBook: finished.userBook,
            record: olderRecord,
            history: [olderRecord]
        )
        let persistence = InMemoryPendingMutationJournalDataStore()
        let journal = KeychainPendingMutationJournal(dataStore: persistence)
        let scope = PendingMutationAccountScope(accountID: "account-a", journal: journal)
        let deletion = PendingMutationIntentDescriptor(
            operation: "reading.correction.delete",
            target: oldRecord.id,
            payload: finished.id
        )
        let replacement = PendingMutationIntentDescriptor(
            operation: "reading.correction.start",
            target: finished.id,
            payload: oldRecord.id
        )
        let createdAt = Date()
        journal.save(mutationID: "delete-id", intent: deletion, accountID: "account-a", createdAt: createdAt)
        journal.mark(mutationID: "delete-id", intent: deletion, accountID: "account-a", phase: .completed)
        journal.save(mutationID: "replacement-id", intent: replacement, accountID: "account-a", createdAt: createdAt)
        let store = LibraryStore(
            service: UserBookService(client: authService.apiClient),
            books: [reloaded],
            pendingMutationJournal: journal,
            pendingMutationAccountScope: scope
        )

        MockURLProtocol.requestHandler = { request in
            XCTAssertEqual(request.httpMethod, "POST")
            XCTAssertEqual(request.url?.path, "/v1/user-books/restarted-correction/reading-records")
            let body = try XCTUnwrap(MockURLProtocol.bodyData(for: request))
            let payload = try XCTUnwrap(JSONSerialization.jsonObject(with: body) as? [String: String])
            XCTAssertEqual(payload["clientMutationId"], "replacement-id")
            return (
                try Self.emptyResponse(for: request, status: 201),
                Data(#"{"id":"record-corrected-after-restart","userBookId":"restarted-correction","status":"reading","currentPage":0,"totalPagesSnapshot":100,"startedAt":"2026-08-03T00:00:00Z","completedAt":null,"updatedAt":"2026-08-03T00:00:00Z","book":{"id":"book-restarted-correction","source":"google_books","externalId":"restarted-correction","title":"A book","subtitle":null,"description":null,"authors":["An author"],"pageCount":100,"publisher":"Publisher","publishedDate":null,"mainCategory":null,"categories":[],"coverImageUrl":null,"language":"en","averageRating":null,"ratingsCount":null}}"#.utf8)
            )
        }
        defer { MockURLProtocol.requestHandler = nil }

        let corrected = try await store.correctMistakenCompletion(id: finished.id)

        XCTAssertEqual(corrected?.record?.id, "record-corrected-after-restart")
        XCTAssertEqual(corrected?.previousReadings.map(\.id), [olderRecord.id])
        XCTAssertEqual(journal.latest(for: replacement, accountID: "account-a")?.phase, .completed)
        XCTAssertEqual(journal.latest(for: deletion, accountID: "account-a")?.phase, .completed)
    }

    func testLatestCompletedCorrectionDoesNotReviveAnOlderExpiredAttempt() {
        let persistence = InMemoryPendingMutationJournalDataStore()
        let journal = KeychainPendingMutationJournal(dataStore: persistence)
        let deletion = PendingMutationIntentDescriptor(
            operation: "reading.correction.delete",
            target: "old-record",
            payload: "book-1"
        )
        let replacement = PendingMutationIntentDescriptor(
            operation: "reading.correction.start",
            target: "book-1",
            payload: "old-record"
        )
        let oldDate = Date(timeIntervalSince1970: 1_000)
        journal.save(mutationID: "old-delete", intent: deletion, accountID: "account-a", createdAt: oldDate)
        journal.mark(mutationID: "old-delete", intent: deletion, accountID: "account-a", phase: .expired)
        journal.save(mutationID: "old-replacement", intent: replacement, accountID: "account-a", createdAt: oldDate)
        journal.mark(mutationID: "old-replacement", intent: replacement, accountID: "account-a", phase: .expired)
        journal.save(
            mutationID: "new-replacement",
            intent: replacement,
            accountID: "account-a",
            createdAt: Date(timeIntervalSince1970: 2_000)
        )
        journal.mark(mutationID: "new-replacement", intent: replacement, accountID: "account-a", phase: .completed)

        let finished = makeLibraryEntry(id: "book-1", status: nil)
        let store = LibraryStore(
            books: [finished],
            pendingMutationJournal: journal,
            accountID: "account-a"
        )

        XCTAssertFalse(store.hasPendingCompletionCorrection(for: "book-1"))
    }

    func testCompletedBookActionsUseDistinctCopyInBothLanguages() {
        let english = BookclubCopy(language: .englishUS)
        let portuguese = BookclubCopy(language: .portugueseBR)

        XCTAssertEqual(english.bookReadAgain, "Reread book")
        XCTAssertEqual(english.bookDidNotFinish, "Undo completion")
        XCTAssertEqual(portuguese.bookReadAgain, "Reler livro")
        XCTAssertEqual(portuguese.bookDidNotFinish, "Desfazer conclusão")
    }

    func testLibraryPreferredFilterFollowsReadingPriority() {
        let finished = makeLibraryEntry(id: "finished", status: .completed)
        let wantToRead = makeLibraryEntry(id: "want", status: nil)
        let store = LibraryStore(books: [finished, wantToRead])

        XCTAssertEqual(store.preferredLibraryFilter, .wantToRead)

        store.books.insert(makeLibraryEntry(id: "reading", status: .reading), at: 0)
        XCTAssertEqual(store.preferredLibraryFilter, .reading)

        store.books = [makeLibraryEntry(id: "paused", status: .paused), wantToRead]
        XCTAssertEqual(store.preferredLibraryFilter, .wantToRead)

        store.books = [makeLibraryEntry(id: "paused", status: .paused), finished]
        XCTAssertEqual(store.preferredLibraryFilter, .paused)

        store.books = [finished]
        XCTAssertEqual(store.preferredLibraryFilter, .finished)

        store.books = []
        XCTAssertEqual(store.preferredLibraryFilter, .all)
    }

    func testBookPageJumpsUseTheOrderedOffsetsAndClampToBookBounds() {
        XCTAssertEqual(bookPageJumpOffsets, [-10, -5, -1, 1, 5, 10])
        XCTAssertEqual(clampedBookPage(from: 3, by: -10, maximum: 100), 0)
        XCTAssertEqual(clampedBookPage(from: 96, by: 10, maximum: 100), 100)
        XCTAssertEqual(clampedBookPage(from: 0, by: -1, maximum: 0), 0)
    }

    func testBookScreenClubConnectionIncludesPausedBookOutsideHomeFocus() {
        let focus = makeLibraryEntry(id: "focus", status: .reading)
        let paused = makeLibraryEntry(id: "paused", status: .paused)
        let club = ClubSummary(
            id: "club-reading",
            name: "Thursday readers",
            memberCount: 4,
            isOwner: false,
            reading: ClubReading(
                book: BookSummary(focus.book),
                targetPage: 100,
                readerPage: 12
            ),
            bookConnections: [
                ClubBookConnection(
                    bookID: focus.book.id,
                    externalID: focus.book.externalId,
                    hasViewerReading: true
                ),
                ClubBookConnection(
                    bookID: paused.book.id,
                    externalID: paused.book.externalId,
                    hasViewerReading: true
                )
            ]
        )
        let store = LibraryStore(books: [focus, paused], clubs: [club])

        XCTAssertEqual(store.connectedClub(for: paused)?.id, club.id)
    }

    func testBookScreenClubConnectionDoesNotTreatClubOriginWantToReadAsConnected() {
        let clubBook = ClubBookConnection(
            bookID: "catalogue-club",
            externalID: "provider-shared",
            hasViewerReading: false
        )
        let club = ClubSummary(
            id: "club-want",
            name: "Thursday readers",
            memberCount: 4,
            isOwner: false,
            reading: nil,
            bookConnections: [clubBook]
        )
        let clubOrigin = makeLibraryEntry(
            id: "club-origin",
            status: nil,
            externalID: "provider-shared",
            bookID: "catalogue-personal",
            origin: "club"
        )
        let personalOrigin = makeLibraryEntry(
            id: "personal-origin",
            status: nil,
            externalID: "provider-shared",
            bookID: "catalogue-personal",
            origin: "personal"
        )
        let store = LibraryStore(clubs: [club])

        XCTAssertNil(store.connectedClub(for: clubOrigin))
        XCTAssertNil(store.connectedClub(for: personalOrigin))
    }

    func testClubTapeMotionAndEmphasisFollowReadingState() {
        XCTAssertTrue(BookclubClubTape.Activity.reading.animates)
        XCTAssertEqual(BookclubClubTape.Activity.reading.saturation, 1)
        XCTAssertFalse(BookclubClubTape.Activity.inactive.animates)
        XCTAssertEqual(
            BookclubClubTape.Activity.inactive.saturation,
            BookclubEmphasis.clubTapeInactiveSaturation
        )
    }

    func testAcceptedClubRemainsVisibleAndRoutesWhenUnrelatedReloadsFail() async throws {
        let tokenStore = InMemoryTokenStore()
        try tokenStore.save("session-token-accepted-club")
        let authService = try makeAuthService(tokenStore: tokenStore)
        let store = LibraryStore(
            service: UserBookService(client: authService.apiClient),
            clubService: ClubService(client: authService.apiClient)
        )
        let coordinator = AppLinkCoordinator()
        let token = validInvitationToken("accepted-club")
        let acceptedClub = Self.clubResponseJSON(id: "club-accepted")
        var navigation = AppShellNavigationState()

        MockURLProtocol.requestHandler = { request in
            switch request.url?.path {
            case "/v1/club-invitations/\(token)/accept":
                return (
                    try Self.emptyResponse(for: request, status: 200),
                    acceptedClub
                )
            case "/v1/clubs", "/v1/user-books", "/v1/reading-records":
                throw URLError(.notConnectedToInternet)
            default:
                XCTFail("Unexpected request: \(request.url?.path ?? "missing path")")
                throw URLError(.badURL)
            }
        }
        defer { MockURLProtocol.requestHandler = nil }

        coordinator.stageInvitation(token: token)
        let intentID = try XCTUnwrap(coordinator.pendingInvitationIntentID)
        XCTAssertTrue(
            coordinator.acceptCurrentInvitation(
                expectedIntentID: intentID,
                accept: { token, mutationID in
                    try await store.acceptClubInvitation(
                        token: token,
                        clientMutationID: mutationID
                    )
                },
                reload: {
                    _ = await store.reloadClubs()
                },
                onRequiresAuthentication: {
                    XCTFail("This fixture has an authenticated session")
                },
                onAccepted: { club in
                    navigation.navigate(.club(club.id))
                },
                upsertAcceptedClub: { club in
                    store.upsertAcceptedClub(club)
                }
            )
        )

        await waitForAcceptanceToSettle(coordinator)

        XCTAssertEqual(store.clubs.map(\.id), ["club-accepted"])
        XCTAssertEqual(navigation.selectedTab, .clubs)
        XCTAssertEqual(navigation.path, [.club("club-accepted")])
        XCTAssertNil(coordinator.pendingInvitationToken)

        // The global reload observes all three failures, but its independent-domain
        // policy must preserve the authoritative Club already published by acceptance.
        await store.reload()
        XCTAssertEqual(store.clubs.map(\.id), ["club-accepted"])
        XCTAssertTrue(store.loadFailed)
    }

    func testObsoleteAcceptanceResponseCannotPublishIntoReplacementIntent() async throws {
        let tokenStore = InMemoryTokenStore()
        try tokenStore.save("session-token-obsolete-accept")
        let authService = try makeAuthService(tokenStore: tokenStore)
        let store = LibraryStore(clubService: ClubService(client: authService.apiClient))
        let coordinator = AppLinkCoordinator()
        let firstToken = validInvitationToken("obsolete-first")
        let secondToken = validInvitationToken("obsolete-second")
        let firstResponseStarted = expectation(description: "first accept response held")
        let firstResponseGate = InvitationAcceptanceGate()
        var routedClubIDs: [String] = []

        MockURLProtocol.asyncRequestHandler = { request in
            let path = request.url?.path ?? ""
            if path == "/v1/club-invitations/\(firstToken)/accept" {
                firstResponseStarted.fulfill()
                await firstResponseGate.wait()
                return (try Self.emptyResponse(for: request, status: 200), Self.clubResponseJSON(id: "club-first"))
            }
            if path == "/v1/club-invitations/\(secondToken)/accept" {
                return (try Self.emptyResponse(for: request, status: 200), Self.clubResponseJSON(id: "club-second"))
            }
            XCTFail("Unexpected request: \(path)")
            throw URLError(.badURL)
        }
        defer { MockURLProtocol.asyncRequestHandler = nil }

        coordinator.stageInvitation(token: firstToken)
        let firstIntentID = try XCTUnwrap(coordinator.pendingInvitationIntentID)
        XCTAssertTrue(
            coordinator.acceptCurrentInvitation(
                expectedIntentID: firstIntentID,
                accept: { token, mutationID in
                    try await store.acceptClubInvitation(token: token, clientMutationID: mutationID)
                },
                reload: {},
                onRequiresAuthentication: { XCTFail("The authenticated fixture must not hand off") },
                onAccepted: { routedClubIDs.append($0.id) },
                upsertAcceptedClub: { store.upsertAcceptedClub($0) }
            )
        )
        await fulfillment(of: [firstResponseStarted], timeout: 1)

        coordinator.stageInvitation(token: secondToken)
        let secondIntentID = try XCTUnwrap(coordinator.pendingInvitationIntentID)
        await firstResponseGate.open()
        await waitForAcceptanceToSettle(coordinator)

        // A's 200 arrived after B replaced it. A pure transport cannot publish A, reload,
        // clear B, report an error, or route to A.
        XCTAssertEqual(store.clubs.map(\.id), [])
        XCTAssertEqual(coordinator.pendingInvitationToken, secondToken)
        XCTAssertEqual(coordinator.pendingInvitationIntentID, secondIntentID)
        XCTAssertEqual(coordinator.acceptanceState, .pending)
        XCTAssertNil(coordinator.invitationFailure)
        XCTAssertEqual(routedClubIDs, [])

        XCTAssertTrue(
            coordinator.acceptCurrentInvitation(
                expectedIntentID: secondIntentID,
                accept: { token, mutationID in
                    try await store.acceptClubInvitation(token: token, clientMutationID: mutationID)
                },
                reload: {},
                onRequiresAuthentication: { XCTFail("The authenticated fixture must not hand off") },
                onAccepted: { routedClubIDs.append($0.id) },
                upsertAcceptedClub: { store.upsertAcceptedClub($0) }
            )
        )
        await waitForAcceptanceToSettle(coordinator)

        XCTAssertEqual(store.clubs.map(\.id), ["club-second"])
        XCTAssertEqual(routedClubIDs, ["club-second"])
        XCTAssertNil(coordinator.pendingInvitationToken)
    }

    func testInitialLoadingRetryDoesNotReplaceAResolvedEmptyLibraryDuringLaterRefreshes() async throws {
        let tokenStore = InMemoryTokenStore()
        try tokenStore.save("session-token-loading-state")
        let authService = try makeAuthService(tokenStore: tokenStore)
        let store = LibraryStore(service: UserBookService(client: authService.apiClient))
        let initialRetryStarted = expectation(description: "initial retry started")
        let refreshRetryStarted = expectation(description: "refresh retry started")
        let initialGate = InvitationAcceptanceGate()
        let refreshGate = InvitationAcceptanceGate()
        let counter = RequestCounter()

        MockURLProtocol.asyncRequestHandler = { request in
            if request.url?.path == "/v1/user-books" {
                switch await counter.next() {
                case 1, 3:
                    throw URLError(.notConnectedToInternet)
                case 2:
                    initialRetryStarted.fulfill()
                    await initialGate.wait()
                default:
                    refreshRetryStarted.fulfill()
                    await refreshGate.wait()
                }
            }
            return (
                try Self.emptyResponse(for: request, status: 200),
                Data(#"{"items":[],"page":1,"hasNextPage":false}"#.utf8)
            )
        }
        defer { MockURLProtocol.asyncRequestHandler = nil }

        XCTAssertTrue(store.isInitialLoad)
        let initialResult = await store.reload()
        XCTAssertFalse(initialResult)
        XCTAssertFalse(store.isInitialLoad)

        let initialRetry = Task { await store.reload() }
        await fulfillment(of: [initialRetryStarted], timeout: 1)
        XCTAssertTrue(store.isInitialLoad)
        await initialGate.open()
        let retryResult = await initialRetry.value
        XCTAssertTrue(retryResult)
        XCTAssertFalse(store.isInitialLoad)

        let refreshResult = await store.reload()
        XCTAssertFalse(refreshResult)
        let refreshRetry = Task { await store.reload() }
        await fulfillment(of: [refreshRetryStarted], timeout: 1)
        XCTAssertTrue(store.isLoading)
        XCTAssertFalse(store.isInitialLoad)
        await refreshGate.open()
        _ = await refreshRetry.value
    }

    func testReloadGenerationFencesOldSuccessWhileNewReloadIsLoading() async throws {
        let tokenStore = InMemoryTokenStore()
        try tokenStore.save("session-token-reload-success-fence")
        let authService = try makeAuthService(tokenStore: tokenStore)
        let clubService = ClubService(client: authService.apiClient)
        let store = LibraryStore(
            service: UserBookService(client: authService.apiClient),
            clubService: clubService
        )
        let oldStarted = expectation(description: "old reload started")
        let newStarted = expectation(description: "new reload started")
        let oldGate = InvitationAcceptanceGate()
        let newGate = InvitationAcceptanceGate()
        let requestCounter = RequestCounter()

        MockURLProtocol.asyncRequestHandler = { request in
            switch request.url?.path {
            case "/v1/clubs":
                let requestNumber = await requestCounter.next()

                if requestNumber == 1 {
                    oldStarted.fulfill()
                    await oldGate.wait()
                    let club = Self.clubResponseJSON(id: "club-old-z")
                    return (
                        try Self.emptyResponse(for: request, status: 200),
                        Data("[\(String(decoding: club, as: UTF8.self))]".utf8)
                    )
                }

                newStarted.fulfill()
                await newGate.wait()
                let club = Self.clubResponseJSON(id: "club-new-y")
                return (
                    try Self.emptyResponse(for: request, status: 200),
                    Data("[\(String(decoding: club, as: UTF8.self))]".utf8)
                )
            case "/v1/user-books", "/v1/reading-records":
                return (
                    try Self.emptyResponse(for: request, status: 200),
                    Data(#"{"items":[],"page":1,"hasNextPage":false}"#.utf8)
                )
            default:
                return (try Self.emptyResponse(for: request, status: 500), Data())
            }
        }
        defer { MockURLProtocol.asyncRequestHandler = nil }

        let oldReload = Task { await store.reload() }
        await fulfillment(of: [oldStarted], timeout: 1)
        let newReload = Task { await store.reload() }
        await fulfillment(of: [newStarted], timeout: 1)

        // Z is the old response. It finishes first, but must not publish clubs, flags,
        // or turn off the loading state owned by Y.
        await oldGate.open()
        _ = await oldReload.value
        XCTAssertTrue(store.isLoading)
        XCTAssertEqual(store.clubs.map(\.id), [])
        XCTAssertFalse(store.loadFailed)
        XCTAssertNil(clubService.snapshot(for: "club-old-z"))
        XCTAssertNil(clubService.snapshot(for: "club-new-y"))

        await newGate.open()
        _ = await newReload.value
        XCTAssertFalse(store.isLoading)
        XCTAssertFalse(store.loadFailed)
        XCTAssertEqual(store.clubs.map(\.id), ["club-new-y"])
        XCTAssertNil(clubService.snapshot(for: "club-old-z"))
        XCTAssertNil(clubService.snapshot(for: "club-new-y"))
    }

    func testReloadGenerationFencesOldSuccessAfterNewError() async throws {
        let tokenStore = InMemoryTokenStore()
        try tokenStore.save("session-token-reload-error-fence")
        let authService = try makeAuthService(tokenStore: tokenStore)
        let clubService = ClubService(client: authService.apiClient)
        let store = LibraryStore(
            service: UserBookService(client: authService.apiClient),
            clubService: clubService
        )
        let oldStarted = expectation(description: "old reload started")
        let newStarted = expectation(description: "new reload started")
        let oldGate = InvitationAcceptanceGate()
        let requestCounter = RequestCounter()

        MockURLProtocol.asyncRequestHandler = { request in
            switch request.url?.path {
            case "/v1/clubs":
                let requestNumber = await requestCounter.next()

                if requestNumber == 1 {
                    oldStarted.fulfill()
                    await oldGate.wait()
                    let club = Self.clubResponseJSON(id: "club-old-z")
                    return (
                        try Self.emptyResponse(for: request, status: 200),
                        Data("[\(String(decoding: club, as: UTF8.self))]".utf8)
                    )
                }

                newStarted.fulfill()
                throw URLError(.notConnectedToInternet)
            case "/v1/user-books", "/v1/reading-records":
                return (
                    try Self.emptyResponse(for: request, status: 200),
                    Data(#"{"items":[],"page":1,"hasNextPage":false}"#.utf8)
                )
            default:
                return (try Self.emptyResponse(for: request, status: 500), Data())
            }
        }
        defer { MockURLProtocol.asyncRequestHandler = nil }

        let oldReload = Task { await store.reload() }
        await fulfillment(of: [oldStarted], timeout: 1)
        let newReload = Task { await store.reload() }
        await fulfillment(of: [newStarted], timeout: 1)

        // The current generation fails first. Its error is visible and its terminal
        // phase owns isLoading; the older success is released only afterwards.
        _ = await newReload.value
        XCTAssertFalse(store.isLoading)
        XCTAssertTrue(store.loadFailed)
        XCTAssertEqual(store.clubs.map(\.id), [])
        XCTAssertNil(clubService.snapshot(for: "club-old-z"))

        await oldGate.open()
        _ = await oldReload.value
        XCTAssertFalse(store.isLoading)
        XCTAssertTrue(store.loadFailed)
        XCTAssertEqual(store.clubs.map(\.id), [])
        XCTAssertNil(clubService.snapshot(for: "club-old-z"))
    }

    func testAcceptedOverlaySurvivesFirstReconciliationAndRetiresOnLaterResponse() async throws {
        let tokenStore = InMemoryTokenStore()
        try tokenStore.save("session-token-overlay-reconcile")
        let authService = try makeAuthService(tokenStore: tokenStore)
        let store = LibraryStore(clubService: ClubService(client: authService.apiClient))
        let requestCounter = RequestCounter()

        MockURLProtocol.asyncRequestHandler = { request in
            guard request.url?.path == "/v1/clubs" else {
                return (try Self.emptyResponse(for: request, status: 500), Data())
            }

            let requestNumber = await requestCounter.next()

            if requestNumber == 1 {
                // The accepted Club is not visible in the eventually-consistent list yet.
                return (try Self.emptyResponse(for: request, status: 200), Data("[]".utf8))
            }

            let club = Self.clubResponseJSON(id: "club-overlay-x")
            return (
                try Self.emptyResponse(for: request, status: 200),
                Data("[\(String(decoding: club, as: UTF8.self))]".utf8)
            )
        }
        defer { MockURLProtocol.asyncRequestHandler = nil }

        store.upsertAcceptedClub(makeTestClub(id: "club-overlay-x"))
        _ = await store.reloadClubs()
        XCTAssertEqual(store.clubs.map(\.id), ["club-overlay-x"])

        _ = await store.reloadClubs()
        XCTAssertEqual(store.clubs.map(\.id), ["club-overlay-x"])
        XCTAssertEqual(store.clubs.filter { $0.id == "club-overlay-x" }.count, 1)
        XCTAssertEqual(store.clubs.first?.memberCount, 0)
    }

    func testClubReloadGenerationAndAcceptedOverlaySurviveOutOfOrderEventuallyConsistentResponses() async throws {
        let tokenStore = InMemoryTokenStore()
        try tokenStore.save("session-token-club-generation")
        let authService = try makeAuthService(tokenStore: tokenStore)
        let store = LibraryStore(clubService: ClubService(client: authService.apiClient))
        let firstListStarted = expectation(description: "old clubs list started")
        let firstListGate = InvitationAcceptanceGate()
        let requestCounter = RequestCounter()

        MockURLProtocol.asyncRequestHandler = { request in
            let path = request.url?.path ?? ""
            if path == "/v1/clubs" {
                let requestNumber = await requestCounter.next()

                switch requestNumber {
                case 1:
                    firstListStarted.fulfill()
                    await firstListGate.wait()
                    return (try Self.emptyResponse(for: request, status: 200), Data("[]".utf8))
                case 2:
                    // The newer response still reflects eventual consistency and does
                    // not contain the just-accepted club.
                    return (try Self.emptyResponse(for: request, status: 200), Data("[]".utf8))
                default:
                    let club = Self.clubResponseJSON(id: "club-overlay")
                    return (try Self.emptyResponse(for: request, status: 200), Data("[\(String(decoding: club, as: UTF8.self))]".utf8))
                }
            }

            // The summary endpoint tolerates an unavailable detail projection. This
            // keeps the test focused on list-generation ordering while still exercising
            // ClubService.listClubSummaries rather than mutating arrays in the test.
            return (try Self.emptyResponse(for: request, status: 500), Data())
        }
        defer { MockURLProtocol.asyncRequestHandler = nil }

        let oldReload = Task { await store.reloadClubs() }
        await fulfillment(of: [firstListStarted], timeout: 1)

        store.upsertAcceptedClub(makeTestClub(id: "club-overlay"))

        let newReload = Task { await store.reloadClubs() }
        let newReloadSucceeded = await newReload.value
        XCTAssertTrue(newReloadSucceeded)
        XCTAssertEqual(store.clubs.map(\.id), ["club-overlay"])

        // The old response lands last and must be fenced out by the newer generation.
        await firstListGate.open()
        let oldReloadSucceeded = await oldReload.value
        XCTAssertTrue(oldReloadSucceeded)
        XCTAssertEqual(store.clubs.map(\.id), ["club-overlay"])

        // A later response that actually contains X is now applicable: retire the
        // overlay and keep exactly one server projection, not a duplicate.
        let finalReloadSucceeded = await store.reloadClubs()
        XCTAssertTrue(finalReloadSucceeded)
        XCTAssertEqual(store.clubs.map(\.id), ["club-overlay"])
        XCTAssertEqual(store.clubs.filter { $0.id == "club-overlay" }.count, 1)
        XCTAssertEqual(store.clubs.first?.memberCount, 0)
    }

    func testGlobalReloadAppliesClubsWhenLibraryDomainFails() async throws {
        let tokenStore = InMemoryTokenStore()
        try tokenStore.save("session-token-club-reload")
        let authService = try makeAuthService(tokenStore: tokenStore)
        let store = LibraryStore(
            service: UserBookService(client: authService.apiClient),
            clubService: ClubService(client: authService.apiClient)
        )
        let clubJSON = Self.clubResponseJSON(id: "club-independent")
        let clubListJSON = Data(
            "[\(String(decoding: clubJSON, as: UTF8.self))]".utf8
        )

        MockURLProtocol.requestHandler = { request in
            switch request.url?.path {
            case "/v1/clubs":
                return (
                    try Self.emptyResponse(for: request, status: 200),
                    clubListJSON
                )
            case "/v1/clubs/club-independent/memberships":
                return (
                    try Self.emptyResponse(for: request, status: 200),
                    Data(#"{"memberships":[]}"#.utf8)
                )
            case "/v1/clubs/club-independent/club-books":
                return (
                    try Self.emptyResponse(for: request, status: 200),
                    Data(#"{"page":1,"limit":100,"hasNextPage":false,"clubBooks":[],"policy":null}"#.utf8)
                )
            case "/v1/clubs/club-independent/readings":
                return (
                    try Self.emptyResponse(for: request, status: 200),
                    Data(#"{"readings":[]}"#.utf8)
                )
            case "/v1/user-books", "/v1/reading-records":
                throw URLError(.notConnectedToInternet)
            default:
                XCTFail("Unexpected request: \(request.url?.path ?? "missing path")")
                throw URLError(.badURL)
            }
        }
        defer { MockURLProtocol.requestHandler = nil }

        await store.reload()

        XCTAssertEqual(store.clubs.map(\.id), ["club-independent"])
        XCTAssertTrue(store.loadFailed)
    }

    func testRemovingClubTombstonesOldResponsesAndFiltersFirstPostRemovalSnapshot() async throws {
        let tokenStore = InMemoryTokenStore()
        try tokenStore.save("session-token-removal-tombstone")
        let authService = try makeAuthService(tokenStore: tokenStore)
        let clubService = ClubService(client: authService.apiClient)
        let store = LibraryStore(
            clubService: clubService,
            clubs: [ClubSummary(apiClub: makeTestClub(id: "club-x"))]
        )
        let oldStarted = expectation(description: "old club response started")
        let oldGate = InvitationAcceptanceGate()
        let requestCounter = RequestCounter()

        MockURLProtocol.asyncRequestHandler = { request in
            guard request.url?.path == "/v1/clubs" else {
                return (try Self.emptyResponse(for: request, status: 500), Data())
            }

            let requestNumber = await requestCounter.next()

            switch requestNumber {
            case 1:
                oldStarted.fulfill()
                await oldGate.wait()
                let club = Self.clubResponseJSON(id: "club-x")
                return (
                    try Self.emptyResponse(for: request, status: 200),
                    Data("[\(String(decoding: club, as: UTF8.self))]".utf8)
                )
            case 2:
                // The first response after removal is stale on the server. The local
                // tombstone must filter X and remain active.
                let club = Self.clubResponseJSON(id: "club-x")
                return (
                    try Self.emptyResponse(for: request, status: 200),
                    Data("[\(String(decoding: club, as: UTF8.self))]".utf8)
                )
            default:
                return (
                    try Self.emptyResponse(for: request, status: 200),
                    Data("[]".utf8)
                )
            }
        }
        defer { MockURLProtocol.asyncRequestHandler = nil }

        let oldReload = Task { await store.reloadClubs() }
        await fulfillment(of: [oldStarted], timeout: 1)
        store.removeClub(id: "club-x")
        XCTAssertEqual(store.clubs.map(\.id), [])

        await oldGate.open()
        _ = await oldReload.value
        XCTAssertEqual(store.clubs.map(\.id), [])
        XCTAssertNil(clubService.snapshot(for: "club-x"))

        _ = await store.reloadClubs()
        XCTAssertEqual(store.clubs.map(\.id), [])
        XCTAssertNil(clubService.snapshot(for: "club-x"))
        _ = await store.reloadClubs()
        XCTAssertEqual(store.clubs.map(\.id), [])
    }

    func testExplicitRejoinRetiresRemovalTombstoneExactlyOnce() async throws {
        let tokenStore = InMemoryTokenStore()
        try tokenStore.save("session-token-removal-rejoin")
        let authService = try makeAuthService(tokenStore: tokenStore)
        let store = LibraryStore(
            clubService: ClubService(client: authService.apiClient),
            clubs: [ClubSummary(apiClub: makeTestClub(id: "club-x"))]
        )

        MockURLProtocol.asyncRequestHandler = { request in
            guard request.url?.path == "/v1/clubs" else {
                return (try Self.emptyResponse(for: request, status: 500), Data())
            }
            let club = Self.clubResponseJSON(id: "club-x")
            return (
                try Self.emptyResponse(for: request, status: 200),
                Data("[\(String(decoding: club, as: UTF8.self))]".utf8)
            )
        }
        defer { MockURLProtocol.asyncRequestHandler = nil }

        store.removeClub(id: "club-x")
        _ = await store.reloadClubs()
        XCTAssertEqual(store.clubs.map(\.id), [])

        store.upsertAcceptedClub(makeTestClub(id: "club-x"))
        XCTAssertEqual(store.clubs.map(\.id), ["club-x"])
        _ = await store.reloadClubs()
        XCTAssertEqual(store.clubs.map(\.id), ["club-x"])
        XCTAssertEqual(store.clubs.filter { $0.id == "club-x" }.count, 1)
    }

    func testClubReadingHistoryIsLimitedToOwnerAndAdmin() {
        XCTAssertTrue(ClubAccess.canViewReadingHistory(role: "owner"))
        XCTAssertTrue(ClubAccess.canViewReadingHistory(role: "admin"))
        XCTAssertFalse(ClubAccess.canViewReadingHistory(role: "member"))
        XCTAssertFalse(ClubAccess.canViewReadingHistory(role: nil))
    }

    func testClubReadingOutcomesKeepNilActiveAndUnknownTerminal() {
        XCTAssertNil(makeClubReading(outcome: nil).typedOutcome)
        XCTAssertEqual(makeClubReading(outcome: "read").typedOutcome, .read)
        XCTAssertEqual(makeClubReading(outcome: "abandoned").typedOutcome, .abandoned)
        XCTAssertEqual(makeClubReading(outcome: "withdrawn").typedOutcome, .withdrawn)
        XCTAssertEqual(
            makeClubReading(outcome: "future_terminal").typedOutcome,
            .unknown("future_terminal")
        )
    }

    func testClubSnapshotSelectsOnlyViewerActiveReadingForRequestedBook() {
        let viewer = makeTestMembership(role: "member")
        let other = APIClubMembership(
            id: contractFixtureUUID(4),
            role: "member",
            state: "active",
            joinedAt: nil,
            blockedAt: nil,
            createdAt: "2026-08-24T00:00:00Z",
            updatedAt: "2026-08-24T00:00:00Z",
            user: nil,
            availableActions: nil
        )
        let active = makeClubReading(
            id: contractFixtureUUID(10),
            membershipID: viewer.id,
            bookID: contractFixtureUUID(20),
            outcome: nil
        )
        let readings = [
            active,
            makeClubReading(
                id: contractFixtureUUID(11),
                membershipID: other.id,
                bookID: active.clubBookId,
                outcome: nil
            ),
            makeClubReading(
                id: contractFixtureUUID(12),
                membershipID: viewer.id,
                bookID: active.clubBookId,
                outcome: "withdrawn"
            ),
            makeClubReading(
                id: contractFixtureUUID(13),
                membershipID: viewer.id,
                bookID: active.clubBookId,
                outcome: "future_terminal"
            )
        ]
        let snapshot = ClubSnapshot(
            club: makeTestClub(viewerMembership: viewer),
            memberships: [viewer, other],
            membershipPolicy: nil,
            books: [],
            readings: readings
        )

        XCTAssertEqual(
            snapshot.viewerActiveReading(for: active.clubBookId)?.id,
            active.id
        )
        XCTAssertNil(snapshot.viewerActiveReading(for: contractFixtureUUID(21)))
        XCTAssertNil(
            ClubSnapshot(
                club: makeTestClub(state: .closed, viewerMembership: viewer),
                memberships: [viewer], membershipPolicy: nil, books: [], readings: [active]
            ).viewerActiveReading(for: active.clubBookId)
        )
        let blocked = makeTestMembership(role: "member", state: "blocked")
        XCTAssertNil(
            ClubSnapshot(
                club: makeTestClub(viewerMembership: blocked),
                memberships: [blocked], membershipPolicy: nil, books: [], readings: [active]
            ).viewerActiveReading(for: active.clubBookId)
        )

        let viewerActive = makeTestMembership(role: "member", state: "active")
        let rosterBlocked = makeTestMembership(role: "member", state: "blocked")
        XCTAssertNil(
            ClubSnapshot(
                club: makeTestClub(viewerMembership: viewerActive),
                memberships: [rosterBlocked], membershipPolicy: nil, books: [], readings: [active]
            ).viewerActiveReading(for: active.clubBookId),
            "A blocked roster projection must not be overridden by an active viewer projection."
        )

        let viewerBlocked = makeTestMembership(role: "member", state: "blocked")
        let rosterActive = makeTestMembership(role: "member", state: "active")
        XCTAssertNil(
            ClubSnapshot(
                club: makeTestClub(viewerMembership: viewerBlocked),
                memberships: [rosterActive], membershipPolicy: nil, books: [], readings: [active]
            ).viewerActiveReading(for: active.clubBookId),
            "A blocked viewer projection must not be overridden by an active roster projection."
        )

        XCTAssertNil(
            ClubSnapshot(
                club: makeTestClub(viewerMembership: viewer),
                memberships: [], membershipPolicy: nil, books: [], readings: [active]
            ).viewerActiveReading(for: active.clubBookId),
            "A missing roster must never authorize ClubReading withdrawal."
        )

        XCTAssertNil(
            ClubSnapshot(
                club: makeTestClub(viewerMembership: viewer),
                memberships: [viewer, viewer], membershipPolicy: nil, books: [], readings: [active]
            ).viewerActiveReading(for: active.clubBookId),
            "A duplicate roster projection must fail closed for withdrawal."
        )

        let roleMismatch = makeTestMembership(id: viewer.id, role: "admin")
        XCTAssertNil(
            ClubSnapshot(
                club: makeTestClub(viewerMembership: viewer),
                memberships: [roleMismatch], membershipPolicy: nil, books: [], readings: [active]
            ).viewerActiveReading(for: active.clubBookId),
            "A viewer/roster role mismatch must never authorize ClubReading withdrawal."
        )

        let unknownRole = makeTestMembership(id: viewer.id, role: "future_role")
        XCTAssertNil(
            ClubSnapshot(
                club: makeTestClub(viewerMembership: viewer),
                memberships: [unknownRole], membershipPolicy: nil, books: [], readings: [active]
            ).viewerActiveReading(for: active.clubBookId),
            "An unknown roster role must fail closed for ClubReading withdrawal."
        )
    }

    func testClubSnapshotReplacementRequiresMatchingReadingMemberAndBook() {
        let viewer = makeTestMembership(role: "member")
        let active = makeClubReading(
            membershipID: viewer.id,
            bookID: contractFixtureUUID(20),
            outcome: nil
        )
        let snapshot = ClubSnapshot(
            club: makeTestClub(viewerMembership: viewer),
            memberships: [viewer], membershipPolicy: nil, books: [], readings: [active]
        )
        let withdrawn = makeClubReading(
            id: active.id,
            membershipID: active.clubMembershipId,
            bookID: active.clubBookId,
            outcome: "withdrawn"
        )

        let replaced = snapshot.replacingClubReading(withdrawn, matching: active)
        XCTAssertEqual(replaced?.readings.first?.outcome, "withdrawn")

        let wrongBook = makeClubReading(
            id: active.id,
            membershipID: active.clubMembershipId,
            bookID: contractFixtureUUID(22),
            outcome: "withdrawn"
        )
        XCTAssertNil(snapshot.replacingClubReading(wrongBook, matching: active))
    }

    func testWithdrawReadingPostsExactContractAndValidatesReturnedIdentity() async throws {
        let authService = try makeAuthService()
        try authService.apiClient.tokenStore.save("session-token-withdraw")
        let service = ClubService(client: authService.apiClient)
        let viewer = makeTestMembership(role: "member")
        let clubID = contractFixtureUUID(1)
        let reading = makeClubReading(
            id: contractFixtureUUID(10),
            membershipID: viewer.id,
            bookID: contractFixtureUUID(20),
            outcome: nil
        )
        service.store(
            ClubSnapshot(
                club: makeTestClub(id: clubID, viewerMembership: viewer),
                memberships: [viewer], membershipPolicy: nil, books: [], readings: [reading]
            )
        )
        let mutationID = "withdraw-mutation-1"
        defer { MockURLProtocol.requestHandler = nil }
        MockURLProtocol.requestHandler = { request in
            XCTAssertEqual(request.httpMethod, "POST")
            XCTAssertEqual(
                request.url?.path,
                "/v1/clubs/\(clubID)/readings/\(reading.id)/withdraw"
            )
            XCTAssertEqual(request.value(forHTTPHeaderField: "Accept"), "application/json")
            XCTAssertEqual(request.value(forHTTPHeaderField: "Content-Type"), "application/json")
            XCTAssertEqual(
                request.value(forHTTPHeaderField: "Authorization"),
                "Bearer session-token-withdraw"
            )
            let body = try XCTUnwrap(MockURLProtocol.bodyData(for: request))
            let object = try XCTUnwrap(JSONSerialization.jsonObject(with: body) as? [String: Any])
            XCTAssertEqual(Set(object.keys), Set(["clientMutationId"]))
            XCTAssertEqual(object["clientMutationId"] as? String, mutationID)
            let response = try self.jsonData([
                "id": reading.id,
                "clubMembershipId": reading.clubMembershipId,
                "clubBookId": reading.clubBookId,
                "outcome": "withdrawn"
            ])
            return (
                try XCTUnwrap(HTTPURLResponse(
                    url: try XCTUnwrap(request.url),
                    statusCode: 200,
                    httpVersion: nil,
                    headerFields: nil
                )),
                response
            )
        }

        let returned = try await service.withdrawReading(
            clubID: clubID,
            readingID: reading.id,
            mutationID: mutationID
        )
        XCTAssertEqual(returned.id, reading.id)
        XCTAssertEqual(returned.clubMembershipId, reading.clubMembershipId)
        XCTAssertEqual(returned.clubBookId, reading.clubBookId)
        XCTAssertEqual(returned.typedOutcome, .withdrawn)
    }

    func testClubReadingWithdrawalCancelSendsNoRequestAndRetryReusesMutationID() async {
        let viewer = makeTestMembership(role: "member")
        let active = makeClubReading(
            membershipID: viewer.id,
            bookID: contractFixtureUUID(20),
            outcome: nil
        )
        let snapshot = ClubSnapshot(
            club: makeTestClub(viewerMembership: viewer),
            memberships: [viewer], membershipPolicy: nil, books: [], readings: [active]
        )

        var requestCount = 0
        var mutationIDs: [String] = []
        let coordinator = ClubReadingWithdrawalCoordinator(
            snapshot: snapshot,
            clubBookID: active.clubBookId,
            withdraw: { _, _, mutationID in
                requestCount += 1
                mutationIDs.append(mutationID)
                if requestCount == 1 {
                    throw APIClientError.transport(URLError(.timedOut))
                }
                return self.makeClubReading(
                    id: active.id,
                    membershipID: active.clubMembershipId,
                    bookID: active.clubBookId,
                    outcome: "withdrawn"
                )
            },
            refresh: {
                snapshot.replacingClubReading(
                    self.makeClubReading(
                        id: active.id,
                        membershipID: active.clubMembershipId,
                        bookID: active.clubBookId,
                        outcome: "withdrawn"
                    ),
                    matching: active
                )!
            },
            reloadLibrary: { true },
            refreshShared: { true },
            idProvider: { "withdraw-intent-1" }
        )

        XCTAssertTrue(coordinator.requestConfirmation())
        coordinator.cancel()
        XCTAssertEqual(requestCount, 0)

        XCTAssertTrue(coordinator.requestConfirmation())
        await coordinator.confirm()
        XCTAssertEqual(coordinator.phase, .retryableFailure)
        XCTAssertEqual(coordinator.retryTarget, .mutation)
        XCTAssertTrue(coordinator.requiresExplicitResolution)
        XCTAssertFalse(coordinator.canDismiss)
        XCTAssertEqual(coordinator.pendingMutationID, "withdraw-intent-1")
        // Interactive dismissal is disabled in the Sheet while this ambiguous intent
        // is pending. The only valid resolutions are retry with this ID or explicit
        // cancellation by the reader.
        await coordinator.retry()
        XCTAssertEqual(mutationIDs, ["withdraw-intent-1", "withdraw-intent-1"])
        XCTAssertEqual(coordinator.phase, .succeeded)
    }

    func testWithdrawalStaleRefreshCannotRestoreActiveOutcome() async {
        let viewer = makeTestMembership(role: "member")
        let active = makeClubReading(
            membershipID: viewer.id,
            bookID: contractFixtureUUID(20),
            outcome: nil
        )
        let withdrawn = makeClubReading(
            id: active.id,
            membershipID: active.clubMembershipId,
            bookID: active.clubBookId,
            outcome: "withdrawn"
        )
        let snapshot = ClubSnapshot(
            club: makeTestClub(viewerMembership: viewer),
            memberships: [viewer], membershipPolicy: nil, books: [], readings: [active]
        )
        var installed: [ClubSnapshot] = []
        let coordinator = ClubReadingWithdrawalCoordinator(
            snapshot: snapshot,
            clubBookID: active.clubBookId,
            withdraw: { _, _, _ in withdrawn },
            refresh: { snapshot },
            installSnapshot: { installed.append($0) },
            reloadLibrary: { true },
            refreshShared: { true },
            idProvider: { "withdraw-intent-stale" }
        )

        XCTAssertTrue(coordinator.requestConfirmation())
        await coordinator.confirm()

        XCTAssertEqual(coordinator.phase, .succeeded)
        XCTAssertEqual(coordinator.snapshot.readings.first?.outcome, "withdrawn")
        XCTAssertEqual(installed.last?.readings.first?.outcome, "withdrawn")
    }

    func testWithdrawalConflictRefreshesAndDoesNotRetryMutation() async {
        let viewer = makeTestMembership(role: "member")
        let active = makeClubReading(
            membershipID: viewer.id,
            bookID: contractFixtureUUID(20),
            outcome: nil
        )
        let terminal = makeClubReading(
            id: active.id,
            membershipID: active.clubMembershipId,
            bookID: active.clubBookId,
            outcome: "abandoned"
        )
        let snapshot = ClubSnapshot(
            club: makeTestClub(viewerMembership: viewer),
            memberships: [viewer], membershipPolicy: nil, books: [], readings: [active]
        )
        var postCount = 0
        let coordinator = ClubReadingWithdrawalCoordinator(
            snapshot: snapshot,
            clubBookID: active.clubBookId,
            withdraw: { _, _, _ in
                postCount += 1
                throw APIClientError.http(
                    status: 409,
                    code: APIErrorCode(rawValue: "CLUB_READING_NOT_ACTIVE"),
                    message: "resolved"
                )
            },
            refresh: {
                snapshot.replacingClubReading(terminal, matching: active)!
            },
            reloadLibrary: { true },
            refreshShared: { true },
            idProvider: { "withdraw-conflict" }
        )

        XCTAssertTrue(coordinator.requestConfirmation())
        await coordinator.confirm()
        XCTAssertEqual(postCount, 1)
        XCTAssertEqual(coordinator.phase, .deterministicFailure)
        XCTAssertEqual(coordinator.retryTarget, .none)
        XCTAssertEqual(coordinator.snapshot.readings.first?.outcome, "abandoned")
        await coordinator.retry()
        XCTAssertEqual(postCount, 1)
    }

    func testWithdrawalCopyDistinguishesClubRemovalFromPersonalAbandonmentInBothLanguages() {
        let english = BookclubCopy(language: .englishUS)
        let portuguese = BookclubCopy(language: .portugueseBR)
        let englishText = english.clubRemoveReadingBody("Dune", "Thursday readers")
        let portugueseText = portuguese.clubRemoveReadingBody("Duna", "Leitores de quinta")
        XCTAssertEqual(
            english.clubRemoveReadingTitle("Dune", "Thursday readers"),
            "Remove the reading of “Dune” from “Thursday readers”?"
        )
        XCTAssertEqual(
            portuguese.clubRemoveReadingTitle("Duna", "Leitores de quinta"),
            "Retirar a leitura de “Duna” do clube “Leitores de quinta”?"
        )

        XCTAssertTrue(english.clubRemoveReadingAction.contains("club"))
        XCTAssertTrue(portuguese.clubRemoveReadingAction.contains("clube"))
        XCTAssertTrue(englishText.contains("personal book"))
        XCTAssertTrue(englishText.contains("abandoned"))
        XCTAssertTrue(portugueseText.contains("livro pessoal"))
        XCTAssertTrue(portugueseText.contains("abandonado"))
        XCTAssertNotEqual(english.clubReadingWithdrawn, english.clubReadingAbandoned)
        XCTAssertNotEqual(portuguese.clubReadingWithdrawn, portuguese.clubReadingAbandoned)
    }

    private func makeLibraryEntry(
        id: String,
        status: ReadingStatus?,
        externalID: String? = nil,
        bookID: String? = nil,
        origin: String = "personal",
        notes: [String] = []
    ) -> LibraryBook {
        let book = APIBook(
            id: bookID ?? "book-\(id)", source: "google_books", externalId: externalID ?? id,
            title: "A book", subtitle: nil, description: nil, authors: ["An author"],
            pageCount: 100, publisher: "Publisher", publishedDate: nil,
            mainCategory: nil, categories: [], coverImageUrl: nil,
            language: "en", averageRating: nil, ratingsCount: nil
        )
        let record = status.map { status in
            APIReadingRecord(
                id: "record-\(id)", userBookId: id, status: status, currentPage: status == .completed ? 100 : 12,
                totalPagesSnapshot: 100, startedAt: "2026-08-01T00:00:00Z",
                completedAt: status == .completed ? "2026-08-02T00:00:00Z" : nil,
                updatedAt: "2026-08-02T00:00:00Z", book: book
            )
        }
        return LibraryBook(
            userBook: APIUserBook(
                id: id, origin: origin, rating: nil, notes: notes,
                createdAt: "2026-08-01T00:00:00Z", updatedAt: "2026-08-01T00:00:00Z", book: book
            ),
            record: record
        )
    }

    private func makeSearchItem(
        externalID: String,
        bookID: String? = nil,
        authors: [String] = ["An author"]
    ) throws -> BookSearchItem {
        var payload: [String: Any] = [
            "source": "google_books",
            "externalId": externalID,
            "title": "A book",
            "authors": authors,
            "publisher": "Publisher"
        ]
        if let bookID {
            payload["id"] = bookID
        }
        return try JSONDecoder().decode(
            BookSearchItem.self,
            from: try JSONSerialization.data(withJSONObject: payload, options: [])
        )
    }

    private static func userBookResponseData(externalID: String) -> Data {
        Data("""
        {"id":"user-book-\(externalID)","origin":"personal","rating":null,"notes":[],"createdAt":"2026-08-01T00:00:00Z","updatedAt":"2026-08-01T00:00:00Z","book":{"id":"catalogue-\(externalID)","source":"google_books","externalId":"\(externalID)","title":"A book","subtitle":null,"description":null,"authors":["An author"],"pageCount":100,"publisher":"Publisher","publishedDate":null,"mainCategory":null,"categories":[],"coverImageUrl":null,"language":"en","averageRating":null,"ratingsCount":null}}
        """.utf8)
    }

    private static func clubResponseJSON(id: String) -> Data {
        Data("""
        {"id":"\(id)","name":"Thursday readers","description":null,"image":null,"state":"open","allowsReadingImport":true,"closedAt":null,"createdAt":"2026-08-19T00:00:00Z","updatedAt":"2026-08-20T00:00:00Z","viewerMembership":{"id":"membership-\(id)","role":"member","state":"active","joinedAt":"2026-08-20T00:00:00Z","blockedAt":null,"createdAt":"2026-08-20T00:00:00Z","updatedAt":"2026-08-20T00:00:00Z"},"availableActions":[],"summary":{"memberCount":0,"bookCount":0,"bookConnections":[],"viewerReading":null}}
        """.utf8)
    }

    func testProfileImageIsStoredSquareAndCanBeCleared() throws {
        let directory = FileManager.default.temporaryDirectory
            .appendingPathComponent(UUID().uuidString)
        let settings = makeSettings(
            region: "US",
            profileImages: ProfileImageStore(directory: directory)
        )
        defer { try? FileManager.default.removeItem(at: directory) }

        try settings.setProfileImage(XCTUnwrap(makeImageData(width: 400, height: 200)))

        let stored = try XCTUnwrap(settings.profileImage)
        XCTAssertEqual(stored.size.width, stored.size.height)

        settings.clearProfileImage()
        XCTAssertNil(settings.profileImage)
    }

    func testProfileImageReferenceIsCompactAndPortable() throws {
        let settings = makeSettings(region: "US")
        let reference = try settings.profileImageReference(
            XCTUnwrap(makeImageData(width: 400, height: 200))
        )

        XCTAssertTrue(reference.hasPrefix("data:image/jpeg;base64,"))
        XCTAssertLessThanOrEqual(reference.utf8.count, 1_900)
        XCTAssertNotNil(reference.bookclubImage)
    }

    func testClubImageReferencePreservesOriginalPNGBytesAndDimensions() throws {
        let settings = makeSettings(region: "US")
        let original = try XCTUnwrap(makeImageData(width: 400, height: 200))
        let reference = try settings.imageReference(original)

        XCTAssertTrue(reference.hasPrefix("data:image/png;base64,"))
        let encoded = String(reference.drop(while: { $0 != "," }).dropFirst())
        XCTAssertEqual(Data(base64Encoded: encoded), original)
        let sourceImage = try XCTUnwrap(UIImage(data: original))
        let decoded = try XCTUnwrap(reference.bookclubImage)
        XCTAssertEqual(decoded.cgImage?.width, sourceImage.cgImage?.width)
        XCTAssertEqual(decoded.cgImage?.height, sourceImage.cgImage?.height)
    }

    func testClubImageReferenceRejectsPayloadLargerThanThreeMegabytes() throws {
        let settings = makeSettings(region: "US")
        let oversized = Data(repeating: 0, count: 3_000_001)

        XCTAssertThrowsError(try settings.imageReference(oversized)) { error in
            guard case ProfileImageError.tooLarge = error else {
                return XCTFail("Expected ProfileImageError.tooLarge, got \(error)")
            }
        }
    }

    func testProfilePhotoRemovalCopyReflectsLoadingStateInBothLanguages() {
        let english = BookclubCopy(language: .englishUS)
        let portuguese = BookclubCopy(language: .portugueseBR)

        XCTAssertEqual(english.photoRemove, "Remove photo")
        XCTAssertEqual(english.photoRemoving, "Removing photo")
        XCTAssertEqual(portuguese.photoRemove, "Remover foto")
        XCTAssertEqual(portuguese.photoRemoving, "Removendo foto")
    }

    func testAppDeepLinkAcceptsBothSupportedFamiliesAndAuthLinks() {
        let linkBaseURL = URL(string: "https://links.example.com")!

        XCTAssertEqual(
            AppDeepLink(
                url: URL(string: "bookclub://auth/verify-email?token=verify-token")!,
                allowedHTTPSBaseURL: linkBaseURL
            ),
            .verifyEmail(token: "verify-token")
        )
        XCTAssertEqual(
            AppDeepLink(
                url: URL(string: "https://links.example.com/password-reset?token=reset-token")!,
                allowedHTTPSBaseURL: linkBaseURL
            ),
            .passwordReset(token: "reset-token")
        )
        XCTAssertEqual(
            AppDeepLink(
                url: URL(string: "https://links.example.com/verify-email?token=verify-token")!,
                allowedHTTPSBaseURL: linkBaseURL
            ),
            .verifyEmail(token: "verify-token")
        )
        XCTAssertEqual(
            AppDeepLink(
                url: URL(string: "https://links.example.com/auth/verify-email?token=verify-token")!,
                allowedHTTPSBaseURL: linkBaseURL
            ),
            .verifyEmail(token: "verify-token")
        )
        XCTAssertEqual(
            AppDeepLink(
                url: URL(string: "bookclub://invite?token=invite-token-aaaaaaaaaaaaaaaaaaaa")!,
                allowedHTTPSBaseURL: linkBaseURL
            ),
            .clubInvitation(token: "invite-token-aaaaaaaaaaaaaaaaaaaa")
        )
        XCTAssertNil(
            AppDeepLink(
                url: URL(string: "https://attacker.example/auth/verify-email?token=verify-token")!,
                allowedHTTPSBaseURL: linkBaseURL
            )
        )
    }

    func testAppDeepLinkRejectsHostileInvitationLinksAndUnrelatedQueries() {
        let linkBaseURL = URL(string: "https://trusted.example")!
        let rejected = [
            "http://trusted.example/invite?token=secret",
            "ftp://trusted.example/invite?token=secret",
            "bookclubx://invite?token=secret",
            "https://evil.example/invite?token=secret",
            "https://trusted.example/invite/extra?token=secret",
            "https://trusted.example/invite?token=",
            "https://trusted.example/invite?token=one&token=two",
            "https://trusted.example/invite?token=secret&source=mail",
            "https://trusted.example:8443/invite?token=secret",
            "https://trusted.example/invite?source=mail&token=secret",
            "https://trusted.example/invite?token=secret#fragment",
            "bookclub://other?token=secret",
            "bookclub://invite/path?token=secret",
            "bookclub://invite:8443?token=secret",
            "bookclub://invite?token=secret&source=mail",
            "bookclub://invite?token=%20",
            "https://trusted.example/invite?token=secret%2Fextra",
            "bookclub://invite?token=secret%3Fextra"
        ]

        for rawURL in rejected {
            XCTAssertNil(
                AppDeepLink(
                    url: URL(string: rawURL)!,
                    allowedHTTPSBaseURL: linkBaseURL
                )
            )
        }
    }

    func testAppDeepLinkMatchesConfiguredPortExactly() {
        let configured = URL(string: "https://trusted.example:8443")!

        XCTAssertEqual(
            AppDeepLink(
                url: URL(string: "https://trusted.example:8443/invite?token=invite-token-aaaaaaaaaaaaaaaaaaaa")!,
                allowedHTTPSBaseURL: configured
            ),
            .clubInvitation(token: "invite-token-aaaaaaaaaaaaaaaaaaaa")
        )
        XCTAssertNil(
            AppDeepLink(
                url: URL(string: "https://trusted.example/invite?token=invite-token-aaaaaaaaaaaaaaaaaaaa")!,
                allowedHTTPSBaseURL: configured
            )
        )
    }

    func testAppDeepLinkRejectsMissingToken() {
        XCTAssertNil(
            AppDeepLink(
                url: URL(string: "bookclub://auth/verify-email")!,
                allowedHTTPSBaseURL: URL(string: "https://trusted.example")!
            )
        )
    }

    func testInvitationFailureCopyUsesStableCodesAndBothLanguages() {
        let english = BookclubCopy(language: .englishUS)
        let portuguese = BookclubCopy(language: .portugueseBR)

        XCTAssertEqual(
            english.clubEnterFailed(code: "INVITATION_ALREADY_ACCEPTED"),
            "This invite has already been used. Ask for a new one."
        )
        XCTAssertEqual(
            english.clubEnterFailed(code: "MEMBERSHIP_ALREADY_EXISTS"),
            "You are already in this club."
        )
        XCTAssertEqual(
            english.clubEnterFailed(code: "UNAUTHORIZED_AFTER_HANDOFF"),
            "We couldn't confirm your session. Close this invite and try again."
        )
        XCTAssertEqual(
            portuguese.clubEnterFailed(code: "INVITATION_REVOKED"),
            "Quem enviou revogou este convite. Peça um novo."
        )
        XCTAssertFalse(
            english.clubEnterFailed(code: "UNKNOWN")
                .contains("backend")
        )
        let connectivity = InvitationFailure(
            code: nil,
            category: .connectivity,
            isTerminal: false
        )
        let unexpected = InvitationFailure(
            code: nil,
            category: .unexpectedResponse,
            isTerminal: false
        )
        XCTAssertFalse(invitationFailureMessage(connectivity, copy: english).isEmpty)
        XCTAssertFalse(invitationFailureMessage(unexpected, copy: portuguese).isEmpty)
    }

    func testPendingInvitationCoordinatorReplacesDeduplicatesAndClearsInMemory() {
        let coordinator = AppLinkCoordinator()

        coordinator.stageInvitation(token: validInvitationToken("first-token"))
        XCTAssertEqual(coordinator.pendingInvitationToken, validInvitationToken("first-token"))
        let firstIntentID = coordinator.pendingInvitationIntentID
        XCTAssertNotNil(firstIntentID)

        coordinator.stageInvitation(token: validInvitationToken("first-token"))
        XCTAssertEqual(coordinator.pendingInvitationToken, validInvitationToken("first-token"))
        XCTAssertEqual(coordinator.pendingInvitationIntentID, firstIntentID)

        coordinator.stageInvitation(token: validInvitationToken("second-token"))
        XCTAssertEqual(coordinator.pendingInvitationToken, validInvitationToken("second-token"))
        XCTAssertNotEqual(coordinator.pendingInvitationIntentID, firstIntentID)

        coordinator.explicitSignOut()
        XCTAssertNil(coordinator.pendingInvitationToken)
        XCTAssertNil(coordinator.pendingInvitationIntentID)

        coordinator.stageInvitation(token: validInvitationToken("first-token"))
        XCTAssertNotEqual(coordinator.pendingInvitationIntentID, firstIntentID)
    }

    func testPendingInvitationCoordinatorPreservesOnlyOneAuthenticationBoundary() {
        let coordinator = AppLinkCoordinator()
        coordinator.stageInvitation(token: validInvitationToken("pending-token"))
        coordinator.preserveInvitationForAuthentication()

        XCTAssertTrue(coordinator.sessionDidSignOut())
        XCTAssertEqual(coordinator.pendingInvitationToken, validInvitationToken("pending-token"))
        coordinator.sessionDidBecomeAuthenticated()
        XCTAssertEqual(coordinator.pendingInvitationToken, validInvitationToken("pending-token"))

        coordinator.explicitSignOut()
        XCTAssertNil(coordinator.pendingInvitationToken)
    }

    func testInvitationSheetDismissClearsRetryableFailureButNotReplacement() async throws {
        let coordinator = AppLinkCoordinator()
        let token = validInvitationToken("dismiss-retry")
        coordinator.stageInvitation(token: token)
        let intentID = try XCTUnwrap(coordinator.pendingInvitationIntentID)

        XCTAssertTrue(
            coordinator.acceptCurrentInvitation(
                expectedIntentID: intentID,
                accept: { _, _ in
                    throw APIClientError.transport(URLError(.timedOut))
                },
                reload: {},
                onRequiresAuthentication: {},
                onAccepted: { _ in XCTFail("A transport failure cannot accept") }
            )
        )
        await waitForAcceptanceToSettle(coordinator)

        XCTAssertEqual(coordinator.acceptanceState, .failed(code: nil, retryKeepsMutationID: true))
        XCTAssertTrue(coordinator.handleInvitationSheetDismiss(expectedIntentID: intentID))
        XCTAssertNil(coordinator.pendingInvitationToken)
        XCTAssertFalse(coordinator.shouldPresentRootInvitation)

        coordinator.stageInvitation(token: validInvitationToken("dismiss-a"))
        let firstIntentID = try XCTUnwrap(coordinator.pendingInvitationIntentID)
        coordinator.stageInvitation(token: validInvitationToken("dismiss-b"))
        let secondIntentID = try XCTUnwrap(coordinator.pendingInvitationIntentID)

        XCTAssertFalse(coordinator.handleInvitationSheetDismiss(expectedIntentID: firstIntentID))
        XCTAssertEqual(coordinator.pendingInvitationIntentID, secondIntentID)
        XCTAssertEqual(coordinator.pendingInvitationToken, validInvitationToken("dismiss-b"))
    }

    func testInvitationSheetDismissPreservesAuthenticationHandoffAndCancelStillClears() throws {
        let coordinator = AppLinkCoordinator()
        let token = validInvitationToken("dismiss-auth")
        coordinator.stageInvitation(token: token)
        let intentID = try XCTUnwrap(coordinator.pendingInvitationIntentID)

        coordinator.preserveInvitationForAuthentication()
        XCTAssertFalse(coordinator.handleInvitationSheetDismiss(expectedIntentID: intentID))
        XCTAssertEqual(coordinator.pendingInvitationToken, token)
        XCTAssertEqual(coordinator.acceptanceState, .awaitingAuthentication)

        coordinator.sessionDidBecomeAuthenticated()
        XCTAssertEqual(coordinator.acceptanceState, .pending)
        XCTAssertTrue(coordinator.cancelInvitation())
        XCTAssertNil(coordinator.pendingInvitationToken)
    }

    func testInvitationAcceptanceCoordinatorSerializesRequestsAndDropsStaleCallbacks() async throws {
        let coordinator = AppLinkCoordinator()
        let firstToken = validInvitationToken("first")
        let secondToken = validInvitationToken("second")
        coordinator.stageInvitation(token: firstToken)
        let firstIntentID = try XCTUnwrap(coordinator.pendingInvitationIntentID)
        let firstRequestStarted = expectation(description: "first accept started")
        let firstRequestGate = InvitationAcceptanceGate()
        var requestedTokens: [String] = []
        var acceptedClubIDs: [String] = []
        var authenticationHandoffs = 0
        var reloadCount = 0

        let accept: (String, String) async throws -> APIClub = { token, _ in
            requestedTokens.append(token)
            if token == firstToken {
                firstRequestStarted.fulfill()
                await firstRequestGate.wait()
                throw APIClientError.http(
                    status: 401,
                    code: APIErrorCode(rawValue: "UNAUTHORIZED"),
                    message: "expired"
                )
            }
            return self.makeTestClub(id: "club-second")
        }

        XCTAssertTrue(
            coordinator.acceptCurrentInvitation(
                expectedIntentID: firstIntentID,
                accept: accept,
                reload: { reloadCount += 1 },
                onRequiresAuthentication: { authenticationHandoffs += 1 },
                onAccepted: { acceptedClubIDs.append($0.id) }
            )
        )
        await fulfillment(of: [firstRequestStarted], timeout: 1)

        coordinator.stageInvitation(token: secondToken)
        let secondIntentID = try XCTUnwrap(coordinator.pendingInvitationIntentID)
        XCTAssertNotEqual(firstIntentID, secondIntentID)
        XCTAssertFalse(
            coordinator.acceptCurrentInvitation(
                expectedIntentID: secondIntentID,
                accept: accept,
                reload: { reloadCount += 1 },
                onRequiresAuthentication: { authenticationHandoffs += 1 },
                onAccepted: { acceptedClubIDs.append($0.id) }
            )
        )

        await firstRequestGate.open()
        await waitForAcceptanceToSettle(coordinator)

        // A's 401 was stale: it did not expire the session, report an error on B, or
        // route to a club. B is still the one pending action and the gate is free.
        XCTAssertEqual(authenticationHandoffs, 0)
        XCTAssertEqual(acceptedClubIDs, [])
        XCTAssertEqual(reloadCount, 0)
        XCTAssertEqual(coordinator.pendingInvitationToken, secondToken)
        XCTAssertEqual(coordinator.acceptanceState, .pending)
        XCTAssertEqual(coordinator.maxConcurrentAccepts, 1)

        let secondAccepted = expectation(description: "second accept routed")
        XCTAssertTrue(
            coordinator.acceptCurrentInvitation(
                expectedIntentID: secondIntentID,
                accept: accept,
                reload: { reloadCount += 1 },
                onRequiresAuthentication: { authenticationHandoffs += 1 },
                onAccepted: {
                    acceptedClubIDs.append($0.id)
                    secondAccepted.fulfill()
                }
            )
        )
        await fulfillment(of: [secondAccepted], timeout: 1)
        await waitForAcceptanceToSettle(coordinator)

        XCTAssertEqual(requestedTokens, [firstToken, secondToken])
        XCTAssertEqual(acceptedClubIDs, ["club-second"])
        XCTAssertEqual(reloadCount, 1)
        XCTAssertNil(coordinator.pendingInvitationToken)
        XCTAssertEqual(coordinator.activeAcceptCount, 0)
    }

    func testInvitationAcceptanceUsesOneAuthenticationHandoffAndKeepsIntentOwnership() async throws {
        let coordinator = AppLinkCoordinator()
        let authToken = validInvitationToken("auth-required")
        coordinator.stageInvitation(token: authToken)
        let intentID = try XCTUnwrap(coordinator.pendingInvitationIntentID)
        var mutationIDs: [String] = []
        var handoffs = 0

        let unauthorized: (String, String) async throws -> APIClub = { _, mutationID in
            mutationIDs.append(mutationID)
            throw APIClientError.http(
                status: 401,
                code: APIErrorCode(rawValue: "UNAUTHORIZED"),
                message: "expired"
            )
        }

        XCTAssertTrue(
            coordinator.acceptCurrentInvitation(
                expectedIntentID: intentID,
                accept: unauthorized,
                reload: {},
                onRequiresAuthentication: {
                    handoffs += 1
                    coordinator.preserveInvitationForAuthentication()
                },
                onAccepted: { _ in XCTFail("Unauthorized acceptance cannot succeed") }
            )
        )
        await waitForAcceptanceToSettle(coordinator)

        XCTAssertEqual(handoffs, 1)
        XCTAssertTrue(coordinator.authenticationHandoffAlreadyAttempted)
        XCTAssertEqual(coordinator.acceptanceState, .awaitingAuthentication)
        let firstMutationID = try XCTUnwrap(coordinator.pendingClientMutationID)
        XCTAssertEqual(firstMutationID, intentID.uuidString)
        XCTAssertFalse(coordinator.cancelInvitation())
        XCTAssertEqual(coordinator.pendingInvitationToken, authToken)

        XCTAssertTrue(coordinator.sessionDidSignOut())
        coordinator.sessionDidBecomeAuthenticated()
        XCTAssertEqual(coordinator.acceptanceState, .pending)
        XCTAssertTrue(
            coordinator.acceptCurrentInvitation(
                expectedIntentID: intentID,
                accept: unauthorized,
                reload: {},
                onRequiresAuthentication: { handoffs += 1 },
                onAccepted: { _ in XCTFail("Unauthorized acceptance cannot succeed") }
            )
        )
        await waitForAcceptanceToSettle(coordinator)

        XCTAssertEqual(handoffs, 1)
        XCTAssertEqual(mutationIDs, [firstMutationID, firstMutationID])
        XCTAssertEqual(coordinator.acceptanceState, .terminal(code: "UNAUTHORIZED_AFTER_HANDOFF"))
        XCTAssertNil(coordinator.pendingClientMutationID)
        XCTAssertEqual(coordinator.pendingInvitationToken, authToken)
        XCTAssertFalse(coordinator.canAcceptCurrentInvitation)
        XCTAssertFalse(
            coordinator.acceptCurrentInvitation(
                expectedIntentID: intentID,
                accept: unauthorized,
                reload: {},
                onRequiresAuthentication: { XCTFail("A second unauthorized result is terminal") },
                onAccepted: { _ in XCTFail("A terminal invitation cannot route") }
            )
        )
        XCTAssertEqual(mutationIDs, [firstMutationID, firstMutationID])
    }

    func testInvitationAcceptanceRetainsMutationOnlyForTransportAndRenewsAfterDeterministicFailure() async throws {
        let coordinator = AppLinkCoordinator()
        coordinator.stageInvitation(token: validInvitationToken("retry-policy"))
        let intentID = try XCTUnwrap(coordinator.pendingInvitationIntentID)
        var mutationIDs: [String] = []

        let transportFailure: (String, String) async throws -> APIClub = { _, mutationID in
            mutationIDs.append(mutationID)
            throw APIClientError.transport(URLError(.timedOut))
        }
        XCTAssertTrue(
            coordinator.acceptCurrentInvitation(
                expectedIntentID: intentID,
                accept: transportFailure,
                reload: {},
                onRequiresAuthentication: {},
                onAccepted: { _ in XCTFail("Transport failure cannot succeed") }
            )
        )
        await waitForAcceptanceToSettle(coordinator)

        let transportMutationID = try XCTUnwrap(coordinator.pendingClientMutationID)
        XCTAssertEqual(coordinator.acceptanceState, .failed(code: nil, retryKeepsMutationID: true))

        let deterministicFailure: (String, String) async throws -> APIClub = { _, mutationID in
            mutationIDs.append(mutationID)
            throw APIClientError.http(
                status: 410,
                code: APIErrorCode(rawValue: "INVITATION_EXPIRED"),
                message: "expired"
            )
        }
        XCTAssertTrue(
            coordinator.acceptCurrentInvitation(
                expectedIntentID: intentID,
                accept: deterministicFailure,
                reload: {},
                onRequiresAuthentication: {},
                onAccepted: { _ in XCTFail("Expired invitation cannot succeed") }
            )
        )
        await waitForAcceptanceToSettle(coordinator)

        XCTAssertEqual(mutationIDs, [transportMutationID, transportMutationID])
        XCTAssertNil(coordinator.pendingClientMutationID)
        XCTAssertEqual(
            coordinator.acceptanceState,
            .terminal(code: "INVITATION_EXPIRED")
        )
        XCTAssertTrue(coordinator.invitationFailure?.isTerminal == true)
        XCTAssertEqual(coordinator.invitationFailure?.category, .deterministic)
        XCTAssertFalse(coordinator.canAcceptCurrentInvitation)

        let replacementFailure: (String, String) async throws -> APIClub = { _, mutationID in
            mutationIDs.append(mutationID)
            throw APIClientError.decoding(URLError(.cannotDecodeContentData))
        }
        XCTAssertFalse(
            coordinator.acceptCurrentInvitation(
                expectedIntentID: intentID,
                accept: replacementFailure,
                reload: {},
                onRequiresAuthentication: {},
                onAccepted: { _ in XCTFail("Decoding failure cannot succeed") }
            )
        )
        await waitForAcceptanceToSettle(coordinator)

        XCTAssertEqual(mutationIDs.count, 2)
        XCTAssertNil(coordinator.pendingClientMutationID)
    }

    func testManualInvitationUsesRootCoordinatorAcrossUnauthorizedHandoffAndLogin() async throws {
        let coordinator = AppLinkCoordinator()
        coordinator.beginManualPresentation()
        let manualToken = validInvitationToken("manual-token")
        let adopted = try XCTUnwrap(coordinator.adoptManualInvitation(token: manualToken))
        let intentID = adopted.id
        let mutationID = try XCTUnwrap(adopted.clientMutationID)
        var requestMutationIDs: [String] = []
        var handoffs = 0
        var routedClubID: String?
        var navigation = AppShellNavigationState()
        var attempt = 0

        let accept: (String, String) async throws -> APIClub = { token, requestID in
            XCTAssertEqual(token, manualToken)
            requestMutationIDs.append(requestID)
            attempt += 1
            if attempt == 1 {
                throw APIClientError.http(
                    status: 401,
                    code: APIErrorCode(rawValue: "UNAUTHORIZED"),
                    message: "expired"
                )
            }
            return self.makeTestClub(id: "club-manual")
        }

        XCTAssertTrue(
            coordinator.acceptCurrentInvitation(
                expectedIntentID: intentID,
                accept: accept,
                reload: {},
                onRequiresAuthentication: {
                    handoffs += 1
                    coordinator.preserveInvitationForAuthentication()
                    coordinator.releaseManualPresentationForAuthentication()
                    XCTAssertTrue(coordinator.sessionDidSignOut())
                },
                onAccepted: {
                    routedClubID = $0.id
                    navigation.navigate(.club($0.id))
                }
            )
        )
        await waitForAcceptanceToSettle(coordinator)

        XCTAssertEqual(coordinator.acceptanceState, .awaitingAuthentication)
        XCTAssertEqual(coordinator.pendingInvitationToken, manualToken)
        XCTAssertEqual(coordinator.pendingClientMutationID, mutationID)
        XCTAssertEqual(handoffs, 1)
        XCTAssertFalse(coordinator.cancelInvitation())

        // This is the production login/restore boundary. No setter or clear shortcut is
        // used; the same in-memory intent becomes pending again for an explicit Join.
        coordinator.sessionDidBecomeAuthenticated()
        XCTAssertEqual(coordinator.pendingInvitationIntentID, intentID)
        XCTAssertEqual(coordinator.pendingClientMutationID, mutationID)
        XCTAssertEqual(coordinator.acceptanceState, .pending)

        XCTAssertTrue(
            coordinator.acceptCurrentInvitation(
                expectedIntentID: intentID,
                accept: accept,
                reload: {},
                onRequiresAuthentication: { XCTFail("The one handoff must not loop") },
                onAccepted: {
                    routedClubID = $0.id
                    navigation.navigate(.club($0.id))
                }
            )
        )
        await waitForAcceptanceToSettle(coordinator)

        XCTAssertEqual(requestMutationIDs, [mutationID, mutationID])
        XCTAssertEqual(routedClubID, "club-manual")
        XCTAssertEqual(navigation.selectedTab, .clubs)
        XCTAssertEqual(navigation.path, [.club("club-manual")])
        XCTAssertNil(coordinator.pendingInvitationToken)
        XCTAssertEqual(coordinator.activeAcceptCount, 0)
    }

    func testManualInvitationRejectsContractInvalidTokensBeforeIntentOrPost() async throws {
        let service = try makeAuthService()
        let clubService = ClubService(client: service.apiClient)
        try service.apiClient.tokenStore.save("session-token-1")
        let coordinator = AppLinkCoordinator()
        let tooShort = String(repeating: "a", count: InvitationTokenPolicy.minimumLength - 1)
        let tooLong = String(repeating: "a", count: InvitationTokenPolicy.maximumLength + 1)
        let forbiddenCharacter = String(repeating: "a", count: InvitationTokenPolicy.minimumLength - 1) + "!"
        let invalidTokens = [tooShort, tooLong, forbiddenCharacter]
        var postCount = 0

        MockURLProtocol.requestHandler = { request in
            postCount += 1
            return (
                try XCTUnwrap(HTTPURLResponse(
                    url: try XCTUnwrap(request.url),
                    statusCode: 500,
                    httpVersion: nil,
                    headerFields: nil
                )),
                Data()
            )
        }

        for token in invalidTokens {
            XCTAssertNil(InvitationTokenPolicy.normalizedManualValue(token))
            XCTAssertNil(coordinator.adoptManualInvitation(token: token))
            do {
                _ = try await clubService.acceptInvitation(
                    token: token,
                    clientMutationID: "must-not-be-created"
                )
                XCTFail("An invalid token must not be sent to the API.")
            } catch ClubServiceError.emptyInvitationToken {
                // The same production validation rejects before intent or UUID creation.
            }
        }

        XCTAssertNil(coordinator.pendingInvitationIntentID)
        XCTAssertNil(coordinator.pendingClientMutationID)
        XCTAssertEqual(coordinator.activeAcceptCount, 0)
        XCTAssertEqual(postCount, 0)
        XCTAssertEqual(
            BookclubCopy(language: .englishUS).clubEnterFailed(code: "INVALID_TOKEN"),
            "This invite link is invalid. Ask for a new one."
        )
        XCTAssertEqual(
            BookclubCopy(language: .portugueseBR).clubEnterFailed(code: "INVALID_TOKEN"),
            "Este link de convite é inválido. Peça um novo."
        )
        MockURLProtocol.requestHandler = nil
    }

    func testAcceptanceGateStaysOccupiedThroughReloadAndDropsObsoleteRoute() async throws {
        let coordinator = AppLinkCoordinator()
        let firstReloadToken = validInvitationToken("first-reload")
        let secondReloadToken = validInvitationToken("second-reload")
        coordinator.stageInvitation(token: firstReloadToken)
        let firstIntentID = try XCTUnwrap(coordinator.pendingInvitationIntentID)
        let reloadStarted = expectation(description: "reload started")
        let reloadGate = InvitationAcceptanceGate()
        var routedClubIDs: [String] = []

        XCTAssertTrue(
            coordinator.acceptCurrentInvitation(
                expectedIntentID: firstIntentID,
                accept: { _, _ in self.makeTestClub(id: "club-first") },
                reload: {
                    reloadStarted.fulfill()
                    await reloadGate.wait()
                },
                onRequiresAuthentication: {},
                onAccepted: { routedClubIDs.append($0.id) }
            )
        )
        await fulfillment(of: [reloadStarted], timeout: 1)

        XCTAssertTrue(coordinator.isAccepting)
        XCTAssertFalse(coordinator.cancelInvitation())
        XCTAssertFalse(
            coordinator.acceptCurrentInvitation(
                expectedIntentID: firstIntentID,
                accept: { _, _ in self.makeTestClub(id: "club-duplicate") },
                reload: {},
                onRequiresAuthentication: {},
                onAccepted: { _ in XCTFail("A second acceptance cannot start during reload") }
            )
        )

        // A new link can replace the visible intent while A is in its post-success work.
        // A's callback must not clear or route B when the reload gate opens.
        coordinator.stageInvitation(token: secondReloadToken)
        await reloadGate.open()
        await waitForAcceptanceToSettle(coordinator)

        XCTAssertEqual(coordinator.pendingInvitationToken, secondReloadToken)
        XCTAssertEqual(coordinator.acceptanceState, .pending)
        XCTAssertEqual(routedClubIDs, [])
        XCTAssertEqual(coordinator.activeAcceptCount, 0)
        XCTAssertEqual(coordinator.maxConcurrentAccepts, 1)
    }

    func testIssueCoordinatorReleasesCancellationForSameMutationReplay() async throws {
        let coordinator = InvitationIssueCoordinator()
        let firstMutationID = try XCTUnwrap(coordinator.reserve())
        XCTAssertNil(coordinator.reserve())
        XCTAssertTrue(coordinator.isCreating)
        XCTAssertFalse(coordinator.canDismiss)

        let requestStarted = expectation(description: "issue request started")
        let requestGate = InvitationAcceptanceGate()
        var mutationIDs: [String] = []
        var concurrent = 0
        var maxConcurrent = 0

        let request = Task {
            try? await coordinator.execute { mutationID in
                mutationIDs.append(mutationID)
                concurrent += 1
                maxConcurrent = max(maxConcurrent, concurrent)
                requestStarted.fulfill()
                await requestGate.wait()
                concurrent -= 1
                return "issued"
            }
        }
        await fulfillment(of: [requestStarted], timeout: 1)

        XCTAssertTrue(coordinator.isCreating)
        XCTAssertNil(coordinator.reserve())
        await requestGate.open()
        _ = await request.value

        XCTAssertEqual(mutationIDs, [firstMutationID])
        XCTAssertEqual(maxConcurrent, 1)
        XCTAssertFalse(coordinator.isCreating)
        XCTAssertTrue(coordinator.canDismiss)
        XCTAssertNil(coordinator.clientMutationID)

        let cancellationMutationID = try XCTUnwrap(coordinator.reserve())
        do {
            _ = try await coordinator.execute { _ in
                throw CancellationError()
            }
            XCTFail("Cancellation should be propagated")
        } catch is CancellationError {
            // The awaited operation has settled, so Cancel/Create are safe again while
            // the same mutation ID remains available for replay.
        }
        XCTAssertEqual(coordinator.clientMutationID, cancellationMutationID)
        XCTAssertFalse(coordinator.isCreating)
        XCTAssertTrue(coordinator.canDismiss)

        var replayIDs: [String] = []
        let replayMutationID = try XCTUnwrap(coordinator.reserve())
        XCTAssertEqual(replayMutationID, cancellationMutationID)
        _ = try await coordinator.execute { mutationID in
            replayIDs.append(mutationID)
            return "replayed"
        }
        XCTAssertEqual(replayIDs, [cancellationMutationID])
        XCTAssertFalse(coordinator.isCreating)
        XCTAssertNil(coordinator.clientMutationID)
    }

    func testAcceptanceFailureProjectionAlwaysHasLocalizedCopyWithoutStableCode() async throws {
        let cases: [(Error, InvitationFailureCategory, Bool)] = [
            (APIClientError.transport(URLError(.timedOut)), .connectivity, true),
            (APIClientError.emptyResponse, .unexpectedResponse, false),
            (APIClientError.decoding(URLError(.cannotDecodeContentData)), .unexpectedResponse, false),
            (APIClientError.invalidResponse, .unexpectedResponse, false),
            (NSError(domain: "BookclubTests", code: 1), .unexpectedResponse, false)
        ]

        for (index, item) in cases.enumerated() {
            let coordinator = AppLinkCoordinator()
            coordinator.stageInvitation(token: validInvitationToken("failure-\(index)"))
            let intentID = try XCTUnwrap(coordinator.pendingInvitationIntentID)
            var requestMutationIDs: [String] = []
            XCTAssertTrue(
                coordinator.acceptCurrentInvitation(
                    expectedIntentID: intentID,
                    accept: { _, mutationID in
                        requestMutationIDs.append(mutationID)
                        throw item.0
                    },
                    reload: {},
                    onRequiresAuthentication: {},
                    onAccepted: { _ in XCTFail("A failure cannot route") }
                )
            )
            await waitForAcceptanceToSettle(coordinator)

            let failure = try XCTUnwrap(coordinator.invitationFailure)
            XCTAssertEqual(failure.category, item.1)
            XCTAssertEqual(
                coordinator.acceptanceState,
                .failed(code: failure.code, retryKeepsMutationID: item.2)
            )
            let englishMessage = invitationFailureMessage(
                failure,
                copy: BookclubCopy(language: .englishUS)
            )
            let portugueseMessage = invitationFailureMessage(
                failure,
                copy: BookclubCopy(language: .portugueseBR)
            )
            XCTAssertFalse(englishMessage.isEmpty)
            XCTAssertFalse(portugueseMessage.isEmpty)

            XCTAssertTrue(
                coordinator.acceptCurrentInvitation(
                    expectedIntentID: intentID,
                    accept: { _, mutationID in
                        requestMutationIDs.append(mutationID)
                        throw item.0
                    },
                    reload: {},
                    onRequiresAuthentication: {},
                    onAccepted: { _ in XCTFail("A failure cannot route") }
                )
            )
            await waitForAcceptanceToSettle(coordinator)
            if item.1 == .connectivity {
                XCTAssertEqual(requestMutationIDs[0], requestMutationIDs[1])
            } else {
                XCTAssertNotEqual(requestMutationIDs[0], requestMutationIDs[1])
            }
        }
    }

    func testTerminalAcceptanceCodesDisableJoinAndDoNotCreateAnotherPost() async throws {
        let terminalCodes = [
            "INVITATION_EXPIRED",
            "TOKEN_EXPIRED",
            "INVITATION_REVOKED",
            "INVITATION_ALREADY_ACCEPTED",
            "INVITATION_NOT_FOUND",
            "INVALID_TOKEN",
            "MEMBERSHIP_ALREADY_EXISTS",
            "CLUB_CAPACITY_REACHED",
            "CLUB_CLOSED",
            "USER_CLUB_LIMIT_REACHED",
            "FORBIDDEN",
            "MEMBERSHIP_NOT_ACTIVE",
            "MEMBERSHIP_NOT_FOUND",
            "NOT_FOUND",
            "BAD_REQUEST",
            "INVALID_BODY",
            "INVALID_PARAMS",
            "UNPROCESSABLE_ENTITY"
        ]

        for code in terminalCodes {
            let coordinator = AppLinkCoordinator()
            coordinator.stageInvitation(token: validInvitationToken("terminal-token"))
            let intentID = try XCTUnwrap(coordinator.pendingInvitationIntentID)
            var postCount = 0
            let failure: (String, String) async throws -> APIClub = { _, _ in
                postCount += 1
                throw APIClientError.http(
                    status: code == "INVITATION_EXPIRED" ? 401 : 400,
                    code: APIErrorCode(rawValue: code),
                    message: "ignored"
                )
            }

            XCTAssertTrue(
                coordinator.acceptCurrentInvitation(
                    expectedIntentID: intentID,
                    accept: failure,
                    reload: {},
                    onRequiresAuthentication: {},
                    onAccepted: { _ in XCTFail("Terminal acceptance cannot route") }
                )
            )
            await waitForAcceptanceToSettle(coordinator)
            XCTAssertEqual(coordinator.acceptanceState, .terminal(code: code))
            XCTAssertTrue(coordinator.invitationFailure?.isTerminal == true)
            XCTAssertFalse(coordinator.canAcceptCurrentInvitation)
            XCTAssertFalse(
                coordinator.acceptCurrentInvitation(
                    expectedIntentID: intentID,
                    accept: failure,
                    reload: {},
                    onRequiresAuthentication: {},
                    onAccepted: { _ in XCTFail("Terminal acceptance cannot retry") }
                )
            )
            XCTAssertEqual(postCount, 1)
        }
    }

    func testInvitationLifecycleHooksRetainRestorePendingAndExplicitlyClearSignOut() {
        let coordinator = AppLinkCoordinator()
        coordinator.stageInvitation(token: validInvitationToken("restore-pending"))
        let intentID = coordinator.pendingInvitationIntentID

        coordinator.sessionDidBecomeAuthenticated()
        XCTAssertEqual(coordinator.pendingInvitationIntentID, intentID)
        XCTAssertEqual(coordinator.acceptanceState, .pending)

        coordinator.explicitSignOut()
        XCTAssertNil(coordinator.pendingInvitationToken)

        let authHandoffToken = validInvitationToken("auth-handoff")
        coordinator.stageInvitation(token: authHandoffToken)
        coordinator.preserveInvitationForAuthentication()
        XCTAssertTrue(coordinator.sessionDidSignOut())
        XCTAssertEqual(coordinator.pendingInvitationToken, authHandoffToken)
        coordinator.sessionDidBecomeAuthenticated()
        XCTAssertEqual(coordinator.pendingInvitationToken, authHandoffToken)
        XCTAssertEqual(coordinator.acceptanceState, .pending)
    }

    func testAppIconMapsBackFromItsAlternateName() {
        XCTAssertEqual(AppIcon.forAlternateName(nil), .nooklingA1)
        XCTAssertEqual(AppIcon.forAlternateName("AppIconA2"), .nooklingA2)
        XCTAssertEqual(AppIcon.forAlternateName("AppIconA3"), .nooklingA3)
        XCTAssertEqual(AppIcon.forAlternateName("AppIconA4"), .nooklingA4)
        XCTAssertEqual(AppIcon.forAlternateName("AppIconA5"), .nooklingA5)
        XCTAssertEqual(AppIcon.forAlternateName("AppIconA6"), .nooklingA6)
        XCTAssertEqual(AppIcon.forAlternateName("Something else"), .nooklingA1)
    }

    func testAuthServiceCapturesTokenAndRestoresSession() async throws {
        let configuration = try AppConfiguration(infoDictionary: [
            "API_BASE_URL": "https://bookclub-api-staging.vercel.app",
            "APP_LINK_BASE_URL": "https://bookclub-api-staging.vercel.app"
        ])
        let tokenStore = InMemoryTokenStore()

        let sessionConfiguration = URLSessionConfiguration.ephemeral
        sessionConfiguration.protocolClasses = [MockURLProtocol.self]
        let session = URLSession(configuration: sessionConfiguration)
        let userJSON = Data("""
        {"user":{"id":"user-1","name":"Alex Reader","email":"reader@example.com","emailVerified":false,"image":null}}
        """.utf8)

        MockURLProtocol.requestHandler = { request in
            XCTAssertEqual(request.httpMethod, "POST")
            XCTAssertEqual(request.url?.path, "/v1/auth/sign-in")
            XCTAssertNil(request.value(forHTTPHeaderField: "Authorization"))

            let body = try XCTUnwrap(MockURLProtocol.bodyData(for: request))
            let json = try XCTUnwrap(
                JSONSerialization.jsonObject(with: body) as? [String: String]
            )
            XCTAssertEqual(json["email"], "reader@example.com")
            XCTAssertEqual(json["password"], "correct-horse")

            return (
                try XCTUnwrap(HTTPURLResponse(
                    url: try XCTUnwrap(request.url),
                    statusCode: 200,
                    httpVersion: nil,
                    headerFields: ["set-auth-token": "session-token-1"]
                )),
                userJSON
            )
        }

        let service = AuthService(
            configuration: configuration,
            session: session,
            tokenStore: tokenStore
        )
        let signedInUser = try await service.signIn(
            email: "reader@example.com",
            password: "correct-horse"
        )

        XCTAssertEqual(signedInUser.id, "user-1")
        XCTAssertEqual(try tokenStore.read(), "session-token-1")

        MockURLProtocol.requestHandler = { request in
            XCTAssertEqual(request.httpMethod, "GET")
            XCTAssertEqual(request.url?.path, "/v1/auth/me")
            XCTAssertEqual(
                request.value(forHTTPHeaderField: "Authorization"),
                "Bearer session-token-1"
            )

            return (
                try XCTUnwrap(HTTPURLResponse(
                    url: try XCTUnwrap(request.url),
                    statusCode: 200,
                    httpVersion: nil,
                    headerFields: nil
                )),
                userJSON
            )
        }

        service.currentUser = nil
        try await service.restoreSession()
        XCTAssertEqual(service.currentUser?.email, "reader@example.com")

        MockURLProtocol.requestHandler = nil
    }

    func testActiveSceneRefetchesVerifiedAccountAfterExternalConfirmation() async throws {
        let tokenStore = InMemoryTokenStore()
        try tokenStore.save("session-token-foreground-refresh")
        let service = try makeAuthService(tokenStore: tokenStore)
        service.currentUser = AuthUser(
            id: "user-1",
            name: "Alex Reader",
            email: "reader@example.com",
            emailVerified: false,
            image: nil
        )
        let requestCounter = RequestCounter()

        MockURLProtocol.asyncRequestHandler = { request in
            let requestNumber = await requestCounter.next()
            XCTAssertEqual(requestNumber, 1)
            XCTAssertEqual(request.httpMethod, "GET")
            XCTAssertEqual(request.url?.path, "/v1/auth/me")
            XCTAssertEqual(
                request.value(forHTTPHeaderField: "Authorization"),
                "Bearer session-token-foreground-refresh"
            )
            XCTAssertEqual(request.cachePolicy, .reloadIgnoringLocalCacheData)
            return (
                try Self.emptyResponse(for: request, status: 200),
                Data(#"{"user":{"id":"user-1","name":"Alex Reader","email":"reader@example.com","emailVerified":true,"image":null}}"#.utf8)
            )
        }
        defer { MockURLProtocol.asyncRequestHandler = nil }

        await AuthSessionLifecycle(authService: service).scenePhaseDidChange(
            to: .active,
            afterInitialRestore: true
        )

        let completedRequestCount = await requestCounter.count()
        XCTAssertEqual(completedRequestCount, 1)
        XCTAssertEqual(service.currentUser?.emailVerified, true)
        XCTAssertFalse(service.isRestoringSession)
    }

    func testSessionLifecycleDoesNotRefetchBeforeRestoreWhileInactiveOrSignedOut() async throws {
        let tokenStore = InMemoryTokenStore()
        try tokenStore.save("session-token-no-refresh")
        let service = try makeAuthService(tokenStore: tokenStore)
        let lifecycle = AuthSessionLifecycle(authService: service)
        let requestCounter = RequestCounter()

        MockURLProtocol.asyncRequestHandler = { request in
            _ = await requestCounter.next()
            return (try Self.emptyResponse(for: request, status: 500), Data())
        }
        defer { MockURLProtocol.asyncRequestHandler = nil }

        service.currentUser = AuthUser(
            id: "user-1",
            name: "Alex Reader",
            email: "reader@example.com",
            emailVerified: false,
            image: nil
        )
        await lifecycle.scenePhaseDidChange(to: .inactive, afterInitialRestore: true)
        await lifecycle.scenePhaseDidChange(to: .active, afterInitialRestore: false)
        service.currentUser = nil
        await lifecycle.scenePhaseDidChange(to: .active, afterInitialRestore: true)

        let completedRequestCount = await requestCounter.count()
        XCTAssertEqual(completedRequestCount, 0)
    }

    func testActiveSceneClearsAnExpiredSessionDuringTheRefetch() async throws {
        let tokenStore = InMemoryTokenStore()
        try tokenStore.save("expired-foreground-token")
        let service = try makeAuthService(tokenStore: tokenStore)
        service.currentUser = AuthUser(
            id: "user-1",
            name: "Alex Reader",
            email: "reader@example.com",
            emailVerified: false,
            image: nil
        )

        MockURLProtocol.requestHandler = { request in
            XCTAssertEqual(request.url?.path, "/v1/auth/me")
            return (
                try Self.emptyResponse(for: request, status: 401),
                Data(#"{"code":"UNAUTHORIZED","message":"Session expired."}"#.utf8)
            )
        }
        defer { MockURLProtocol.requestHandler = nil }

        await AuthSessionLifecycle(authService: service).scenePhaseDidChange(
            to: .active,
            afterInitialRestore: true
        )

        XCTAssertNil(service.currentUser)
        XCTAssertNil(try tokenStore.read())
    }

    func testNewestSessionRefetchWinsWhenAnOlderResponseArrivesLast() async throws {
        let tokenStore = InMemoryTokenStore()
        try tokenStore.save("session-token-overlapping-refresh")
        let service = try makeAuthService(tokenStore: tokenStore)
        service.currentUser = AuthUser(
            id: "user-1",
            name: "Alex Reader",
            email: "reader@example.com",
            emailVerified: false,
            image: nil
        )
        let requestCounter = RequestCounter()
        let firstRequestGate = InvitationAcceptanceGate()
        let firstRequestStarted = expectation(description: "older session refresh started")

        MockURLProtocol.asyncRequestHandler = { request in
            let requestNumber = await requestCounter.next()
            if requestNumber == 1 {
                firstRequestStarted.fulfill()
                await firstRequestGate.wait()
            }
            let isVerified = requestNumber > 1
            return (
                try Self.emptyResponse(for: request, status: 200),
                Data("""
                {"user":{"id":"user-1","name":"Alex Reader","email":"reader@example.com","emailVerified":\(isVerified),"image":null}}
                """.utf8)
            )
        }
        defer { MockURLProtocol.asyncRequestHandler = nil }

        let olderRefresh = Task { try await service.refreshCurrentUser() }
        await fulfillment(of: [firstRequestStarted], timeout: 1)
        try await service.refreshCurrentUser()
        await firstRequestGate.open()
        try await olderRefresh.value

        let completedRequestCount = await requestCounter.count()
        XCTAssertEqual(completedRequestCount, 2)
        XCTAssertEqual(service.currentUser?.emailVerified, true)
    }

    func testRegistrationAcceptedKeepsEmailAndClearsPasswordsWithoutSession() async throws {
        let tokenStore = InMemoryTokenStore()
        let service = try makeAuthService(tokenStore: tokenStore)
        MockURLProtocol.requestHandler = { request in
            (try Self.emptyResponse(for: request, status: 202), Data())
        }
        defer { MockURLProtocol.requestHandler = nil }
        let model = AccountViewModel(authService: service)
        model.name = "New Reader"
        model.email = "new@example.com"
        model.password = "provisional-password"
        model.confirmPassword = model.password
        let accepted = await model.createAccount()
        XCTAssertTrue(accepted)
        XCTAssertEqual(model.email, "new@example.com")
        XCTAssertEqual(model.password, "")
        XCTAssertEqual(model.confirmPassword, "")
        XCTAssertFalse(service.isAuthenticated)
        XCTAssertNil(try tokenStore.read())
    }

    func testSummaryNotesRequireDetailAndSurviveLibraryReload() async throws {
        let service = try makeAuthService()
        var payload = try XCTUnwrap(JSONSerialization.jsonObject(
            with: Self.userBookResponseData(externalID: "summary")
        ) as? [String: Any])
        payload.removeValue(forKey: "notes")
        let summaryData = try JSONSerialization.data(withJSONObject: payload)
        let summary = try JSONDecoder().decode(APIUserBook.self, from: summaryData)
        XCTAssertNil(summary.notes)
        let pageData = try JSONSerialization.data(withJSONObject: [
            "items": [try JSONSerialization.jsonObject(with: summaryData)],
            "page": 1, "hasNextPage": false
        ])
        let annotationPageData = Data(#"{"items":[{"annotationId":"annotation-summary","ownerUserBookId":"user-book-summary","readingRecordId":null,"text":"Saved before this device opened the book","reaction":null,"visibility":"private","clubBookIds":[],"page":null,"totalPagesSnapshot":null,"createdAt":"2026-09-01T00:00:00Z","updatedAt":"2026-09-01T00:00:00Z"}],"page":1,"hasNextPage":false}"#.utf8)
        let store = LibraryStore(service: UserBookService(client: service.apiClient), books: [
            LibraryBook(userBook: summary, record: nil)
        ])
        MockURLProtocol.requestHandler = { request in
            XCTAssertEqual(request.httpMethod, "GET", "Unknown notes must never be submitted")
            let data: Data
            switch request.url?.path {
            case "/v1/user-books/user-book-summary/annotations": data = annotationPageData
            case "/v1/user-books": data = pageData
            case "/v1/reading-records": data = Data(#"{"items":[],"page":1,"hasNextPage":false}"#.utf8)
            default: throw URLError(.badURL)
            }
            return (try Self.emptyResponse(for: request, status: 200), data)
        }
        defer { MockURLProtocol.requestHandler = nil }
        do {
            _ = try await store.setNotes(["Would erase existing notes"], for: summary.id)
            XCTFail("Editing an unloaded note array must fail")
        } catch BookNoteDeletionError.unavailable { }
        try await store.loadBookDetails(id: summary.id)
        XCTAssertEqual(store.book(id: summary.id)?.notes, ["Saved before this device opened the book"])
        let reloaded = await store.reload()
        XCTAssertTrue(reloaded)
        XCTAssertEqual(store.book(id: summary.id)?.notes, ["Saved before this device opened the book"])
        XCTAssertEqual(store.book(id: summary.id)?.notesLoaded, true)
    }

    func testAuthServiceCreatesAccountWithStagingContract() async throws {
        let configuration = try AppConfiguration(infoDictionary: [
            "API_BASE_URL": "https://bookclub-api-staging.vercel.app",
            "APP_LINK_BASE_URL": "https://bookclub-api-staging.vercel.app"
        ])
        let tokenStore = InMemoryTokenStore()
        let sessionConfiguration = URLSessionConfiguration.ephemeral
        sessionConfiguration.protocolClasses = [MockURLProtocol.self]
        let session = URLSession(configuration: sessionConfiguration)

        MockURLProtocol.requestHandler = { request in
            XCTAssertEqual(request.httpMethod, "POST")
            XCTAssertEqual(request.url?.path, "/v1/auth/sign-up")
            XCTAssertNil(request.value(forHTTPHeaderField: "Authorization"))

            let body = try XCTUnwrap(MockURLProtocol.bodyData(for: request))
            let json = try XCTUnwrap(
                JSONSerialization.jsonObject(with: body) as? [String: String]
            )
            XCTAssertEqual(json["name"], "New Reader")
            XCTAssertEqual(json["email"], "new@example.com")
            XCTAssertEqual(json["password"], "correct-horse")
            XCTAssertEqual(json["confirmPassword"], "correct-horse")

            return (
                try XCTUnwrap(HTTPURLResponse(
                    url: try XCTUnwrap(request.url),
                    statusCode: 202,
                    httpVersion: nil,
                    headerFields: nil
                )),
                Data()
            )
        }

        let service = AuthService(
            configuration: configuration,
            session: session,
            tokenStore: tokenStore
        )
        try await service.signUp(
            name: "New Reader",
            email: "new@example.com",
            password: "correct-horse",
            confirmPassword: "correct-horse"
        )

        XCTAssertNil(service.currentUser)
        XCTAssertFalse(service.isAuthenticated)
        XCTAssertNil(try tokenStore.read())
        MockURLProtocol.requestHandler = nil
    }

    func testAuthServicePatchesNameAndImageAndRefreshesTheUser() async throws {
        let tokenStore = InMemoryTokenStore()
        try tokenStore.save("session-token-3")
        let service = try makeAuthService(tokenStore: tokenStore)
        let userJSON = Data(#"{"user":{"id":"user-3","name":"New Name","email":"reader@example.com","emailVerified":true,"image":"data:image/jpeg;base64,abc"}}"#.utf8)

        MockURLProtocol.requestHandler = { request in
            XCTAssertEqual(request.httpMethod, "PATCH")
            XCTAssertEqual(request.url?.path, "/v1/auth/account")
            XCTAssertEqual(
                request.value(forHTTPHeaderField: "Authorization"),
                "Bearer session-token-3"
            )

            let body = try XCTUnwrap(MockURLProtocol.bodyData(for: request))
            let json = try XCTUnwrap(JSONSerialization.jsonObject(with: body) as? [String: Any])
            XCTAssertEqual(json["name"] as? String, "New Name")
            XCTAssertEqual(json["image"] as? String, "data:image/jpeg;base64,abc")

            return (
                try XCTUnwrap(HTTPURLResponse(
                    url: try XCTUnwrap(request.url),
                    statusCode: 200,
                    httpVersion: nil,
                    headerFields: nil
                )),
                userJSON
            )
        }

        let user = try await service.updateAccount(
            name: "New Name",
            image: .some("data:image/jpeg;base64,abc")
        )

        XCTAssertEqual(user.name, "New Name")
        XCTAssertEqual(service.currentUser?.image, "data:image/jpeg;base64,abc")
        MockURLProtocol.requestHandler = nil
    }

    func testAuthServiceConfirmsEmailWithTokenOnly() async throws {
        let service = try makeAuthService()

        MockURLProtocol.requestHandler = { request in
            XCTAssertEqual(request.httpMethod, "POST")
            XCTAssertEqual(request.url?.path, "/v1/auth/email-verification/confirm")
            XCTAssertNil(request.value(forHTTPHeaderField: "Authorization"))

            let body = try XCTUnwrap(MockURLProtocol.bodyData(for: request))
            let json = try XCTUnwrap(
                JSONSerialization.jsonObject(with: body) as? [String: String]
            )
            XCTAssertEqual(json["token"], "verification-token")
            return (try Self.emptyResponse(for: request, status: 204), Data())
        }

        try await service.confirmEmailVerification(token: "verification-token")
        MockURLProtocol.requestHandler = nil
    }

    func testAuthServiceAcceptsContractStatusesForRecoveryMutations() async throws {
        let tokenStore = InMemoryTokenStore()
        try tokenStore.save("session-token-recovery")
        let service = try makeAuthService(tokenStore: tokenStore)
        service.currentUser = AuthUser(
            id: "user-recovery",
            name: "Reader",
            email: "reader@example.com",
            emailVerified: false,
            image: nil
        )

        MockURLProtocol.requestHandler = { request in
            switch request.url?.path {
            case "/v1/auth/password-reset", "/v1/auth/email-verification":
                return (try Self.emptyResponse(for: request, status: 202), Data())
            case "/v1/auth/password-reset/confirm":
                return (try Self.emptyResponse(for: request, status: 204), Data())
            default:
                XCTFail("Unexpected auth request: \(request.url?.path ?? "missing")")
                throw URLError(.badServerResponse)
            }
        }
        defer { MockURLProtocol.requestHandler = nil }

        try await service.requestPasswordReset(email: "reader@example.com")
        try await service.requestEmailVerification()
        try await service.resetPassword(
            token: "reset-token",
            newPassword: "new-password",
            confirmPassword: "new-password"
        )

        XCTAssertNil(service.currentUser)
        XCTAssertNil(try tokenStore.read())
    }

    func testAuthServiceRejectsMismatched2xxBeforePublishingOrClearingSession() async throws {
        let signInTokenStore = InMemoryTokenStore()
        let signInService = try makeAuthService(tokenStore: signInTokenStore)
        let userJSON = Data(#"{"user":{"id":"user-1","name":"Reader","email":"reader@example.com","emailVerified":true,"image":null}}"#.utf8)

        MockURLProtocol.requestHandler = { request in
            guard request.url?.path == "/v1/auth/sign-in" else {
                XCTFail("Unexpected sign-in request: \(request.url?.path ?? "missing")")
                throw URLError(.badServerResponse)
            }
            return (
                try XCTUnwrap(HTTPURLResponse(
                    url: try XCTUnwrap(request.url),
                    statusCode: 201,
                    httpVersion: nil,
                    headerFields: ["set-auth-token": "unexpected-token"]
                )),
                userJSON
            )
        }
        do {
            _ = try await signInService.signIn(email: "reader@example.com", password: "password")
            XCTFail("sign-in must reject a non-200 success status")
        } catch APIClientError.invalidResponse { }
        XCTAssertNil(signInService.currentUser)
        XCTAssertNil(try signInTokenStore.read())

        let tokenStore = InMemoryTokenStore()
        try tokenStore.save("session-token-guarded")
        let service = try makeAuthService(tokenStore: tokenStore)
        let originalUser = AuthUser(
            id: "user-original",
            name: "Original",
            email: "reader@example.com",
            emailVerified: false,
            image: nil
        )
        service.currentUser = originalUser

        MockURLProtocol.requestHandler = { request in
            switch request.url?.path {
            case "/v1/auth/account" where request.httpMethod == "DELETE":
                return (try Self.emptyResponse(for: request, status: 200), Data())
            case "/v1/auth/password-reset":
                return (try Self.emptyResponse(for: request, status: 204), Data())
            case "/v1/auth/email-verification":
                return (try Self.emptyResponse(for: request, status: 204), Data())
            case "/v1/auth/email-verification/confirm":
                return (try Self.emptyResponse(for: request, status: 200), Data())
            case "/v1/auth/password-reset/confirm":
                return (try Self.emptyResponse(for: request, status: 200), Data())
            case "/v1/auth/account" where request.httpMethod == "PATCH":
                return (try Self.emptyResponse(for: request, status: 201), userJSON)
            case "/v1/auth/me":
                return (try Self.emptyResponse(for: request, status: 201), userJSON)
            case "/v1/auth/sign-out":
                return (try Self.emptyResponse(for: request, status: 204), Data())
            default:
                XCTFail("Unexpected auth request: \(request.httpMethod ?? "missing") \(request.url?.path ?? "missing")")
                throw URLError(.badServerResponse)
            }
        }
        defer { MockURLProtocol.requestHandler = nil }

        do {
            try await service.deleteAccount(password: "password")
            XCTFail("delete-account must reject a non-204 success status")
        } catch APIClientError.invalidResponse { }
        XCTAssertEqual(try tokenStore.read(), "session-token-guarded")
        XCTAssertEqual(service.currentUser, originalUser)

        do {
            try await service.requestPasswordReset(email: "reader@example.com")
            XCTFail("password-reset request must reject a non-202 success status")
        } catch APIClientError.invalidResponse { }

        do {
            try await service.requestEmailVerification()
            XCTFail("email-verification request must reject a non-202 success status")
        } catch APIClientError.invalidResponse { }

        do {
            try await service.confirmEmailVerification(token: "verification-token")
            XCTFail("email-verification confirmation must reject a non-204 success status")
        } catch APIClientError.invalidResponse { }

        do {
            try await service.resetPassword(
                token: "reset-token",
                newPassword: "new-password",
                confirmPassword: "new-password"
            )
            XCTFail("password-reset confirmation must reject a non-204 success status")
        } catch APIClientError.invalidResponse { }
        XCTAssertEqual(try tokenStore.read(), "session-token-guarded")
        XCTAssertEqual(service.currentUser, originalUser)

        do {
            _ = try await service.updateAccount(name: "Updated")
            XCTFail("account update must reject a non-200 success status")
        } catch APIClientError.invalidResponse { }
        XCTAssertEqual(service.currentUser, originalUser)

        do {
            try await service.restoreSession()
            XCTFail("session restore must reject a non-200 success status")
        } catch APIClientError.invalidResponse { }
        XCTAssertEqual(service.currentUser, originalUser)

        do {
            try await service.signOut()
            XCTFail("sign-out must reject a non-200 success status")
        } catch APIClientError.invalidResponse { }
        XCTAssertEqual(try tokenStore.read(), "session-token-guarded")
        XCTAssertEqual(service.currentUser, originalUser)
    }

    func testAuthServiceRequiresJSONForSignInUpdateAndSessionRestore() async throws {
        let signInTokenStore = InMemoryTokenStore()
        let signInService = try makeAuthService(tokenStore: signInTokenStore)

        MockURLProtocol.requestHandler = { request in
            XCTAssertEqual(request.url?.path, "/v1/auth/sign-in")
            return (try Self.emptyResponse(for: request, status: 200), Data())
        }
        do {
            _ = try await signInService.signIn(email: "reader@example.com", password: "password")
            XCTFail("sign-in must reject an empty JSON response")
        } catch APIClientError.emptyResponse { }
        XCTAssertNil(signInService.currentUser)
        XCTAssertNil(try signInTokenStore.read())

        let tokenStore = InMemoryTokenStore()
        try tokenStore.save("session-token-json")
        let service = try makeAuthService(tokenStore: tokenStore)
        let originalUser = AuthUser(
            id: "user-original",
            name: "Original",
            email: "reader@example.com",
            emailVerified: true,
            image: nil
        )
        service.currentUser = originalUser

        MockURLProtocol.requestHandler = { request in
            switch (request.httpMethod, request.url?.path) {
            case ("PATCH", "/v1/auth/account"), ("GET", "/v1/auth/me"):
                return (try Self.emptyResponse(for: request, status: 200), Data())
            default:
                XCTFail("Unexpected auth request: \(request.httpMethod ?? "missing") \(request.url?.path ?? "missing")")
                throw URLError(.badServerResponse)
            }
        }

        do {
            _ = try await service.updateAccount(name: "Updated")
            XCTFail("account update must reject an empty JSON response")
        } catch APIClientError.emptyResponse { }
        XCTAssertEqual(service.currentUser, originalUser)

        do {
            try await service.restoreSession()
            XCTFail("session restore must reject an empty JSON response")
        } catch APIClientError.emptyResponse { }
        XCTAssertEqual(service.currentUser, originalUser)
        XCTAssertEqual(try tokenStore.read(), "session-token-json")
        MockURLProtocol.requestHandler = nil
    }

    func testAuthServicePreservesAPIErrorMapping() async throws {
        let service = try makeAuthService()
        MockURLProtocol.requestHandler = { request in
            (
                try Self.emptyResponse(for: request, status: 422),
                Data(#"{"code":"INVALID_BODY","message":"Server validation detail."}"#.utf8)
            )
        }
        defer { MockURLProtocol.requestHandler = nil }

        do {
            try await service.requestPasswordReset(email: "reader@example.com")
            XCTFail("Expected API error")
        } catch let error as APIClientError {
            XCTAssertEqual(error.errorCode?.rawValue, "INVALID_BODY")
            XCTAssertEqual(error.serverMessage, "Server validation detail.")
        }
    }

    func testClubServiceCreatesClubWithTheUpdatedContract() async throws {
        let service = try makeAuthService()
        let clubService = ClubService(client: service.apiClient)
        let clubJSON = Data(#"{"id":"club-1","name":"Thursday readers","description":"A shared room","image":"data:image/jpeg;base64,abc","state":"open","allowsReadingImport":true,"closedAt":null,"createdAt":"2026-08-19T00:00:00Z","updatedAt":"2026-08-19T00:00:00Z","viewerMembership":{"id":"membership-1","role":"owner","state":"active","joinedAt":"2026-08-19T00:00:00Z","blockedAt":null,"createdAt":"2026-08-19T00:00:00Z","updatedAt":"2026-08-19T00:00:00Z"}}"#.utf8)

        MockURLProtocol.requestHandler = { request in
            XCTAssertEqual(request.httpMethod, "POST")
            XCTAssertEqual(request.url?.path, "/v1/clubs")
            XCTAssertEqual(
                request.value(forHTTPHeaderField: "Authorization"),
                "Bearer session-token-1"
            )

            let body = try XCTUnwrap(MockURLProtocol.bodyData(for: request))
            let json = try XCTUnwrap(JSONSerialization.jsonObject(with: body) as? [String: Any])
            XCTAssertEqual(json["name"] as? String, "Thursday readers")
            XCTAssertEqual(json["description"] as? String, "A shared room")
            XCTAssertEqual(json["image"] as? String, "data:image/jpeg;base64,abc")
            XCTAssertEqual(json["readingMode"] as? String, "shared_reading")
            XCTAssertEqual(json["sharedReadingDurationDays"] as? Int, 30)
            XCTAssertEqual(json["lateJoinPolicy"] as? String, "join_current")
            XCTAssertEqual(json["allowsReadingImport"] as? Bool, true)
            XCTAssertNotNil(json["clientMutationId"] as? String)

            return (
                try XCTUnwrap(HTTPURLResponse(
                    url: try XCTUnwrap(request.url),
                    statusCode: 201,
                    httpVersion: nil,
                    headerFields: nil
                )),
                clubJSON
            )
        }

        try service.apiClient.tokenStore.save("session-token-1")
        let club = try await clubService.createClub(
            name: "Thursday readers",
            description: "A shared room",
            image: "data:image/jpeg;base64,abc",
            readingMode: .sharedReading,
            sharedReadingDurationDays: 30,
            lateJoinPolicy: .joinCurrent,
            allowsReadingImport: true
        )

        XCTAssertEqual(club.id, "club-1")
        XCTAssertEqual(club.image, "data:image/jpeg;base64,abc")
        XCTAssertEqual(club.viewerMembership?.role, "owner")
        MockURLProtocol.requestHandler = nil
    }

    func testClubServiceCreateAndListSucceedWhenAuthenticatedImageHydrationFails() async throws {
        let service = try makeAuthService()
        let clubService = ClubService(client: service.apiClient)
        try service.apiClient.tokenStore.save("session-token-1")

        let clubID = contractFixtureUUID(41)
        let imageReference = "/v1/clubs/\(clubID)/image?v=2026-08-23T00:00:00Z"
        let createJSON = Data("""
        {"id":"\(clubID)","name":"Thursday readers","description":"A shared room","image":"\(imageReference)","state":"open","allowsReadingImport":true,"closedAt":null,"createdAt":"2026-08-19T00:00:00Z","updatedAt":"2026-08-19T00:00:00Z","viewerMembership":{"id":"\(contractFixtureUUID(42))","role":"owner","state":"active","joinedAt":"2026-08-19T00:00:00Z","blockedAt":null,"createdAt":"2026-08-19T00:00:00Z","updatedAt":"2026-08-19T00:00:00Z"}}
        """.utf8)
        let listJSON = Data("""
        [{"id":"\(clubID)","name":"Thursday readers","description":"A shared room","image":"\(imageReference)","state":"open","allowsReadingImport":true,"closedAt":null,"createdAt":"2026-08-19T00:00:00Z","updatedAt":"2026-08-19T00:00:00Z","viewerMembership":{"id":"\(contractFixtureUUID(42))","role":"owner","state":"active","joinedAt":"2026-08-19T00:00:00Z","blockedAt":null,"createdAt":"2026-08-19T00:00:00Z","updatedAt":"2026-08-19T00:00:00Z"},"availableActions":[],"summary":{"memberCount":1,"bookCount":0,"bookConnections":[],"viewerReading":null}}]
        """.utf8)
        var requests: [(method: String, path: String)] = []
        MockURLProtocol.requestHandler = { request in
            let method = request.httpMethod ?? ""
            let path = request.url?.path ?? ""
            requests.append((method, path))
            XCTAssertEqual(
                request.value(forHTTPHeaderField: "Authorization"),
                "Bearer session-token-1"
            )

            switch (method, path) {
            case ("POST", "/v1/clubs"):
                let body = try XCTUnwrap(MockURLProtocol.bodyData(for: request))
                let json = try XCTUnwrap(JSONSerialization.jsonObject(with: body) as? [String: Any])
                XCTAssertEqual(json["image"] as? String, "data:image/png;base64,iVBORw0KGgo=")
                return (
                    try XCTUnwrap(HTTPURLResponse(
                        url: try XCTUnwrap(request.url), statusCode: 201,
                        httpVersion: nil, headerFields: nil
                    )),
                    createJSON
                )

            case ("GET", "/v1/clubs/\(clubID)/image"):
                return (
                    try XCTUnwrap(HTTPURLResponse(
                        url: try XCTUnwrap(request.url), statusCode: 503,
                        httpVersion: nil, headerFields: nil
                    )),
                    Data(#"{"code":"BAD_GATEWAY","message":"Image storage is unavailable."}"#.utf8)
                )

            case ("GET", "/v1/clubs"):
                return (
                    try XCTUnwrap(HTTPURLResponse(
                        url: try XCTUnwrap(request.url), statusCode: 200,
                        httpVersion: nil, headerFields: nil
                    )),
                    listJSON
                )

            default:
                XCTFail("Unexpected request: \(method) \(path)")
                throw URLError(.badURL)
            }
        }
        defer { MockURLProtocol.requestHandler = nil }

        let created = try await clubService.createClub(
            name: "Thursday readers",
            description: "A shared room",
            image: "data:image/png;base64,iVBORw0KGgo="
        )
        XCTAssertEqual(created.image, imageReference)

        let listed = try await clubService.listClubs()
        XCTAssertEqual(listed.map(\.image), [imageReference])
        XCTAssertEqual(
            requests.map { "\($0.method) \($0.path)" },
            [
                "POST /v1/clubs",
                "GET /v1/clubs/\(clubID)/image",
                "GET /v1/clubs",
                "GET /v1/clubs/\(clubID)/image"
            ]
        )
    }

    func testClubServiceAcceptsInvitationTokenWithoutPuttingItInTheBody() async throws {
        let service = try makeAuthService()
        let clubService = ClubService(client: service.apiClient)
        try service.apiClient.tokenStore.save("session-token-1")

        let clubJSON = Data(#"{"id":"club-1","name":"Thursday readers","description":null,"image":null,"state":"open","allowsReadingImport":true,"closedAt":null,"createdAt":"2026-08-19T00:00:00Z","updatedAt":"2026-08-20T00:00:00Z","viewerMembership":{"id":"membership-2","role":"member","state":"active","joinedAt":"2026-08-20T00:00:00Z","blockedAt":null,"createdAt":"2026-08-20T00:00:00Z","updatedAt":"2026-08-20T00:00:00Z"},"availableActions":[]}"#.utf8)

        MockURLProtocol.requestHandler = { request in
            XCTAssertEqual(request.httpMethod, "POST")
            XCTAssertEqual(request.url?.path, "/v1/club-invitations/invite-token-aaaaaaaaaaaaaaaaaaaa/accept")
            XCTAssertEqual(
                request.value(forHTTPHeaderField: "Authorization"),
                "Bearer session-token-1"
            )

            let body = try XCTUnwrap(MockURLProtocol.bodyData(for: request))
            let json = try XCTUnwrap(JSONSerialization.jsonObject(with: body) as? [String: Any])
            XCTAssertNil(json["token"])
            XCTAssertNotNil(json["clientMutationId"] as? String)

            return (
                try XCTUnwrap(HTTPURLResponse(
                    url: try XCTUnwrap(request.url),
                    statusCode: 200,
                    httpVersion: nil,
                    headerFields: nil
                )),
                clubJSON
            )
        }

        let club = try await clubService.acceptInvitation(token: "  invite-token-aaaaaaaaaaaaaaaaaaaa  ")

        XCTAssertEqual(club.id, "club-1")
        XCTAssertEqual(club.viewerMembership?.id, "membership-2")
        XCTAssertEqual(club.viewerMembership?.role, "member")
        MockURLProtocol.requestHandler = nil
    }

    func testClubServiceDecodesTheIssuedInvitationEnvelopeAndShareURL() async throws {
        let service = try makeAuthService()
        let clubService = ClubService(client: service.apiClient)
        try service.apiClient.tokenStore.save("session-token-1")
        let responseJSON = Data(#"{"invitation":{"id":"00000000-0000-4000-8000-000000000001","clubId":"00000000-0000-4000-8000-000000000002","creatorMembershipId":"00000000-0000-4000-8000-000000000003","acceptedMembershipId":null,"expiresAt":"2026-08-30T00:00:00Z","closedAt":null,"closeReason":null,"createdAt":"2026-08-23T00:00:00Z","status":"open"},"token":"invite-token-aaaaaaaaaaaaaaaaaaaa","shareUrl":"https://bookclub-api-staging.vercel.app/invite?token=invite-token-aaaaaaaaaaaaaaaaaaaa"}"#.utf8)

        MockURLProtocol.requestHandler = { request in
            XCTAssertEqual(request.httpMethod, "POST")
            XCTAssertEqual(request.url?.path, "/v1/clubs/club-1/invitations")
            return (
                try XCTUnwrap(HTTPURLResponse(
                    url: try XCTUnwrap(request.url),
                    statusCode: 201,
                    httpVersion: nil,
                    headerFields: nil
                )),
                responseJSON
            )
        }

        let issued = try await clubService.createInvitation(clubID: "club-1")

        XCTAssertEqual(issued.invitation.status, "open")
        XCTAssertEqual(issued.token, "invite-token-aaaaaaaaaaaaaaaaaaaa")
        XCTAssertEqual(
            issued.shareUrl?.absoluteString,
            "https://bookclub-api-staging.vercel.app/invite?token=invite-token-aaaaaaaaaaaaaaaaaaaa"
        )
        XCTAssertEqual(
            ClubInviteSharePayload(invitation: issued),
            .url(URL(string: "https://bookclub-api-staging.vercel.app/invite?token=invite-token-aaaaaaaaaaaaaaaaaaaa")!)
        )
        MockURLProtocol.requestHandler = nil
    }

    func testClubServiceDecodesInvitationReplayWithNullableShareURL() async throws {
        let service = try makeAuthService()
        let clubService = ClubService(client: service.apiClient)
        try service.apiClient.tokenStore.save("session-token-1")
        let responseJSON = Data(#"{"invitation":{"id":"00000000-0000-4000-8000-000000000001","clubId":"00000000-0000-4000-8000-000000000002","creatorMembershipId":"00000000-0000-4000-8000-000000000003","acceptedMembershipId":null,"expiresAt":"2026-08-30T00:00:00Z","closedAt":null,"closeReason":null,"createdAt":"2026-08-23T00:00:00Z","status":"open"},"token":"invite-token-aaaaaaaaaaaaaaaaaaaa","shareUrl":null}"#.utf8)

        MockURLProtocol.requestHandler = { request in
            XCTAssertEqual(request.url?.path, "/v1/clubs/club-1/invitations")
            return (
                try XCTUnwrap(HTTPURLResponse(
                    url: try XCTUnwrap(request.url),
                    statusCode: 200,
                    httpVersion: nil,
                    headerFields: nil
                )),
                responseJSON
            )
        }

        let issued = try await clubService.createInvitation(
            clubID: "club-1",
            clientMutationID: "issue-replay-1"
        )

        XCTAssertEqual(issued.token, "invite-token-aaaaaaaaaaaaaaaaaaaa")
        XCTAssertNil(issued.shareUrl)
        XCTAssertEqual(
            ClubInviteSharePayload(invitation: issued),
            .token("invite-token-aaaaaaaaaaaaaaaaaaaa")
        )
        MockURLProtocol.requestHandler = nil
    }

    func testClubServiceRejectsIssuedInvitationEnvelopeWithoutRequiredShareURL() async throws {
        let service = try makeAuthService()
        let clubService = ClubService(client: service.apiClient)
        try service.apiClient.tokenStore.save("session-token-1")
        let responseJSON = Data(#"{"invitation":{"id":"00000000-0000-4000-8000-000000000001","clubId":"00000000-0000-4000-8000-000000000002","creatorMembershipId":"00000000-0000-4000-8000-000000000003","acceptedMembershipId":null,"expiresAt":"2026-08-30T00:00:00Z","closedAt":null,"closeReason":null,"createdAt":"2026-08-23T00:00:00Z","status":"open"},"token":"invite-token-aaaaaaaaaaaaaaaaaaaa"}"#.utf8)

        MockURLProtocol.requestHandler = { request in
            (
                try XCTUnwrap(HTTPURLResponse(
                    url: try XCTUnwrap(request.url),
                    statusCode: 200,
                    httpVersion: nil,
                    headerFields: nil
                )),
                responseJSON
            )
        }

        do {
            _ = try await clubService.createInvitation(
                clubID: "club-1",
                clientMutationID: "issue-missing-share-url-1"
            )
            XCTFail("An issued invitation without shareUrl must not be accepted as a valid envelope.")
        } catch APIClientError.decoding {
            // The contract requires shareUrl, even though its value may be null.
        }
        MockURLProtocol.requestHandler = nil
    }

    func testClubResponseDTOsRejectInvalidNullabilityAndMissingKeys() throws {
        func decodeClub(_ object: [String: Any]) throws -> APIClubSuccessResponse {
            try JSONDecoder().decode(APIClubSuccessResponse.self, from: try jsonData(object))
        }

        func decodeCreatedClub(_ object: [String: Any]) throws -> APICreateClubResponse {
            try JSONDecoder().decode(APICreateClubResponse.self, from: try jsonData(object))
        }

        let viewerMembershipRequiredKeys = [
            "id", "role", "state", "joinedAt", "blockedAt", "createdAt", "updatedAt"
        ]
        let viewerMembershipNonNullableKeys = [
            "id", "role", "state", "joinedAt", "createdAt", "updatedAt"
        ]
        let viewerMembershipBase: [String: Any] = [
            "id": "membership-1",
            "role": "member",
            "state": "active",
            "joinedAt": "2026-08-23T00:00:00Z",
            "blockedAt": NSNull(),
            "createdAt": "2026-08-23T00:00:00Z",
            "updatedAt": "2026-08-23T00:00:00Z"
        ]
        let clubRequiredKeys = [
            "id", "name", "description", "image", "state", "allowsReadingImport",
            "closedAt", "createdAt", "updatedAt",
            "viewerMembership", "availableActions"
        ]
        let clubNonNullableKeys = [
            "id", "name", "state", "allowsReadingImport",
            "createdAt", "updatedAt", "viewerMembership", "availableActions"
        ]
        let clubBase: [String: Any] = [
            "id": "club-1",
            "name": "Thursday readers",
            "description": NSNull(),
            "image": NSNull(),
            "state": "open",
            "allowsReadingImport": true,
            "closedAt": NSNull(),
            "createdAt": "2026-08-23T00:00:00Z",
            "updatedAt": "2026-08-23T00:00:00Z",
            "viewerMembership": viewerMembershipBase,
            "availableActions": ["close_club"]
        ]

        // The same strict Club projection is used for both accept statuses.
        for status in [200, 201] {
            XCTAssertNoThrow(try decodeClub(clubBase), "A complete Club must decode for HTTP \(status).")
        }
        for key in clubRequiredKeys {
            var missing = clubBase
            missing.removeValue(forKey: key)
            XCTAssertThrowsError(
                try decodeClub(missing),
                "APIClubSuccessResponse must reject an omitted required key: \(key)"
            )
        }
        for key in clubNonNullableKeys {
            var nullValue = clubBase
            nullValue[key] = NSNull()
            XCTAssertThrowsError(
                try decodeClub(nullValue),
                "APIClubSuccessResponse must reject null for non-null key: \(key)"
            )
        }
        // Required-nullable root fields accept an explicit null.
        for key in ["description", "image", "closedAt"] {
            var nullValue = clubBase
            nullValue[key] = NSNull()
            XCTAssertNoThrow(try decodeClub(nullValue), "Club field \(key) is nullable by contract.")
        }

        for key in viewerMembershipRequiredKeys {
            var missingViewer = viewerMembershipBase
            missingViewer.removeValue(forKey: key)
            var missingRoot = clubBase
            missingRoot["viewerMembership"] = missingViewer
            XCTAssertThrowsError(
                try decodeClub(missingRoot),
                "viewerMembership must reject an omitted required key: \(key)"
            )
        }
        for key in viewerMembershipNonNullableKeys {
            var nullViewer = viewerMembershipBase
            nullViewer[key] = NSNull()
            var nullRoot = clubBase
            nullRoot["viewerMembership"] = nullViewer
            XCTAssertThrowsError(
                try decodeClub(nullRoot),
                "viewerMembership must reject null for non-null key: \(key)"
            )
        }
        XCTAssertNoThrow(try decodeClub(clubBase), "viewerMembership.blockedAt may be explicitly null.")

        // `createClub` has the same strict fields but intentionally omits only
        // `availableActions` in its documented 201 response.
        let createClubRequiredKeys = clubRequiredKeys.filter { $0 != "availableActions" }
        var createClubBase = clubBase
        createClubBase.removeValue(forKey: "availableActions")
        XCTAssertNoThrow(try decodeCreatedClub(createClubBase))
        for key in createClubRequiredKeys {
            var missing = createClubBase
            missing.removeValue(forKey: key)
            XCTAssertThrowsError(
                try decodeCreatedClub(missing),
                "APICreateClubResponse must reject an omitted required key: \(key)"
            )
        }
        for key in clubNonNullableKeys.filter({ $0 != "availableActions" }) {
            var nullValue = createClubBase
            nullValue[key] = NSNull()
            XCTAssertThrowsError(
                try decodeCreatedClub(nullValue),
                "APICreateClubResponse must reject null for non-null key: \(key)"
            )
        }
        for key in ["description", "image", "closedAt"] {
            var nullValue = createClubBase
            nullValue[key] = NSNull()
            XCTAssertNoThrow(try decodeCreatedClub(nullValue), "Create Club field \(key) is nullable by contract.")
        }
        for key in viewerMembershipRequiredKeys {
            var missingViewer = viewerMembershipBase
            missingViewer.removeValue(forKey: key)
            var missingRoot = createClubBase
            missingRoot["viewerMembership"] = missingViewer
            XCTAssertThrowsError(
                try decodeCreatedClub(missingRoot),
                "createClub viewerMembership must reject omitted key: \(key)"
            )
        }
        for key in viewerMembershipNonNullableKeys {
            var nullViewer = viewerMembershipBase
            nullViewer[key] = NSNull()
            var nullRoot = createClubBase
            nullRoot["viewerMembership"] = nullViewer
            XCTAssertThrowsError(
                try decodeCreatedClub(nullRoot),
                "createClub viewerMembership must reject null for non-null key: \(key)"
            )
        }
        XCTAssertNoThrow(try decodeCreatedClub(createClubBase), "createClub viewerMembership.blockedAt may be null.")

        let invitationRequiredKeys = [
            "id", "clubId", "creatorMembershipId", "acceptedMembershipId", "expiresAt",
            "closedAt", "closeReason", "createdAt", "status"
        ]
        let invitationBase: [String: Any] = [
            "id": "invitation-1",
            "clubId": "club-1",
            "creatorMembershipId": "membership-1",
            "acceptedMembershipId": NSNull(),
            "expiresAt": "2026-08-30T00:00:00Z",
            "closedAt": NSNull(),
            "closeReason": NSNull(),
            "createdAt": "2026-08-23T00:00:00Z",
            "status": "open"
        ]

        for key in invitationRequiredKeys {
            var missing = invitationBase
            missing.removeValue(forKey: key)
            XCTAssertThrowsError(
                try JSONDecoder().decode(APIClubInvitation.self, from: try jsonData(missing)),
                "APIClubInvitation must reject an omitted required key: \(key)"
            )
        }
        XCTAssertNoThrow(
            try JSONDecoder().decode(APIClubInvitation.self, from: try jsonData(invitationBase))
        )

        let issuedRequiredKeys = ["invitation", "token", "shareUrl"]
        let issuedBase: [String: Any] = [
            "invitation": invitationBase,
            "token": "invite-token-aaaaaaaaaaaaaaaaaaaa",
            "shareUrl": NSNull()
        ]
        for key in issuedRequiredKeys {
            var missing = issuedBase
            missing.removeValue(forKey: key)
            XCTAssertThrowsError(
                try JSONDecoder().decode(APIIssuedClubInvitation.self, from: try jsonData(missing)),
                "APIIssuedClubInvitation must reject an omitted required key: \(key)"
            )
        }
        XCTAssertNoThrow(
            try JSONDecoder().decode(APIIssuedClubInvitation.self, from: try jsonData(issuedBase))
        )
    }

    func testCreateInvitationReusesMutationIDAfterConnectivityRetry() async throws {
        let service = try makeAuthService()
        let clubService = ClubService(client: service.apiClient)
        try service.apiClient.tokenStore.save("session-token-1")
        let mutationID = "issue-stable-1"
        let responseJSON = Data(#"{"invitation":{"id":"00000000-0000-4000-8000-000000000001","clubId":"00000000-0000-4000-8000-000000000002","creatorMembershipId":"00000000-0000-4000-8000-000000000003","acceptedMembershipId":null,"expiresAt":"2026-08-30T00:00:00Z","closedAt":null,"closeReason":null,"createdAt":"2026-08-23T00:00:00Z","status":"open"},"token":"invite-token-aaaaaaaaaaaaaaaaaaaa","shareUrl":null}"#.utf8)
        var requestCount = 0

        MockURLProtocol.requestHandler = { request in
            requestCount += 1
            let body = try XCTUnwrap(MockURLProtocol.bodyData(for: request))
            let json = try XCTUnwrap(JSONSerialization.jsonObject(with: body) as? [String: String])
            XCTAssertEqual(json["clientMutationId"], mutationID)
            if requestCount == 1 {
                throw URLError(.timedOut)
            }
            return (
                try XCTUnwrap(HTTPURLResponse(
                    url: try XCTUnwrap(request.url),
                    statusCode: 201,
                    httpVersion: nil,
                    headerFields: nil
                )),
                responseJSON
            )
        }

        do {
            _ = try await clubService.createInvitation(
                clubID: "club-1",
                clientMutationID: mutationID
            )
            XCTFail("The first simulated connectivity attempt must fail.")
        } catch APIClientError.transport {
            // The caller retains the intent ID for the retry.
        }

        let issued = try await clubService.createInvitation(
            clubID: "club-1",
            clientMutationID: mutationID
        )
        XCTAssertEqual(issued.token, "invite-token-aaaaaaaaaaaaaaaaaaaa")
        XCTAssertEqual(requestCount, 2)
        MockURLProtocol.requestHandler = nil
    }

    func testClubServiceAcceptsInvitationReplayWithStatus201() async throws {
        let service = try makeAuthService()
        let clubService = ClubService(client: service.apiClient)
        try service.apiClient.tokenStore.save("session-token-1")
        let clubJSON = Data(#"{"id":"club-1","name":"Thursday readers","description":null,"image":null,"state":"open","allowsReadingImport":true,"closedAt":null,"createdAt":"2026-08-19T00:00:00Z","updatedAt":"2026-08-20T00:00:00Z","viewerMembership":{"id":"membership-2","role":"member","state":"active","joinedAt":"2026-08-20T00:00:00Z","blockedAt":null,"createdAt":"2026-08-20T00:00:00Z","updatedAt":"2026-08-20T00:00:00Z"},"availableActions":[]}"#.utf8)

        MockURLProtocol.requestHandler = { request in
            (
                try XCTUnwrap(HTTPURLResponse(
                    url: try XCTUnwrap(request.url),
                    statusCode: 201,
                    httpVersion: nil,
                    headerFields: nil
                )),
                clubJSON
            )
        }

        let club = try await clubService.acceptInvitation(
            token: "invite-token-aaaaaaaaaaaaaaaaaaaa",
            clientMutationID: "accept-replay-1"
        )

        XCTAssertEqual(club.id, "club-1")
        MockURLProtocol.requestHandler = nil
    }

    func testClubInvitationSuccessWithoutBodyFailsInsteadOfInventingAClub() async throws {
        let service = try makeAuthService()
        let clubService = ClubService(client: service.apiClient)
        try service.apiClient.tokenStore.save("session-token-1")

        MockURLProtocol.requestHandler = { request in
            (
                try XCTUnwrap(HTTPURLResponse(
                    url: try XCTUnwrap(request.url),
                    statusCode: 204,
                    httpVersion: nil,
                    headerFields: nil
                )),
                Data()
            )
        }

        do {
            _ = try await clubService.acceptInvitation(
                token: "invite-token-aaaaaaaaaaaaaaaaaaaa",
                clientMutationID: "accept-empty-1"
            )
            XCTFail("An empty invitation success body must not produce a Club.")
        } catch APIClientError.emptyResponse {
            // Expected: a 204 is not a documented invitation success response.
        }
        MockURLProtocol.requestHandler = nil
    }

    func testClubInvitationMalformedSuccessBodyFailsInsteadOfInventingAClub() async throws {
        let service = try makeAuthService()
        let clubService = ClubService(client: service.apiClient)
        try service.apiClient.tokenStore.save("session-token-1")

        MockURLProtocol.requestHandler = { request in
            (
                try XCTUnwrap(HTTPURLResponse(
                    url: try XCTUnwrap(request.url),
                    statusCode: 200,
                    httpVersion: nil,
                    headerFields: nil
                )),
                Data("not-json".utf8)
            )
        }

        do {
            _ = try await clubService.acceptInvitation(
                token: "invite-token-aaaaaaaaaaaaaaaaaaaa",
                clientMutationID: "accept-malformed-1"
            )
            XCTFail("A malformed invitation success body must not produce a Club.")
        } catch let error as APIClientError {
            guard case .decoding = error else {
                XCTFail("Expected a decoding failure, received \(error).")
                return
            }
        }
        MockURLProtocol.requestHandler = nil
    }

    func testAcceptInvitationReusesMutationIDAfterConnectivityRetry() async throws {
        let service = try makeAuthService()
        let clubService = ClubService(client: service.apiClient)
        try service.apiClient.tokenStore.save("session-token-1")
        let mutationID = "accept-stable-1"
        let clubJSON = Data(#"{"id":"club-1","name":"Thursday readers","description":null,"image":null,"state":"open","allowsReadingImport":true,"closedAt":null,"createdAt":"2026-08-19T00:00:00Z","updatedAt":"2026-08-20T00:00:00Z","viewerMembership":{"id":"membership-2","role":"member","state":"active","joinedAt":"2026-08-20T00:00:00Z","blockedAt":null,"createdAt":"2026-08-20T00:00:00Z","updatedAt":"2026-08-20T00:00:00Z"},"availableActions":[]}"#.utf8)
        var requestCount = 0

        MockURLProtocol.requestHandler = { request in
            requestCount += 1
            let body = try XCTUnwrap(MockURLProtocol.bodyData(for: request))
            let json = try XCTUnwrap(JSONSerialization.jsonObject(with: body) as? [String: String])
            XCTAssertEqual(json["clientMutationId"], mutationID)
            if requestCount == 1 {
                throw URLError(.timedOut)
            }
            return (
                try XCTUnwrap(HTTPURLResponse(
                    url: try XCTUnwrap(request.url),
                    statusCode: 200,
                    httpVersion: nil,
                    headerFields: nil
                )),
                clubJSON
            )
        }

        do {
            _ = try await clubService.acceptInvitation(
                token: "invite-token-aaaaaaaaaaaaaaaaaaaa",
                clientMutationID: mutationID
            )
            XCTFail("The first simulated connectivity attempt must fail.")
        } catch APIClientError.transport {
            // The caller retains the intent ID for the retry.
        }

        let club = try await clubService.acceptInvitation(
            token: "invite-token-aaaaaaaaaaaaaaaaaaaa",
            clientMutationID: mutationID
        )
        XCTAssertEqual(club.id, "club-1")
        XCTAssertEqual(requestCount, 2)
        MockURLProtocol.requestHandler = nil
    }

    func testClubServiceUpdatesAdvancedRulesWithoutNullFields() async throws {
        let service = try makeAuthService()
        let clubService = ClubService(client: service.apiClient)
        let clubJSON = Data(#"{"id":"club-1","name":"Thursday readers","description":null,"image":null,"state":"open","allowsReadingImport":true,"closedAt":null,"createdAt":"2026-08-20T00:00:00Z","updatedAt":"2026-08-20T00:00:00Z","viewerMembership":{"id":"membership-2","role":"member","state":"active","joinedAt":"2026-08-20T00:00:00Z","blockedAt":null,"createdAt":"2026-08-20T00:00:00Z","updatedAt":"2026-08-20T00:00:00Z"},"availableActions":[]}"#.utf8)

        MockURLProtocol.requestHandler = { request in
            XCTAssertEqual(request.httpMethod, "PATCH")
            XCTAssertEqual(request.url?.path, "/v1/clubs/club-1")

            let body = try XCTUnwrap(MockURLProtocol.bodyData(for: request))
            let json = try XCTUnwrap(JSONSerialization.jsonObject(with: body) as? [String: Any])
            XCTAssertNil(json["name"])
            XCTAssertNil(json["description"])
            XCTAssertNil(json["image"])
            XCTAssertEqual(json["allowsReadingImport"] as? Bool, true)
            XCTAssertNotNil(json["clientMutationId"] as? String)

            return (
                try XCTUnwrap(HTTPURLResponse(
                    url: try XCTUnwrap(request.url),
                    statusCode: 200,
                    httpVersion: nil,
                    headerFields: nil
                )),
                clubJSON
            )
        }

        try service.apiClient.tokenStore.save("session-token-1")
        let club = try await clubService.updateClub(
            id: "club-1",
            allowsReadingImport: true
        )

        XCTAssertEqual(club.allowsReadingImport, true)
        MockURLProtocol.requestHandler = nil
    }

    func testRestrictedClubSettingsOmitUntouchedMaskedFieldsAndIncludeRules() async throws {
        let service = try makeAuthService()
        let clubService = ClubService(client: service.apiClient)
        try service.apiClient.tokenStore.save("session-token-1")
        let clubJSON = Data(#"{"id":"club-1","name":"Restricted club","description":null,"image":null,"state":"open","allowsReadingImport":true,"closedAt":null,"createdAt":"2026-08-19T00:00:00Z","updatedAt":"2026-08-20T00:00:00Z","viewerMembership":{"id":"membership-2","role":"member","state":"active","joinedAt":"2026-08-20T00:00:00Z","blockedAt":null,"createdAt":"2026-08-20T00:00:00Z","updatedAt":"2026-08-20T00:00:00Z"},"availableActions":[],"isRestricted":true}"#.utf8)
        defer { MockURLProtocol.requestHandler = nil }

        MockURLProtocol.requestHandler = { request in
            let body = try XCTUnwrap(MockURLProtocol.bodyData(for: request))
            let json = try XCTUnwrap(JSONSerialization.jsonObject(with: body) as? [String: Any])
            XCTAssertNil(json["name"])
            XCTAssertNil(json["description"])
            XCTAssertNil(json["image"])
            XCTAssertEqual(json["allowsReadingImport"] as? Bool, true)
            XCTAssertNotNil(json["clientMutationId"] as? String)
            return (try Self.emptyResponse(for: request, status: 200), clubJSON)
        }

        let updated = try await clubService.updateClub(
            id: "club-1",
            name: nil,
            description: nil,
            image: nil,
            allowsReadingImport: true
        )
        XCTAssertEqual(updated.allowsReadingImport, true)
    }

    func testClubSettingsIncludeExplicitlyEditedFieldsInPatch() async throws {
        let service = try makeAuthService()
        let clubService = ClubService(client: service.apiClient)
        try service.apiClient.tokenStore.save("session-token-1")
        let clubJSON = Data(#"{"id":"club-1","name":"New name","description":"New description","image":"new-image","state":"open","allowsReadingImport":true,"closedAt":null,"createdAt":"2026-08-19T00:00:00Z","updatedAt":"2026-08-20T00:00:00Z","viewerMembership":{"id":"membership-2","role":"member","state":"active","joinedAt":"2026-08-20T00:00:00Z","blockedAt":null,"createdAt":"2026-08-20T00:00:00Z","updatedAt":"2026-08-20T00:00:00Z"},"availableActions":[]}"#.utf8)
        defer { MockURLProtocol.requestHandler = nil }

        MockURLProtocol.requestHandler = { request in
            let body = try XCTUnwrap(MockURLProtocol.bodyData(for: request))
            let json = try XCTUnwrap(JSONSerialization.jsonObject(with: body) as? [String: Any])
            XCTAssertEqual(json["name"] as? String, "New name")
            XCTAssertEqual(json["description"] as? String, "New description")
            XCTAssertEqual(json["image"] as? String, "new-image")
            XCTAssertEqual(json["allowsReadingImport"] as? Bool, true)
            XCTAssertNotNil(json["clientMutationId"] as? String)
            return (try Self.emptyResponse(for: request, status: 200), clubJSON)
        }

        let updated = try await clubService.updateClub(
            id: "club-1",
            name: "New name",
            description: .some("New description"),
            image: .some("new-image"),
            allowsReadingImport: true
        )
        XCTAssertEqual(updated.name, "New name")
    }

    func testSafetyReportSubmissionSendsEachTypedTargetPayload() async throws {
        let service = try makeAuthService()
        let contractService = ClubContractService(client: service.apiClient)
        try service.apiClient.tokenStore.save("session-token-1")
        let reportID = contractFixtureUUID(27)
        let receipt = Data(#"{"reportId":"\#(reportID)","status":"open","submittedAt":"2026-01-01T00:00:00Z","closedAt":null,"expiresAt":"2026-01-31T00:00:00Z"}"#.utf8)
        let targets: [(SafetyReportTarget, Set<String>)] = [
            (
                .sharedNote(
                    clubID: contractFixtureUUID(20),
                    clubBookID: contractFixtureUUID(21),
                    membershipID: contractFixtureUUID(22),
                    annotationID: contractFixtureUUID(26)
                ),
                ["type", "clubId", "clubBookId", "membershipId", "annotationId"]
            ),
            (
                .pageReaction(
                    clubID: contractFixtureUUID(27),
                    clubBookID: contractFixtureUUID(28),
                    membershipID: contractFixtureUUID(29),
                    reactionID: contractFixtureUUID(30)
                ),
                ["type", "clubId", "clubBookId", "membershipId", "reactionId"]
            ),
            (
                .memberProfile(
                    clubID: contractFixtureUUID(23),
                    membershipID: contractFixtureUUID(24)
                ),
                ["type", "clubId", "membershipId"]
            ),
            (
                .clubDetails(clubID: contractFixtureUUID(25)),
                ["type", "clubId"]
            )
        ]

        defer { MockURLProtocol.requestHandler = nil }
        for (index, item) in targets.enumerated() {
            let target = item.0
            let expectedKeys = item.1
            let mutationID = "report-create-\(index + 1)"
            MockURLProtocol.requestHandler = { request in
                XCTAssertEqual(request.httpMethod, "POST")
                XCTAssertEqual(request.url?.path, "/v1/safety/reports")
                XCTAssertEqual(
                    request.value(forHTTPHeaderField: "Authorization"),
                    "Bearer session-token-1"
                )
                let body = try XCTUnwrap(MockURLProtocol.bodyData(for: request))
                let json = try XCTUnwrap(JSONSerialization.jsonObject(with: body) as? [String: Any])
                let targetJSON = try XCTUnwrap(json["target"] as? [String: Any])
                XCTAssertEqual(Set(targetJSON.keys), expectedKeys)
                XCTAssertEqual(json["reason"] as? String, "other")
                XCTAssertEqual(json["explanation"] as? String, "context")
                XCTAssertEqual(json["clientMutationId"] as? String, mutationID)

                switch target {
                case let .sharedNote(clubID, clubBookID, membershipID, annotationID):
                    XCTAssertEqual(targetJSON["type"] as? String, "shared_note")
                    XCTAssertEqual(targetJSON["clubId"] as? String, clubID)
                    XCTAssertEqual(targetJSON["clubBookId"] as? String, clubBookID)
                    XCTAssertEqual(targetJSON["membershipId"] as? String, membershipID)
                    XCTAssertEqual(targetJSON["annotationId"] as? String, annotationID)
                case let .pageReaction(clubID, clubBookID, membershipID, reactionID):
                    XCTAssertEqual(targetJSON["type"] as? String, "page_reaction")
                    XCTAssertEqual(targetJSON["clubId"] as? String, clubID)
                    XCTAssertEqual(targetJSON["clubBookId"] as? String, clubBookID)
                    XCTAssertEqual(targetJSON["membershipId"] as? String, membershipID)
                    XCTAssertEqual(targetJSON["reactionId"] as? String, reactionID)
                case let .memberProfile(clubID, membershipID):
                    XCTAssertEqual(targetJSON["type"] as? String, "member_profile")
                    XCTAssertEqual(targetJSON["clubId"] as? String, clubID)
                    XCTAssertEqual(targetJSON["membershipId"] as? String, membershipID)
                case let .clubDetails(clubID):
                    XCTAssertEqual(targetJSON["type"] as? String, "club_details")
                    XCTAssertEqual(targetJSON["clubId"] as? String, clubID)
                }
                return (try Self.emptyResponse(for: request, status: 201), receipt)
            }

            let result = try await contractService.submitSafetyReport(
                target: target,
                reason: .other,
                explanation: "  context  ",
                clientMutationID: mutationID
            )
            XCTAssertEqual(result.reportID, reportID)
        }
    }

    func testSafetyReportCreateRequiresExact201AndGetAccepts200() async throws {
        let service = try makeAuthService()
        let contractService = ClubContractService(client: service.apiClient)
        try service.apiClient.tokenStore.save("session-token-1")
        let reportID = contractFixtureUUID(27)
        let receipt = Data(#"{"reportId":"\#(reportID)","status":"open","submittedAt":"2026-01-01T00:00:00Z","closedAt":null,"expiresAt":"2026-01-31T00:00:00Z"}"#.utf8)
        defer { MockURLProtocol.requestHandler = nil }

        MockURLProtocol.requestHandler = { request in
            (try Self.emptyResponse(for: request, status: 200), receipt)
        }
        do {
            _ = try await contractService.submitSafetyReport(
                target: .clubDetails(clubID: contractFixtureUUID(26)),
                reason: .spam,
                clientMutationID: "report-status-1"
            )
            XCTFail("Safety report create requires the documented 201 status.")
        } catch APIClientError.invalidResponse {
            // Expected: a valid receipt with the wrong status violates the contract.
        }

        MockURLProtocol.requestHandler = { request in
            XCTAssertEqual(request.httpMethod, "GET")
            XCTAssertEqual(request.url?.path, "/v1/safety/reports/\(reportID)")
            return (try Self.emptyResponse(for: request, status: 200), receipt)
        }
        let loaded = try await contractService.safetyReport(reportID: reportID)
        XCTAssertEqual(loaded.reportID, reportID)
        XCTAssertNil(loaded.closedAt)
    }

    func testCreateSharedReadingRoundSendsTheContractRequestAndRequires201() async throws {
        let service = try makeAuthService()
        let contractService = ClubContractService(client: service.apiClient)
        try service.apiClient.tokenStore.save("session-token-1")
        defer { MockURLProtocol.requestHandler = nil }

        let clubID = contractFixtureUUID(1)
        let clubBookID = contractFixtureUUID(2)
        let roundID = contractFixtureUUID(3)
        let mutationID = "shared-round-stable-1"
        let responseJSON = Data(
            #"{"id":"\#(roundID)","clubId":"\#(clubID)","clubBookId":"\#(clubBookID)","state":"scheduled","startsAt":"2026-09-02T18:00:00Z","deadlineAt":"2026-10-02T18:00:00Z","durationDays":30,"lateJoinPolicySnapshot":"join_current","startedAt":null,"finalizedAt":null,"readings":[]}"#.utf8
        )
        var responseStatus = 201

        MockURLProtocol.requestHandler = { request in
            XCTAssertEqual(request.httpMethod, "POST")
            XCTAssertEqual(
                request.url?.path,
                "/v1/clubs/\(clubID)/shared-reading-rounds"
            )
            XCTAssertEqual(
                request.value(forHTTPHeaderField: "Authorization"),
                "Bearer session-token-1"
            )

            let body = try XCTUnwrap(MockURLProtocol.bodyData(for: request))
            let json = try XCTUnwrap(
                JSONSerialization.jsonObject(with: body) as? [String: Any]
            )
            XCTAssertEqual(json["clubBookId"] as? String, clubBookID)
            XCTAssertEqual(json["startsAt"] as? String, "2026-09-02T18:00:00Z")
            XCTAssertEqual(json["durationDays"] as? Int, 30)
            XCTAssertEqual(json["clientMutationId"] as? String, mutationID)

            return (
                try Self.emptyResponse(for: request, status: responseStatus),
                responseJSON
            )
        }

        let round = try await contractService.createSharedReadingRound(
            clubID: clubID,
            clubBookID: clubBookID,
            startsAt: "2026-09-02T18:00:00Z",
            durationDays: 30,
            clientMutationID: mutationID
        )
        XCTAssertEqual(round.id, roundID)
        XCTAssertEqual(round.state, .scheduled)

        responseStatus = 200
        do {
            _ = try await contractService.createSharedReadingRound(
                clubID: clubID,
                clubBookID: clubBookID,
                startsAt: "2026-09-02T18:00:00Z",
                durationDays: 30,
                clientMutationID: mutationID
            )
            XCTFail("A Shared Reading create response must use the documented 201 status.")
        } catch APIClientError.invalidResponse {
            // Expected: a valid body with the wrong success status still violates the contract.
        }
    }

    func testStartSharedReadingRoundSendsExistingIDAndPreservesScheduledError() async throws {
        let service = try makeAuthService()
        let contractService = ClubContractService(client: service.apiClient)
        try service.apiClient.tokenStore.save("session-token-1")
        defer { MockURLProtocol.requestHandler = nil }

        let clubID = contractFixtureUUID(1)
        let roundID = contractFixtureUUID(2)
        let mutationID = "shared-round-start-1"
        MockURLProtocol.requestHandler = { request in
            XCTAssertEqual(request.httpMethod, "POST")
            XCTAssertEqual(
                request.url?.path,
                "/v1/clubs/\(clubID)/shared-reading-rounds/\(roundID)/start"
            )
            let body = try XCTUnwrap(MockURLProtocol.bodyData(for: request))
            XCTAssertEqual(
                try JSONSerialization.jsonObject(with: body) as? [String: String],
                ["clientMutationId": mutationID]
            )
            return (
                try Self.emptyResponse(for: request, status: 409),
                Data(#"{"code":"SHARED_READING_ROUND_SCHEDULED","message":"The Shared Reading Round is scheduled to start later."}"#.utf8)
            )
        }

        do {
            _ = try await contractService.startSharedReadingRound(
                clubID: clubID,
                roundID: roundID,
                clientMutationID: mutationID
            )
            XCTFail("A scheduled-round rejection must be surfaced to the caller.")
        } catch let error as APIClientError {
            XCTAssertEqual(error.errorCode?.rawValue, "SHARED_READING_ROUND_SCHEDULED")
            XCTAssertEqual(error.serverMessage, "The Shared Reading Round is scheduled to start later.")
        }
    }

    func testSharedReadingPollTransportMatchesTheVersionedContract() async throws {
        let service = try makeAuthService()
        let contractService = ClubContractService(client: service.apiClient)
        try service.apiClient.tokenStore.save("session-token-1")
        defer { MockURLProtocol.requestHandler = nil }

        let clubID = contractFixtureUUID(1)
        let pollID = contractFixtureUUID(2)
        let firstBookID = contractFixtureUUID(3)
        let secondBookID = contractFixtureUUID(4)
        let pollJSON = Data(
            #"{"id":"\#(pollID)","clubId":"\#(clubID)","state":"open","selectedClubBookId":null,"options":[{"clubBookId":"\#(firstBookID)","voteCount":1},{"clubBookId":"\#(secondBookID)","voteCount":0}],"totalVotes":1,"viewerVoteClubBookId":"\#(firstBookID)","createdAt":"2026-09-01T18:00:00Z","closedAt":null}"#.utf8
        )

        MockURLProtocol.requestHandler = { request in
            XCTAssertEqual(
                request.value(forHTTPHeaderField: "Authorization"),
                "Bearer session-token-1"
            )

            switch (request.httpMethod, request.url?.path) {
            case ("GET", "/v1/clubs/\(clubID)/shared-reading-polls"):
                XCTAssertEqual(request.url?.query, "page=1&limit=100")
                return (
                    try Self.emptyResponse(for: request, status: 200),
                    Data(#"{"page":1,"limit":100,"hasNextPage":false,"polls":[\#(String(decoding: pollJSON, as: UTF8.self))]}"#.utf8)
                )

            case ("POST", "/v1/clubs/\(clubID)/shared-reading-polls"):
                let body = try XCTUnwrap(MockURLProtocol.bodyData(for: request))
                let json = try XCTUnwrap(
                    JSONSerialization.jsonObject(with: body) as? [String: Any]
                )
                XCTAssertEqual(json["clubBookIds"] as? [String], [firstBookID, secondBookID])
                XCTAssertEqual(json["clientMutationId"] as? String, "poll-create-1")
                return (try Self.emptyResponse(for: request, status: 201), pollJSON)

            case ("POST", "/v1/clubs/\(clubID)/shared-reading-polls/\(pollID)/vote"):
                let body = try XCTUnwrap(MockURLProtocol.bodyData(for: request))
                let json = try XCTUnwrap(
                    JSONSerialization.jsonObject(with: body) as? [String: Any]
                )
                XCTAssertEqual(json["clubBookId"] as? String, firstBookID)
                XCTAssertEqual(json["clientMutationId"] as? String, "poll-vote-1")
                return (try Self.emptyResponse(for: request, status: 200), pollJSON)

            case ("POST", "/v1/clubs/\(clubID)/shared-reading-polls/\(pollID)/cancel"):
                let body = try XCTUnwrap(MockURLProtocol.bodyData(for: request))
                let json = try XCTUnwrap(
                    JSONSerialization.jsonObject(with: body) as? [String: String]
                )
                XCTAssertEqual(json["clientMutationId"], "poll-cancel-1")
                return (try Self.emptyResponse(for: request, status: 204), Data())

            default:
                XCTFail("Unexpected Shared Reading poll request: \(request.httpMethod ?? "nil") \(request.url?.path ?? "nil")")
                throw URLError(.badURL)
            }
        }

        let listed = try await contractService.listSharedReadingPolls(clubID: clubID)
        XCTAssertEqual(listed.map(\.id), [pollID])

        let created = try await contractService.createSharedReadingPoll(
            clubID: clubID,
            clubBookIDs: [firstBookID, secondBookID],
            clientMutationID: "poll-create-1"
        )
        XCTAssertEqual(created.id, pollID)

        let voted = try await contractService.castSharedReadingPollVote(
            clubID: clubID,
            pollID: pollID,
            clubBookID: firstBookID,
            clientMutationID: "poll-vote-1"
        )
        XCTAssertEqual(voted.viewerVoteClubBookId, firstBookID)

        try await contractService.cancelSharedReadingPoll(
            clubID: clubID,
            pollID: pollID,
            clientMutationID: "poll-cancel-1"
        )
    }

    func testSharedReadingPollCreateRejectsDuplicateOptionsBeforeNetworking() async throws {
        let service = try makeAuthService()
        let contractService = ClubContractService(client: service.apiClient)
        let bookID = contractFixtureUUID(3)
        MockURLProtocol.requestHandler = { _ in
            XCTFail("An invalid poll must never reach the network.")
            throw URLError(.badServerResponse)
        }
        defer { MockURLProtocol.requestHandler = nil }

        do {
            _ = try await contractService.createSharedReadingPoll(
                clubID: contractFixtureUUID(1),
                clubBookIDs: [bookID, bookID],
                clientMutationID: "poll-invalid-1"
            )
            XCTFail("Duplicate poll options must be rejected.")
        } catch APIClientError.invalidResponse {
            // The contract requires 2–4 distinct ClubBook ids.
        }
    }

    func testSignOutEndsThisSessionAndClearsTheDevice() async throws {
        let tokenStore = InMemoryTokenStore()
        try tokenStore.save("session-token-1")
        let service = try makeAuthService(tokenStore: tokenStore)
        service.currentUser = AuthUser(
            id: "user-1",
            name: "Alex Reader",
            email: "reader@example.com",
            emailVerified: true,
            image: nil
        )

        MockURLProtocol.requestHandler = { request in
            XCTAssertEqual(request.httpMethod, "POST")
            XCTAssertEqual(request.url?.path, "/v1/auth/sign-out")
            XCTAssertEqual(
                request.value(forHTTPHeaderField: "Authorization"),
                "Bearer session-token-1"
            )

            let body = try XCTUnwrap(MockURLProtocol.bodyData(for: request))
            let json = try XCTUnwrap(
                JSONSerialization.jsonObject(with: body) as? [String: String]
            )
            XCTAssertEqual(json["session"], "this")

            return (try Self.emptyResponse(for: request, status: 200), Data())
        }

        try await service.signOut()

        XCTAssertNil(service.currentUser)
        XCTAssertNil(try tokenStore.read())
        MockURLProtocol.requestHandler = nil
    }

    func testSignOutStillClearsTheDeviceWhenTheSessionIsAlreadyGone() async throws {
        let tokenStore = InMemoryTokenStore()
        try tokenStore.save("expired-token")
        let service = try makeAuthService(tokenStore: tokenStore)

        MockURLProtocol.requestHandler = { request in
            (
                try Self.emptyResponse(for: request, status: 401),
                Data(#"{"code":"UNAUTHORIZED","message":"Session expired."}"#.utf8)
            )
        }

        // Refusing to sign out because the server already did would strand the reader
        // on a screen no request can serve.
        try await service.signOut()

        XCTAssertNil(service.currentUser)
        XCTAssertNil(try tokenStore.read())
        MockURLProtocol.requestHandler = nil
    }

    func testDeleteAccountSendsThePasswordAndClearsTheSession() async throws {
        let tokenStore = InMemoryTokenStore()
        try tokenStore.save("session-token-1")
        let service = try makeAuthService(tokenStore: tokenStore)

        MockURLProtocol.requestHandler = { request in
            XCTAssertEqual(request.httpMethod, "DELETE")
            XCTAssertEqual(request.url?.path, "/v1/auth/account")
            XCTAssertEqual(
                request.value(forHTTPHeaderField: "Authorization"),
                "Bearer session-token-1"
            )

            let body = try XCTUnwrap(MockURLProtocol.bodyData(for: request))
            let json = try XCTUnwrap(
                JSONSerialization.jsonObject(with: body) as? [String: String]
            )
            XCTAssertEqual(json["password"], "correct-horse")

            return (try Self.emptyResponse(for: request, status: 204), Data())
        }

        try await service.deleteAccount(password: "correct-horse")

        XCTAssertNil(service.currentUser)
        XCTAssertNil(try tokenStore.read())
        MockURLProtocol.requestHandler = nil
    }

    func testDeleteAccountExplainsAWrongPasswordInsteadOfEchoingTheServer() async throws {
        let model = AccountTabViewModel(authService: try makeAuthService())
        model.startDelete()
        model.deletePassword = "wrong-password"

        MockURLProtocol.requestHandler = { request in
            (
                try Self.emptyResponse(for: request, status: 401),
                Data(#"{"code":"INVALID_PASSWORD","message":"invalid password"}"#.utf8)
            )
        }

        await model.deleteAccount(language: .portugueseBR)

        XCTAssertEqual(model.deleteErrorMessage, "Essa senha não confere.")
        // The sheet stays open so the reader can correct the password in place.
        XCTAssertTrue(model.isConfirmingDelete)
        MockURLProtocol.requestHandler = nil
    }

    func testDeleteAccountExplainsClubOwnershipBeforeItCanProceed() async throws {
        let model = AccountTabViewModel(authService: try makeAuthService())
        model.deletePassword = "correct-horse"

        MockURLProtocol.requestHandler = { request in
            (
                try Self.emptyResponse(for: request, status: 409),
                Data(#"{"code":"OWNERSHIP_TRANSFER_REQUIRED","message":"transfer required"}"#.utf8)
            )
        }

        await model.deleteAccount()

        XCTAssertEqual(
            model.deleteErrorMessage,
            "You still own a club. Hand it to another member or delete the club first."
        )
        MockURLProtocol.requestHandler = nil
    }

    func testDeleteAccountRefusesAnEmptyPasswordWithoutCallingTheServer() async {
        let model = AccountTabViewModel()
        MockURLProtocol.requestHandler = { _ in
            XCTFail("An empty password must never reach the network.")
            throw URLError(.badServerResponse)
        }

        await model.deleteAccount()

        XCTAssertEqual(model.deleteErrorMessage, "Enter your password.")
        MockURLProtocol.requestHandler = nil
    }

    // MARK: Invitation management

    func testInvitationManagementCapabilityFailsClosedOutsideActiveOwnerOrAdmin() {
        XCTAssertTrue(
            ClubAccess.canManageInvitations(
                club: makeTestClub(viewerMembership: makeTestMembership(role: "owner"))
            )
        )
        XCTAssertTrue(
            ClubAccess.canManageInvitations(
                club: makeTestClub(viewerMembership: makeTestMembership(role: "admin"))
            )
        )
        XCTAssertFalse(
            ClubAccess.canManageInvitations(
                club: makeTestClub(viewerMembership: makeTestMembership(role: "member"))
            )
        )
        XCTAssertFalse(
            ClubAccess.canManageInvitations(
                club: makeTestClub(viewerMembership: makeTestMembership(role: "owner", state: "blocked"))
            )
        )
        XCTAssertFalse(ClubAccess.canManageInvitations(club: nil))
    }

    func testInvitationListCoordinatorTreatsBareEmptyArrayAsLoadedEmpty() async {
        let coordinator = ClubInvitationsCoordinator(
            clubID: contractFixtureUUID(1),
            list: { [] },
            revoke: { _, _ in
                XCTFail("An empty list has no invitation to revoke")
                throw CancellationError()
            }
        )

        await coordinator.load()

        XCTAssertEqual(coordinator.phase, .loaded)
        XCTAssertTrue(coordinator.rows.isEmpty)
        XCTAssertNil(coordinator.notice)
    }

    func testInvitationListCoordinatorPreservesEveryKnownAndUnknownStatusWithoutIdentityFields() async throws {
        let statuses = [
            "open", "accepted", "revoked", "capacity_rejected", "creator_blocked", "expired", "future_status"
        ]
        let invitations = try statuses.enumerated().map { index, status in
            try makeInvitationFixture(
                id: contractFixtureUUID(10 + index),
                status: status,
                createdAt: "2026-08-\(String(format: "%02d", index + 1))T00:00:00Z"
            )
        }
        let coordinator = ClubInvitationsCoordinator(
            clubID: contractFixtureUUID(1),
            list: { invitations },
            revoke: { _, _ in
                XCTFail("The status fixture has no revocation assertion")
                throw CancellationError()
            }
        )

        await coordinator.load()

        XCTAssertEqual(
            Set(coordinator.rows.map(\.typedStatus)),
            Set(statuses.map(InvitationStatus.init(rawValue:)))
        )
        for invitation in coordinator.rows {
            let labels = Set(Mirror(reflecting: invitation).children.compactMap(\.label))
            XCTAssertFalse(labels.contains("token"))
            XCTAssertFalse(labels.contains("shareUrl"))
        }
        XCTAssertEqual(coordinator.rows.first?.id, contractFixtureUUID(16))
        XCTAssertEqual(coordinator.rows.last?.id, contractFixtureUUID(10))
    }

    func testInvitationStatusPresentationUsesTextForAllStatusesAndLocalizesDatesAndCopy() throws {
        let english = BookclubCopy(language: .englishUS)
        let portuguese = BookclubCopy(language: .portugueseBR)
        let invitation = try makeInvitationFixture(
            id: contractFixtureUUID(20),
            status: "open",
            createdAt: "2026-08-23T00:00:00Z"
        )

        XCTAssertNotEqual(
            invitation.localizedCreatedDate(copy: english),
            invitation.localizedCreatedDate(copy: portuguese)
        )
        XCTAssertTrue(english.clubInvitationsEmptyTitle.isEmpty == false)
        XCTAssertTrue(portuguese.clubInvitationsEmptyTitle.isEmpty == false)
        XCTAssertNotEqual(english.clubInvitationsEmptyTitle, portuguese.clubInvitationsEmptyTitle)
        XCTAssertTrue(english.clubInvitationRevokeTitle("Aug 23, 2026").contains("Aug 23, 2026"))
        XCTAssertTrue(portuguese.clubInvitationRevokeTitle("23 de ago. de 2026").contains("23 de ago. de 2026"))

        for status in InvitationStatus.allCases + [.unknown("future_status")] {
            let presentation = ClubInvitationStatusPresentation.make(status: status, copy: english)
            XCTAssertFalse(presentation.label.isEmpty)
        }
        let unknown = ClubInvitationStatusPresentation.make(
            status: .unknown("future_status"),
            copy: english
        )
        XCTAssertEqual(unknown.tone, .neutral)
        XCTAssertNil(unknown.explanation)
    }

    func testInvitationCoordinatorOnlyAllowsExactOpenStatusToRevoke() async throws {
        let invitations = try [
            makeInvitationFixture(id: contractFixtureUUID(21), status: "open"),
            makeInvitationFixture(id: contractFixtureUUID(22), status: "future_status"),
            makeInvitationFixture(id: contractFixtureUUID(23), status: "accepted")
        ]
        var revokeCallCount = 0
        let coordinator = ClubInvitationsCoordinator(
            clubID: contractFixtureUUID(1),
            list: { invitations },
            revoke: { _, _ in
                revokeCallCount += 1
                return invitations[0]
            }
        )

        await coordinator.load()

        let unknownFailure = await coordinator.revoke(invitationID: contractFixtureUUID(22))
        let acceptedFailure = await coordinator.revoke(invitationID: contractFixtureUUID(23))
        XCTAssertNil(unknownFailure)
        XCTAssertNil(acceptedFailure)
        XCTAssertEqual(revokeCallCount, 0)
        XCTAssertNil(coordinator.revokingInvitationID)
    }

    func testInvitationRevokeUsesStableMutationIDAndReplacesOnlyReturnedRow() async throws {
        let newest = try makeInvitationFixture(
            id: contractFixtureUUID(30),
            status: "open",
            createdAt: "2026-08-24T00:00:00Z"
        )
        let older = try makeInvitationFixture(
            id: contractFixtureUUID(31),
            status: "accepted",
            createdAt: "2026-08-23T00:00:00Z"
        )
        let returned = try makeInvitationFixture(
            id: newest.id,
            status: "revoked",
            createdAt: newest.createdAt,
            closedAt: "2026-08-24T01:00:00Z",
            closeReason: "revoked"
        )
        var revokeCallCount = 0
        var mutationIDs: [String] = []
        let coordinator = ClubInvitationsCoordinator(
            clubID: contractFixtureUUID(1),
            list: { [newest, older] },
            revoke: { _, mutationID in
                revokeCallCount += 1
                mutationIDs.append(mutationID)
                if revokeCallCount == 1 {
                    throw APIClientError.transport(URLError(.timedOut))
                }
                return returned
            }
        )

        await coordinator.load()
        let firstFailure = await coordinator.revoke(invitationID: newest.id)
        XCTAssertEqual(firstFailure, .connectivity)
        XCTAssertEqual(coordinator.phase, .revokeFailure(newest.id))
        XCTAssertEqual(coordinator.mutationID(for: newest.id), mutationIDs.first)
        XCTAssertEqual(coordinator.rows.map(\.id), [newest.id, older.id])
        XCTAssertEqual(coordinator.rows.first?.typedStatus, .open)

        let secondFailure = await coordinator.revoke(invitationID: newest.id)
        XCTAssertNil(secondFailure)
        XCTAssertEqual(revokeCallCount, 2)
        XCTAssertEqual(mutationIDs.count, 2)
        XCTAssertEqual(mutationIDs[0], mutationIDs[1])
        XCTAssertEqual(coordinator.rows.map(\.id), [newest.id, older.id])
        XCTAssertEqual(coordinator.rows.first?.typedStatus, .revoked)
        XCTAssertEqual(coordinator.rows[1].typedStatus, .accepted)
        XCTAssertNil(coordinator.mutationID(for: newest.id))

        // Cancellation clears the retry context deterministically and never makes a
        // second transport call by itself.
        coordinator.cancelRevoke(invitationID: newest.id)
        XCTAssertNil(coordinator.revokeFailure)
        XCTAssertEqual(coordinator.phase, .loaded)
        XCTAssertEqual(revokeCallCount, 2)
    }

    func testInvitationRefreshGenerationIgnoresStaleResponse() async throws {
        let oldInvitation = try makeInvitationFixture(
            id: contractFixtureUUID(40),
            status: "open",
            createdAt: "2026-08-23T00:00:00Z"
        )
        let newInvitation = try makeInvitationFixture(
            id: contractFixtureUUID(41),
            status: "open",
            createdAt: "2026-08-24T00:00:00Z"
        )
        let firstStarted = expectation(description: "first invitation list started")
        let secondStarted = expectation(description: "second invitation list started")
        let firstGate = InvitationAcceptanceGate()
        let secondGate = InvitationAcceptanceGate()
        var requestNumber = 0
        let coordinator = ClubInvitationsCoordinator(
            clubID: contractFixtureUUID(1),
            list: {
                requestNumber += 1
                if requestNumber == 1 {
                    firstStarted.fulfill()
                    await firstGate.wait()
                    return [oldInvitation]
                }
                secondStarted.fulfill()
                await secondGate.wait()
                return [newInvitation]
            },
            revoke: { _, _ in
                XCTFail("Refresh fencing does not revoke")
                throw CancellationError()
            }
        )

        let firstLoad = Task { await coordinator.load() }
        await fulfillment(of: [firstStarted], timeout: 1)
        let secondLoad = Task { await coordinator.refresh() }
        await fulfillment(of: [secondStarted], timeout: 1)

        await secondGate.open()
        await secondLoad.value
        XCTAssertEqual(coordinator.rows.map(\.id), [newInvitation.id])
        await firstGate.open()
        await firstLoad.value

        XCTAssertEqual(coordinator.rows.map(\.id), [newInvitation.id])
        XCTAssertEqual(coordinator.phase, .loaded)
    }

    func testInvitationRefreshFailurePreservesRowsAndNeverBecomesEmpty() async throws {
        let invitation = try makeInvitationFixture(id: contractFixtureUUID(50), status: "open")
        var requestNumber = 0
        let coordinator = ClubInvitationsCoordinator(
            clubID: contractFixtureUUID(1),
            list: {
                requestNumber += 1
                if requestNumber == 1 { return [invitation] }
                throw APIClientError.transport(URLError(.notConnectedToInternet))
            },
            revoke: { _, _ in
                XCTFail("Refresh failure does not revoke")
                throw CancellationError()
            }
        )

        await coordinator.load()
        await coordinator.refresh()

        XCTAssertEqual(coordinator.rows.map(\.id), [invitation.id])
        XCTAssertEqual(coordinator.phase, .refreshFailure)
        XCTAssertEqual(coordinator.notice, .refreshFailure)
    }

    func testInvitationListForbiddenPreservesRowsAndUsesAccessLostDismissState() async throws {
        let invitation = try makeInvitationFixture(id: contractFixtureUUID(51), status: "open")
        var requestNumber = 0
        let coordinator = ClubInvitationsCoordinator(
            clubID: contractFixtureUUID(1),
            list: {
                requestNumber += 1
                if requestNumber == 1 { return [invitation] }
                throw APIClientError.http(
                    status: 403,
                    code: .known("FORBIDDEN"),
                    message: "forbidden"
                )
            },
            revoke: { _, _ in
                XCTFail("Forbidden list does not revoke")
                throw CancellationError()
            }
        )

        await coordinator.load()
        await coordinator.refresh()

        XCTAssertEqual(coordinator.rows.map(\.id), [invitation.id])
        XCTAssertEqual(coordinator.phase, .accessLost)
        XCTAssertEqual(coordinator.notice, .lostAccess)
        XCTAssertFalse(BookclubCopy(language: .englishUS).clubInvitationsLostAccess.isEmpty)
    }

    func testInvitationRevokeKeepsActionsDisabledWhileRequestIsInFlight() async throws {
        let invitation = try makeInvitationFixture(id: contractFixtureUUID(52), status: "open")
        let revokeStarted = expectation(description: "revoke started")
        let revokeGate = InvitationAcceptanceGate()
        let returned = try makeInvitationFixture(
            id: invitation.id,
            status: "revoked",
            closedAt: "2026-08-24T01:00:00Z",
            closeReason: "revoked"
        )
        let coordinator = ClubInvitationsCoordinator(
            clubID: contractFixtureUUID(1),
            list: { [invitation] },
            revoke: { _, _ in
                revokeStarted.fulfill()
                await revokeGate.wait()
                return returned
            }
        )

        await coordinator.load()
        let revokeTask = Task { await coordinator.revoke(invitationID: invitation.id) }
        await fulfillment(of: [revokeStarted], timeout: 1)
        XCTAssertTrue(coordinator.isRevoking(invitation.id))
        XCTAssertEqual(coordinator.phase, .revoking(invitation.id))

        await revokeGate.open()
        let revokeFailure = await revokeTask.value
        XCTAssertNil(revokeFailure)
        XCTAssertNil(coordinator.revokingInvitationID)
    }

    func testInvitationRevokeMapsContractRaceCodesAndConverges() async throws {
        let cases: [(String, ClubInvitationRevokeFailure, Int)] = [
            ("INVITATION_NOT_FOUND", .notFound, 404),
            ("INVITATION_EXPIRED", .expired, 409),
            ("INVITATION_REVOKED", .alreadyRevoked, 409),
            ("INVITATION_ALREADY_ACCEPTED", .alreadyAccepted, 409),
            ("CLUB_CLOSED", .conflict, 409),
            ("FORBIDDEN", .forbidden, 403),
            ("IDEMPOTENCY_KEY_REUSED", .idempotency, 409)
        ]

        for (code, expected, status) in cases {
            let invitation = try makeInvitationFixture(id: contractFixtureUUID(60 + cases.firstIndex(where: { $0.0 == code })!), status: "open")
            let coordinator = ClubInvitationsCoordinator(
                clubID: contractFixtureUUID(1),
                list: { [invitation] },
                revoke: { _, _ in
                    throw APIClientError.http(
                        status: status,
                        code: .known(code),
                        message: code
                    )
                }
            )

            await coordinator.load()
            let failure = await coordinator.revoke(invitationID: invitation.id)

            XCTAssertEqual(failure, expected, code)
            if expected == .forbidden {
                XCTAssertEqual(coordinator.phase, .accessLost, code)
            } else if expected == .idempotency {
                XCTAssertEqual(coordinator.phase, .revokeFailure(invitation.id), code)
                XCTAssertNil(coordinator.mutationID(for: invitation.id), code)
            } else {
                XCTAssertEqual(coordinator.phase, .loaded, code)
                XCTAssertEqual(coordinator.notice, notice(for: expected), code)
            }
        }
    }

    private func notice(for failure: ClubInvitationRevokeFailure) -> ClubInvitationsNotice? {
        switch failure {
        case .notFound: .notFound
        case .expired: .expired
        case .alreadyRevoked: .alreadyRevoked
        case .alreadyAccepted: .alreadyAccepted
        case .conflict: .conflict
        default: nil
        }
    }

    func testClosedClubAuthoritativelyDisablesOpenInvitationWithoutPosting() async throws {
        let invitation = try makeInvitationFixture(id: contractFixtureUUID(70), status: "open")
        let closedClub = makeTestClub(
            state: .closed,
            viewerMembership: makeTestMembership(role: "owner")
        )
        var revokeCalls = 0
        let coordinator = ClubInvitationsCoordinator(
            clubID: closedClub.id,
            list: { [invitation] },
            revoke: { _, _ in
                revokeCalls += 1
                return invitation
            },
            club: { closedClub }
        )

        await coordinator.load()

        XCTAssertEqual(coordinator.rows.first?.typedStatus, .open)
        XCTAssertEqual(coordinator.club?.state, .closed)
        XCTAssertFalse(coordinator.canManageInvitations)
        let revokeFailure = await coordinator.revoke(invitationID: invitation.id)
        XCTAssertNil(revokeFailure)
        XCTAssertEqual(revokeCalls, 0, "A contradictory open row must not create a second POST or UUID.")
    }

    func testClubClosedConflictRefreshesClubAndPropagatesItToTheStoreCallback() async throws {
        let invitation = try makeInvitationFixture(id: contractFixtureUUID(71), status: "open")
        let openClub = makeTestClub(
            state: .open,
            viewerMembership: makeTestMembership(role: "owner")
        )
        let closedClub = makeTestClub(
            state: .closed,
            viewerMembership: makeTestMembership(role: "owner")
        )
        var clubRequestCount = 0
        var listRequestCount = 0
        let store = LibraryStore(clubs: [ClubSummary(apiClub: openClub)])
        let coordinator = ClubInvitationsCoordinator(
            clubID: openClub.id,
            list: {
                listRequestCount += 1
                return [invitation]
            },
            revoke: { _, _ in
                throw APIClientError.http(
                    status: 409,
                    code: .known("CLUB_CLOSED"),
                    message: "state changed"
                )
            },
            club: {
                clubRequestCount += 1
                return clubRequestCount == 1 ? openClub : closedClub
            },
            onClubUpdated: { store.updateClubProjection($0) }
        )

        await coordinator.load()
        XCTAssertTrue(coordinator.canManageInvitations)

        let failure = await coordinator.revoke(invitationID: invitation.id)

        XCTAssertEqual(failure, .conflict)
        XCTAssertGreaterThanOrEqual(listRequestCount, 2)
        XCTAssertGreaterThanOrEqual(clubRequestCount, 2)
        XCTAssertEqual(store.clubs.first?.state, .closed)
        XCTAssertEqual(coordinator.club?.state, .closed)
        XCTAssertFalse(coordinator.canManageInvitations)
        XCTAssertEqual(coordinator.phase, .loaded)
    }

    func testConflictConvergenceFailureSuspendsRevokeUntilAuthoritativeClubAndListRecover() async throws {
        let invitation = try makeInvitationFixture(id: contractFixtureUUID(74), status: "open")
        let openClub = makeTestClub(
            state: .open,
            viewerMembership: makeTestMembership(role: "owner")
        )
        let closedClub = makeTestClub(
            state: .closed,
            viewerMembership: makeTestMembership(role: "owner")
        )
        var listCalls = 0
        var clubCalls = 0
        var mutationIDs: [String] = []
        let coordinator = ClubInvitationsCoordinator(
            clubID: openClub.id,
            list: {
                listCalls += 1
                if listCalls == 1 || listCalls == 3 { return [invitation] }
                throw APIClientError.transport(URLError(.timedOut))
            },
            revoke: { _, mutationID in
                mutationIDs.append(mutationID)
                guard mutationIDs.count == 1 else {
                    XCTFail("A suspended conflict must not issue a second POST or UUID.")
                    throw CancellationError()
                }
                throw APIClientError.http(
                    status: 409,
                    code: .known("CLUB_CLOSED"),
                    message: "closed"
                )
            },
            club: {
                clubCalls += 1
                return clubCalls == 1 ? openClub : closedClub
            }
        )

        await coordinator.load()
        XCTAssertTrue(coordinator.canManageInvitations)

        let conflictFailure = await coordinator.revoke(invitationID: invitation.id)
        XCTAssertEqual(conflictFailure, .conflict)
        XCTAssertTrue(coordinator.convergenceSuspended)
        XCTAssertFalse(coordinator.canManageInvitations)
        XCTAssertEqual(listCalls, 2, "The failed convergence list must be the only refresh attempt so far.")
        XCTAssertEqual(clubCalls, 1, "A failed list refresh must not adopt a non-authoritative Club.")

        let suspendedFailure = await coordinator.revoke(invitationID: invitation.id)
        XCTAssertNil(suspendedFailure)
        XCTAssertEqual(mutationIDs.count, 1)

        await coordinator.refresh()
        XCTAssertFalse(coordinator.convergenceSuspended)
        XCTAssertEqual(coordinator.club?.state, .closed)
        XCTAssertFalse(coordinator.canManageInvitations)
        XCTAssertEqual(listCalls, 3)
        XCTAssertEqual(clubCalls, 2)
    }

    func testListStateConflictRefreshesClubAndRetriesTheInvitationListOnce() async throws {
        let closedClub = makeTestClub(
            state: .closed,
            viewerMembership: makeTestMembership(role: "owner")
        )
        var listRequestCount = 0
        var clubRequestCount = 0
        let coordinator = ClubInvitationsCoordinator(
            clubID: closedClub.id,
            list: {
                listRequestCount += 1
                if listRequestCount == 1 {
                    throw APIClientError.http(
                        status: 409,
                        code: .known("CLUB_CLOSED"),
                        message: "closed"
                    )
                }
                return []
            },
            revoke: { _, _ in
                XCTFail("A list conflict must not attempt revoke")
                throw CancellationError()
            },
            club: {
                clubRequestCount += 1
                return closedClub
            }
        )

        await coordinator.load()

        XCTAssertEqual(listRequestCount, 2)
        XCTAssertEqual(clubRequestCount, 2)
        XCTAssertTrue(coordinator.rows.isEmpty)
        XCTAssertEqual(coordinator.phase, .loaded)
        XCTAssertFalse(coordinator.canManageInvitations)
    }

    func testRevocationFenceRejectsGETStartedBeforePOSTAfterReturnedRevoked() async throws {
        let invitation = try makeInvitationFixture(id: contractFixtureUUID(72), status: "open")
        let revoked = try makeInvitationFixture(
            id: invitation.id,
            status: "revoked",
            closedAt: "2026-08-24T01:00:00Z",
            closeReason: "revoked"
        )
        let oldReadStarted = expectation(description: "old invitation GET started")
        let oldReadGate = InvitationAcceptanceGate()
        var listRequestCount = 0
        let coordinator = ClubInvitationsCoordinator(
            clubID: contractFixtureUUID(1),
            list: {
                listRequestCount += 1
                if listRequestCount == 1 { return [invitation] }
                oldReadStarted.fulfill()
                await oldReadGate.wait()
                return [invitation]
            },
            revoke: { _, _ in revoked }
        )

        await coordinator.load()
        let oldRead = Task { await coordinator.refresh() }
        await fulfillment(of: [oldReadStarted], timeout: 1)

        let revoke = Task { await coordinator.revoke(invitationID: invitation.id) }
        let revokeResult = await revoke.value
        XCTAssertNil(revokeResult)
        XCTAssertEqual(coordinator.rows.first?.typedStatus, .revoked)

        await oldReadGate.open()
        await oldRead.value
        XCTAssertEqual(coordinator.rows.first?.typedStatus, .revoked)
        XCTAssertNotEqual(coordinator.phase, .refreshing)
    }

    func testVisibleInitialCancellationBecomesRetryableInsteadOfDeadLoading() async throws {
        var requestCount = 0
        let invitation = try makeInvitationFixture(id: contractFixtureUUID(73), status: "open")
        let coordinator = ClubInvitationsCoordinator(
            clubID: contractFixtureUUID(1),
            list: {
                requestCount += 1
                if requestCount == 1 {
                    throw APIClientError.transport(URLError(.cancelled))
                }
                return [invitation]
            },
            revoke: { _, _ in invitation }
        )

        await coordinator.load()
        XCTAssertEqual(coordinator.phase, .initialFailure)
        XCTAssertFalse(coordinator.isInitialLoading)

        await coordinator.load()
        XCTAssertEqual(coordinator.phase, .loaded)
        XCTAssertEqual(coordinator.rows.map(\.id), [invitation.id])
    }

    func testToolbarCapabilityModelFiltersItemsWithoutRoleWideMenuGate() {
        let memberViewer = makeTestMembership(role: "member")
        let member = ClubDetailToolbarCapabilities.resolve(
            club: makeTestClub(
                viewerMembership: memberViewer,
                availableActions: []
            ),
            memberships: [memberViewer]
        )
        let editorViewer = makeTestMembership(role: "member")
        let editor = ClubDetailToolbarCapabilities.resolve(
            club: makeTestClub(
                viewerMembership: editorViewer,
                availableActions: [.edit]
            ),
            memberships: [editorViewer]
        )
        let closerViewer = makeTestMembership(role: "member")
        let closer = ClubDetailToolbarCapabilities.resolve(
            club: makeTestClub(
                viewerMembership: closerViewer,
                availableActions: [.close]
            ),
            memberships: [closerViewer]
        )

        XCTAssertFalse(member.hasVisibleActions)
        XCTAssertTrue(editor.hasVisibleActions)
        XCTAssertFalse(editor.canInvite)
        XCTAssertFalse(editor.canManageInvitations)
        XCTAssertTrue(editor.canEditClub)
        XCTAssertTrue(closer.hasVisibleActions)
        XCTAssertFalse(closer.canEditClub)
        XCTAssertFalse(closer.canManageClubSettings)
    }

    func testClubDetailCapabilitiesUseIndependentServerActionsForDeleteEditAndLifecycle() {
        let deleteViewer = makeTestMembership(role: "member")
        let deleteOnly = ClubDetailSurfaceCapabilities.resolve(
            club: makeTestClub(
                state: .open,
                viewerMembership: deleteViewer,
                availableActions: [.delete]
            ),
            memberships: [deleteViewer]
        )
        let editViewer = makeTestMembership(role: "member")
        let editOnly = ClubDetailSurfaceCapabilities.resolve(
            club: makeTestClub(
                state: .open,
                viewerMembership: editViewer,
                availableActions: [.edit]
            ),
            memberships: [editViewer]
        )
        let closeViewer = makeTestMembership(role: "member")
        let closeOnly = ClubDetailSurfaceCapabilities.resolve(
            club: makeTestClub(
                state: .open,
                viewerMembership: closeViewer,
                availableActions: [.close]
            ),
            memberships: [closeViewer]
        )
        let reopenViewer = makeTestMembership(role: "member")
        let reopenOnly = ClubDetailSurfaceCapabilities.resolve(
            club: makeTestClub(
                state: .closed,
                viewerMembership: reopenViewer,
                availableActions: [.reopen]
            ),
            memberships: [reopenViewer]
        )

        XCTAssertTrue(deleteOnly.canDeleteClub)
        XCTAssertFalse(deleteOnly.canEditSettings)
        XCTAssertTrue(deleteOnly.canManageClubSettings)
        XCTAssertTrue(deleteOnly.hasRenderableMenuAction)
        XCTAssertTrue(editOnly.canEditSettings)
        XCTAssertFalse(editOnly.canDeleteClub)
        XCTAssertTrue(closeOnly.canCloseClub)
        XCTAssertFalse(closeOnly.canReopenClub)
        XCTAssertTrue(reopenOnly.canReopenClub)
        XCTAssertFalse(reopenOnly.canCloseClub)
    }

    func testClosedLeaveCapabilityKeepsTheActionMenuRenderable() {
        let viewer = makeTestMembership(role: "member", availableActions: [.leaveClub])
        let capabilities = ClubDetailSurfaceCapabilities.resolve(
            club: makeTestClub(
                state: .closed,
                viewerMembership: viewer,
                availableActions: []
            )
        )

        XCTAssertTrue(capabilities.canLeaveClub)
        XCTAssertTrue(capabilities.hasRenderableMenuAction)
        XCTAssertTrue(capabilities.hasActionMenuEntry)
    }

    func testLeaveOnlyViewerDoesNotOpenAnEmptyActionMenu() {
        let viewer = makeTestMembership(role: "member", availableActions: [.leaveClub])
        let capabilities = ClubDetailSurfaceCapabilities.resolve(
            club: makeTestClub(
                state: .open,
                viewerMembership: viewer,
                availableActions: []
            )
        )

        XCTAssertTrue(capabilities.canLeaveClub)
        XCTAssertTrue(capabilities.hasRenderableMenuAction)
        XCTAssertTrue(capabilities.hasActionMenuEntry)
    }

    func testClubLifecycleActionTableUsesStateAndServerActionsNotRole() {
        let ownerWithoutAction = ClubLifecycleCapabilities.resolve(
            club: makeTestClub(
                state: .open,
                viewerMembership: makeTestMembership(role: "owner"),
                availableActions: []
            )
        )
        XCTAssertFalse(ownerWithoutAction.canClose)
        XCTAssertFalse(ownerWithoutAction.canReopen)

        let openWithClose = ClubLifecycleCapabilities.resolve(
            club: makeTestClub(
                state: .open,
                viewerMembership: makeTestMembership(role: "member"),
                availableActions: [.close]
            )
        )
        XCTAssertTrue(openWithClose.canClose)
        XCTAssertFalse(openWithClose.canReopen)

        let closedWithReopen = ClubLifecycleCapabilities.resolve(
            club: makeTestClub(
                state: .closed,
                viewerMembership: makeTestMembership(role: "member"),
                availableActions: [.reopen]
            )
        )
        XCTAssertFalse(closedWithReopen.canClose)
        XCTAssertTrue(closedWithReopen.canReopen)

        let mismatchedOpen = ClubLifecycleCapabilities.resolve(
            club: makeTestClub(state: .open, availableActions: [.reopen])
        )
        let mismatchedClosed = ClubLifecycleCapabilities.resolve(
            club: makeTestClub(state: .closed, availableActions: [.close])
        )
        let unknownState = ClubLifecycleCapabilities.resolve(
            club: makeTestClub(state: .unknown, availableActions: [.close, .reopen])
        )
        XCTAssertFalse(mismatchedOpen.canClose || mismatchedOpen.canReopen)
        XCTAssertFalse(mismatchedClosed.canClose || mismatchedClosed.canReopen)
        XCTAssertFalse(unknownState.canClose || unknownState.canReopen)
    }

    func testClubReadOnlyFailsClosedForClosedAndUnknownStates() {
        XCTAssertFalse(makeTestClub(state: .open).isReadOnly)
        XCTAssertTrue(makeTestClub(state: .closed).isReadOnly)
        XCTAssertTrue(makeTestClub(state: .unknown).isReadOnly)
    }

    func testNonManagerLeaveActionKeepsExtensibleActionMenuEntryPoint() {
        let viewer = APIClubMembership(
            id: contractFixtureUUID(3),
            role: "member",
            state: "active",
            joinedAt: nil,
            blockedAt: nil,
            createdAt: "2026-08-24T00:00:00Z",
            updatedAt: "2026-08-24T00:00:00Z",
            user: nil,
            availableActions: [.leaveClub]
        )
        let capabilities = ClubLifecycleCapabilities.resolve(
            club: makeTestClub(viewerMembership: viewer, availableActions: [])
        )
        let toolbar = ClubDetailToolbarCapabilities.resolve(
            club: makeTestClub(viewerMembership: viewer, availableActions: [])
        )

        XCTAssertTrue(capabilities.canLeave)
        XCTAssertTrue(capabilities.hasActionMenuEntry)
        XCTAssertTrue(toolbar.hasActionMenuEntry)
        XCTAssertFalse(toolbar.canEditClub)
        XCTAssertFalse(toolbar.canManageClubSettings)
    }

    func testClubDetailSurfaceCapabilitiesHideClosedMutationsButKeepReadableContentAndReopen() {
        let openViewer = makeTestMembership(role: "owner")
        let open = ClubDetailSurfaceCapabilities.resolve(
            club: makeTestClub(
                state: .open,
                viewerMembership: openViewer,
                availableActions: [.close]
            ),
            memberships: [openViewer]
        )
        let closedViewer = makeTestMembership(role: "owner")
        let closed = ClubDetailSurfaceCapabilities.resolve(
            club: makeTestClub(
                state: .closed,
                viewerMembership: closedViewer,
                availableActions: [.reopen]
            ),
            memberships: [closedViewer]
        )
        let unknownViewer = makeTestMembership(role: "owner")
        let unknown = ClubDetailSurfaceCapabilities.resolve(
            club: makeTestClub(
                state: .unknown,
                viewerMembership: unknownViewer,
                availableActions: [.close, .reopen]
            ),
            memberships: [unknownViewer]
        )

        XCTAssertTrue(open.canAddClubBook)
        XCTAssertTrue(open.canStartClubReading)
        XCTAssertTrue(open.canManageSharedReading)
        XCTAssertTrue(open.canCloseClub)
        XCTAssertFalse(open.canReopenClub)
        XCTAssertTrue(open.readableContentVisible)

        XCTAssertFalse(closed.canAddClubBook)
        XCTAssertFalse(closed.canStartClubReading)
        XCTAssertFalse(closed.canManageSharedReading)
        XCTAssertFalse(closed.canInvite)
        XCTAssertFalse(closed.canManageInvitations)
        XCTAssertFalse(closed.canLeaveClub)
        XCTAssertFalse(closed.canEditSettings)
        XCTAssertFalse(closed.canCloseClub)
        XCTAssertTrue(closed.canReopenClub)
        XCTAssertTrue(closed.readableContentVisible)

        XCTAssertFalse(unknown.canAddClubBook)
        XCTAssertFalse(unknown.canStartClubReading)
        XCTAssertFalse(unknown.canManageSharedReading)
        XCTAssertFalse(unknown.canCloseClub)
        XCTAssertFalse(unknown.canReopenClub)
        XCTAssertTrue(unknown.readableContentVisible)
    }

    func testClubDetailSurfaceFailsClosedForMissingOrInactiveViewerAndNonManagerBookControls() {
        let member = makeTestMembership(role: "member")
        let activeMember = ClubDetailSurfaceCapabilities.resolve(
            club: makeTestClub(viewerMembership: member),
            memberships: [member]
        )
        XCTAssertFalse(activeMember.canAddClubBook)
        XCTAssertTrue(activeMember.canStartClubReading)
        XCTAssertFalse(activeMember.canManageSharedReading)
        XCTAssertTrue(activeMember.canViewSharedReadingDetails)
        XCTAssertFalse(activeMember.canInvite)
        XCTAssertFalse(activeMember.canManageInvitations)
        XCTAssertFalse(activeMember.canManageMembers)
        XCTAssertFalse(activeMember.canDeleteClubBook)

        let owner = makeTestMembership(role: "owner")
        let validOwner = ClubDetailSurfaceCapabilities.resolve(
            club: makeTestClub(
                viewerMembership: owner,
                availableActions: [.edit, .delete, .close]
            ),
            memberships: [owner]
        )
        XCTAssertTrue(validOwner.canInvite)
        XCTAssertTrue(validOwner.canManageInvitations)
        XCTAssertTrue(validOwner.canAddClubBook)
        XCTAssertTrue(validOwner.canStartClubReading)
        XCTAssertTrue(validOwner.canManageSharedReading)
        XCTAssertFalse(validOwner.canViewSharedReadingDetails)
        XCTAssertTrue(validOwner.canEditSettings)
        XCTAssertTrue(validOwner.canManageMembers)
        XCTAssertTrue(validOwner.canDeleteClubBook)
        XCTAssertTrue(validOwner.canDeleteClub)
        XCTAssertTrue(validOwner.canCloseClub)
        XCTAssertFalse(validOwner.canReopenClub)
        XCTAssertFalse(validOwner.canTransferOwnership)

        let admin = makeTestMembership(role: "admin")
        let validAdmin = ClubDetailSurfaceCapabilities.resolve(
            club: makeTestClub(viewerMembership: admin),
            memberships: [admin]
        )
        XCTAssertTrue(validAdmin.canAddClubBook)
        XCTAssertTrue(validAdmin.canManageSharedReading)
        XCTAssertTrue(validAdmin.canManageMembers)
        XCTAssertTrue(validAdmin.canDeleteClubBook)

        let blocked = makeTestMembership(role: "member", state: "blocked")
        let blockedSurface = ClubDetailSurfaceCapabilities.resolve(
            club: makeTestClub(viewerMembership: blocked),
            memberships: [blocked]
        )
        XCTAssertFalse(blockedSurface.canAddClubBook)
        XCTAssertFalse(blockedSurface.canStartClubReading)
        XCTAssertFalse(blockedSurface.canViewSharedReadingDetails)
        XCTAssertFalse(blockedSurface.canManageMembers)
        XCTAssertFalse(blockedSurface.canDeleteClubBook)

        let missingViewer = ClubDetailSurfaceCapabilities.resolve(
            club: makeTestClub(viewerMembership: nil),
            memberships: []
        )
        XCTAssertFalse(missingViewer.canAddClubBook)
        XCTAssertFalse(missingViewer.canStartClubReading)
        XCTAssertFalse(missingViewer.canManageSharedReading)
        XCTAssertFalse(missingViewer.canViewSharedReadingDetails)
        XCTAssertFalse(missingViewer.canManageMembers)
        XCTAssertFalse(missingViewer.canDeleteClubBook)

        let rosterEmpty = ClubDetailSurfaceCapabilities.resolve(
            club: makeTestClub(
                viewerMembership: owner,
                availableActions: [.edit, .delete, .close]
            ),
            memberships: []
        )
        XCTAssertFalse(rosterEmpty.canInvite)
        XCTAssertFalse(rosterEmpty.canManageInvitations)
        XCTAssertFalse(rosterEmpty.canAddClubBook)
        XCTAssertFalse(rosterEmpty.canStartClubReading)
        XCTAssertFalse(rosterEmpty.canManageSharedReading)
        XCTAssertFalse(rosterEmpty.canViewSharedReadingDetails)
        XCTAssertFalse(rosterEmpty.canEditSettings)
        XCTAssertFalse(rosterEmpty.canManageMembers)
        XCTAssertFalse(rosterEmpty.canDeleteClubBook)
        XCTAssertFalse(rosterEmpty.canDeleteClub)
        XCTAssertFalse(rosterEmpty.canCloseClub)
        XCTAssertFalse(rosterEmpty.canReopenClub)
        XCTAssertFalse(rosterEmpty.canTransferOwnership)

        let duplicateRoster = ClubDetailSurfaceCapabilities.resolve(
            club: makeTestClub(viewerMembership: owner, availableActions: [.edit, .delete, .close]),
            memberships: [owner, owner]
        )
        XCTAssertFalse(duplicateRoster.canEditSettings)
        XCTAssertFalse(duplicateRoster.canDeleteClub)
        XCTAssertFalse(duplicateRoster.canCloseClub)

        let divergentRole = makeTestMembership(role: "admin")
        let roleMismatch = ClubDetailSurfaceCapabilities.resolve(
            club: makeTestClub(viewerMembership: owner, availableActions: [.edit, .delete, .close]),
            memberships: [divergentRole]
        )
        XCTAssertFalse(roleMismatch.canInvite)
        XCTAssertFalse(roleMismatch.canEditSettings)
        XCTAssertFalse(roleMismatch.canDeleteClub)
        XCTAssertFalse(roleMismatch.canCloseClub)

        let divergentState = makeTestMembership(role: "owner", state: "blocked")
        let stateMismatch = ClubDetailSurfaceCapabilities.resolve(
            club: makeTestClub(viewerMembership: owner, availableActions: [.edit, .delete, .close]),
            memberships: [divergentState]
        )
        XCTAssertFalse(stateMismatch.canInvite)
        XCTAssertFalse(stateMismatch.canEditSettings)
        XCTAssertFalse(stateMismatch.canDeleteClub)
        XCTAssertFalse(stateMismatch.canCloseClub)

        let transferTarget = makeOwnershipMembership(
            id: contractFixtureUUID(999),
            availableActions: [.transferOwnership]
        )
        let staleActions = ClubDetailSurfaceCapabilities.resolve(
            club: makeTestClub(
                viewerMembership: owner,
                availableActions: [.edit, .delete, .close, .reopen]
            ),
            memberships: [transferTarget]
        )
        XCTAssertFalse(staleActions.canInvite)
        XCTAssertFalse(staleActions.canManageInvitations)
        XCTAssertFalse(staleActions.canAddClubBook)
        XCTAssertFalse(staleActions.canStartClubReading)
        XCTAssertFalse(staleActions.canEditSettings)
        XCTAssertFalse(staleActions.canManageMembers)
        XCTAssertFalse(staleActions.canDeleteClub)
        XCTAssertFalse(staleActions.canDeleteClubBook)
        XCTAssertFalse(staleActions.canCloseClub)
        XCTAssertFalse(staleActions.canReopenClub)
        XCTAssertFalse(staleActions.canTransferOwnership)
    }

    func testClubDetailSurfaceHidesAddAtCapacityButKeepsBookManagement() {
        let owner = makeTestMembership(role: "owner")
        let club = makeTestClub(viewerMembership: owner)
        let full = ClubDetailSurfaceCapabilities.resolve(
            club: club,
            memberships: [owner],
            clubBookPolicy: ClubBookPolicy(
                maxAvailableClubBooks: 4,
                availableClubBooks: 4
            )
        )
        let available = ClubDetailSurfaceCapabilities.resolve(
            club: club,
            memberships: [owner],
            clubBookPolicy: ClubBookPolicy(
                maxAvailableClubBooks: 4,
                availableClubBooks: 3
            )
        )

        XCTAssertFalse(full.canAddClubBook)
        XCTAssertTrue(full.canDeleteClubBook)
        XCTAssertTrue(available.canAddClubBook)
    }

    func testClubDetailSurfaceUsesMatchingRosterLeaveActionForViewerProjection() {
        let viewerProjection = makeTestMembership(role: "admin", availableActions: nil)
        let viewerWithActions = makeTestMembership(
            id: viewerProjection.id,
            role: "admin",
            availableActions: [.leaveClub]
        )
        let surface = ClubDetailSurfaceCapabilities.resolve(
            club: makeTestClub(viewerMembership: viewerProjection),
            memberships: [viewerWithActions]
        )

        XCTAssertTrue(surface.hasActionMenuEntry)
        XCTAssertTrue(surface.canLeaveClub)
        XCTAssertFalse(surface.canCloseClub)
        XCTAssertFalse(surface.canReopenClub)
        XCTAssertFalse(surface.canEditSettings)
    }

    func testLeaveCapabilityUsesOnlyMatchingMembershipActionAndFailsClosedForOwners() async {
        let viewerID = contractFixtureUUID(301)
        let clubViewer = makeOwnershipMembership(
            id: viewerID,
            role: "member",
            state: "blocked",
            availableActions: nil
        )
        let currentRow = makeOwnershipMembership(
            id: viewerID,
            role: "member",
            state: "blocked",
            availableActions: [.leaveClub]
        )
        let blocked = ClubDetailSurfaceCapabilities.resolve(
            club: makeTestClub(viewerMembership: clubViewer),
            memberships: [currentRow]
        )
        XCTAssertTrue(blocked.canLeaveClub)
        XCTAssertTrue(blocked.hasRenderableMenuAction)

        let missingAction = ClubDetailSurfaceCapabilities.resolve(
            club: makeTestClub(
                viewerMembership: makeOwnershipMembership(
                    id: viewerID,
                    role: "member",
                    state: "blocked",
                    availableActions: nil
                )
            ),
            memberships: [
                makeOwnershipMembership(
                    id: viewerID,
                    role: "member",
                    state: "blocked",
                    availableActions: nil
                )
            ]
        )
        XCTAssertFalse(missingAction.canLeaveClub)
        XCTAssertFalse(missingAction.hasRenderableMenuAction)

        let roleMismatch = ClubDetailSurfaceCapabilities.resolve(
            club: makeTestClub(viewerMembership: clubViewer),
            memberships: [
                makeOwnershipMembership(
                    id: viewerID,
                    role: "admin",
                    state: "blocked",
                    availableActions: [.leaveClub]
                )
            ]
        )
        XCTAssertFalse(roleMismatch.canLeaveClub)

        let stateMismatch = ClubDetailSurfaceCapabilities.resolve(
            club: makeTestClub(viewerMembership: clubViewer),
            memberships: [
                makeOwnershipMembership(
                    id: viewerID,
                    role: "member",
                    state: "active",
                    availableActions: [.leaveClub]
                )
            ]
        )
        XCTAssertFalse(stateMismatch.canLeaveClub)

        let unrelatedAction = makeOwnershipMembership(
            id: contractFixtureUUID(12),
            role: "member",
            state: "active",
            availableActions: [.leaveClub]
        )
        let noOwnAction = ClubDetailSurfaceCapabilities.resolve(
            club: makeTestClub(viewerMembership: makeTestMembership(role: "member")),
            memberships: [unrelatedAction]
        )
        XCTAssertFalse(noOwnAction.canLeaveClub)
        XCTAssertFalse(noOwnAction.hasRenderableMenuAction)

        let missingRoster = ClubDetailSurfaceCapabilities.resolve(
            club: makeTestClub(viewerMembership: clubViewer),
            memberships: []
        )
        XCTAssertFalse(missingRoster.canLeaveClub)

        let owner = makeTestMembership(role: "owner")
        var requests = 0
        let ownerCoordinator = ClubLeaveCoordinator(
            club: makeTestClub(viewerMembership: owner),
            memberships: [owner],
            leave: { _, _ in requests += 1 }
        )
        XCTAssertFalse(ownerCoordinator.requestConfirmation())
        await ownerCoordinator.confirm()
        XCTAssertEqual(requests, 0)
    }

    // MARK: Leave a club

    func testLeaveCoordinatorOpeningAndCancelCreateNoIDAndNoRequest() async {
        let viewer = makeTestMembership(role: "member", availableActions: [.leaveClub])
        let club = makeTestClub(viewerMembership: viewer)
        var requestCount = 0
        let coordinator = ClubLeaveCoordinator(
            club: club,
            memberships: [viewer],
            leave: { _, _ in requestCount += 1 },
            idProvider: { XCTFail("Opening or cancelling must not create an ID"); return "unused" }
        )

        XCTAssertTrue(coordinator.requestConfirmation())
        XCTAssertNil(coordinator.pendingMutationID)
        XCTAssertEqual(coordinator.phase, .confirming)

        coordinator.cancel()
        XCTAssertEqual(coordinator.phase, .idle)
        XCTAssertNil(coordinator.pendingMutationID)
        XCTAssertEqual(requestCount, 0)
    }

    func testLeaveCoordinatorUsesOneIDAndRepeatsOnlyConnectivityWithSameID() async {
        let viewer = makeTestMembership(role: "member", availableActions: [.leaveClub])
        let club = makeTestClub(viewerMembership: viewer)
        var requestIDs: [String] = []
        var attempt = 0
        let coordinator = ClubLeaveCoordinator(
            club: club,
            memberships: [viewer],
            leave: { clubID, mutationID in
                XCTAssertEqual(clubID, club.id)
                requestIDs.append(mutationID)
                attempt += 1
                if attempt == 1 {
                    throw APIClientError.transport(URLError(.notConnectedToInternet))
                }
            },
            reloadClubs: { true },
            idProvider: { "leave-stable-id" }
        )

        XCTAssertTrue(coordinator.requestConfirmation())
        await coordinator.confirm()
        XCTAssertEqual(coordinator.phase, .retryableFailure)
        XCTAssertEqual(coordinator.retryTarget, .mutation)
        XCTAssertEqual(coordinator.pendingMutationID, "leave-stable-id")
        XCTAssertTrue(coordinator.requiresExplicitResolution)
        XCTAssertFalse(coordinator.canDismiss)

        await coordinator.retry()
        XCTAssertEqual(requestIDs, ["leave-stable-id", "leave-stable-id"])
        XCTAssertEqual(coordinator.phase, .succeeded)
        XCTAssertNil(coordinator.pendingMutationID)
    }

    func testLeaveCoordinator204CleanupOrderAndReloadFollowDismissal() async {
        let viewer = makeTestMembership(role: "member", availableActions: [.leaveClub])
        let club = makeTestClub(viewerMembership: viewer)
        var events: [String] = []
        let coordinator = ClubLeaveCoordinator(
            club: club,
            memberships: [viewer],
            leave: { _, _ in events.append("post") },
            forgetSnapshot: { events.append("forget") },
            removeClub: { events.append("remove") },
            clearClubPresentation: { events.append("clear") },
            dismissDetail: { events.append("dismiss") },
            reloadClubs: {
                events.append("reload")
                return true
            },
            announce: { event in
                if event == .accepted { events.append("success") }
            },
            idProvider: { "leave-order-id" }
        )

        XCTAssertTrue(coordinator.requestConfirmation())
        await coordinator.confirm()
        XCTAssertEqual(Array(events.prefix(5)), ["post", "forget", "remove", "clear", "dismiss"])

        // The list refresh is deliberately detached from the dismissal transition.
        await Task.yield()
        XCTAssertTrue(events.contains("reload"))
        XCTAssertTrue(events.contains("success"))
        XCTAssertLessThan(events.firstIndex(of: "dismiss")!, events.firstIndex(of: "success")!)
        XCTAssertLessThan(events.firstIndex(of: "dismiss")!, events.firstIndex(of: "reload")!)
    }

    func testLeaveCoordinator404ConvergesOnlyWhenAuthoritativeClubListIsAbsent() async {
        let viewer = makeTestMembership(role: "member", availableActions: [.leaveClub])
        let club = makeTestClub(viewerMembership: viewer)
        var absentEvents: [String] = []
        let absent = ClubLeaveCoordinator(
            club: club,
            memberships: [viewer],
            leave: { _, _ in
                throw APIClientError.http(status: 404, code: .known("NOT_FOUND"), message: "gone")
            },
            clubList: { [] },
            forgetSnapshot: { absentEvents.append("forget") },
            removeClub: { absentEvents.append("remove") },
            dismissDetail: { absentEvents.append("dismiss") },
            reloadClubs: { true },
            idProvider: { "converge-absent" }
        )
        XCTAssertTrue(absent.requestConfirmation())
        await absent.confirm()
        XCTAssertEqual(absent.phase, .succeeded)
        XCTAssertEqual(absentEvents, ["forget", "remove", "dismiss"])

        let present = ClubLeaveCoordinator(
            club: club,
            memberships: [viewer],
            leave: { _, _ in
                throw APIClientError.http(status: 404, code: .known("MEMBERSHIP_NOT_FOUND"), message: "stale")
            },
            clubList: { [club] },
            reloadClubs: { true },
            idProvider: { "converge-present" }
        )
        XCTAssertTrue(present.requestConfirmation())
        await present.confirm()
        XCTAssertEqual(present.phase, .deterministicFailure)
        XCTAssertEqual(present.failure, .clubStillPresent)
        XCTAssertEqual(present.retryTarget, .none)
    }

    func testLeaveCoordinatorConvergenceRetryKeepsMutationIDAndNeverReposts() async {
        let viewer = makeTestMembership(role: "member", availableActions: [.leaveClub])
        let club = makeTestClub(viewerMembership: viewer)
        var postIDs: [String] = []
        var listAttempts = 0
        let coordinator = ClubLeaveCoordinator(
            club: club,
            memberships: [viewer],
            leave: { _, mutationID in
                postIDs.append(mutationID)
                throw APIClientError.http(
                    status: 404,
                    code: .known("NOT_FOUND"),
                    message: "eventual"
                )
            },
            clubList: {
                listAttempts += 1
                if listAttempts == 1 {
                    throw APIClientError.transport(URLError(.timedOut))
                }
                return []
            },
            reloadClubs: { true },
            idProvider: { "convergence-stable-id" }
        )

        XCTAssertTrue(coordinator.requestConfirmation())
        await coordinator.confirm()
        XCTAssertEqual(coordinator.phase, .retryableFailure)
        XCTAssertEqual(coordinator.retryTarget, .clubListConvergence)
        XCTAssertEqual(coordinator.pendingMutationID, "convergence-stable-id")
        XCTAssertTrue(coordinator.requiresExplicitResolution)
        XCTAssertFalse(coordinator.canDismiss)

        await coordinator.retry()
        XCTAssertEqual(postIDs, ["convergence-stable-id"])
        XCTAssertEqual(listAttempts, 2)
        XCTAssertEqual(coordinator.phase, .succeeded)
    }

    func testLeaveCoordinatorExplicitCancelClearsRecoverableIntent() async {
        let viewer = makeTestMembership(role: "member", availableActions: [.leaveClub])
        let club = makeTestClub(viewerMembership: viewer)
        let coordinator = ClubLeaveCoordinator(
            club: club,
            memberships: [viewer],
            leave: { _, _ in
                throw APIClientError.transport(URLError(.notConnectedToInternet))
            },
            idProvider: { "cancel-stable-id" }
        )

        XCTAssertTrue(coordinator.requestConfirmation())
        await coordinator.confirm()
        XCTAssertTrue(coordinator.requiresExplicitResolution)
        XCTAssertEqual(coordinator.pendingMutationID, "cancel-stable-id")

        coordinator.cancel()

        XCTAssertEqual(coordinator.phase, .idle)
        XCTAssertNil(coordinator.pendingClubID)
        XCTAssertNil(coordinator.pendingMutationID)
        XCTAssertFalse(coordinator.requiresExplicitResolution)
    }

    func testLeaveCoordinatorOwnershipRequiredRefreshesAndOnlyRoutesTransfer() async {
        let staleViewer = makeTestMembership(role: "member", availableActions: [.leaveClub])
        let owner = makeOwnershipMembership(id: contractFixtureUUID(3), role: "owner", availableActions: nil)
        let candidate = makeOwnershipMembership(
            id: contractFixtureUUID(12),
            availableActions: [.transferOwnership]
        )
        let initial = makeTestClub(viewerMembership: staleViewer)
        let refreshed = makeTestClub(viewerMembership: owner)
        let snapshot = makeOwnershipSnapshot(club: refreshed, memberships: [owner, candidate])
        var routeCount = 0
        var installCount = 0
        var requestCount = 0
        let coordinator = ClubLeaveCoordinator(
            club: initial,
            memberships: [staleViewer],
            leave: { _, _ in
                requestCount += 1
                throw APIClientError.http(
                    status: 409,
                    code: .known("CLUB_OWNERSHIP_TRANSFER_REQUIRED"),
                    message: "transfer first"
                )
            },
            fullRefresh: { snapshot },
            installSnapshot: { _ in installCount += 1 },
            reloadClubs: { true },
            routeOwnershipTransfer: { routeCount += 1 },
            idProvider: { "ownership-required-id" }
        )

        XCTAssertTrue(coordinator.requestConfirmation())
        await coordinator.confirm()
        XCTAssertEqual(requestCount, 1)
        XCTAssertEqual(installCount, 1)
        XCTAssertEqual(routeCount, 1)
        XCTAssertEqual(coordinator.phase, .ownershipTransferRequired)
        XCTAssertEqual(coordinator.retryTarget, .none)
    }

    func testLeaveCoordinatorIdempotencyKeyReuseNeverRepostsAndUnknownRefreshDoesNotRetryMutation() async {
        let viewer = makeTestMembership(role: "member", availableActions: [.leaveClub])
        let club = makeTestClub(viewerMembership: viewer)
        var postCount = 0
        var refreshCount = 0
        let snapshot = makeOwnershipSnapshot(club: club, memberships: [viewer])
        let coordinator = ClubLeaveCoordinator(
            club: club,
            memberships: [viewer],
            leave: { _, _ in
                postCount += 1
                throw APIClientError.http(
                    status: 409,
                    code: .known("IDEMPOTENCY_KEY_REUSED"),
                    message: "used"
                )
            },
            fullRefresh: {
                refreshCount += 1
                return snapshot
            },
            reloadClubs: { true },
            idProvider: { "idempotency-terminal-id" }
        )

        XCTAssertTrue(coordinator.requestConfirmation())
        await coordinator.confirm()
        XCTAssertEqual(postCount, 1)
        XCTAssertEqual(coordinator.failure, .idempotencyKeyReused)
        XCTAssertEqual(coordinator.retryTarget, .fullRefresh)

        await coordinator.retry()
        XCTAssertEqual(postCount, 1)
        XCTAssertEqual(refreshCount, 2)

        var unknownPostCount = 0
        var unknownRefreshCount = 0
        let unknownCoordinator = ClubLeaveCoordinator(
            club: club,
            memberships: [viewer],
            leave: { _, _ in
                unknownPostCount += 1
                throw APIClientError.http(
                    status: 409,
                    code: .known("FUTURE_LEAVE_CONFLICT"),
                    message: "future"
                )
            },
            fullRefresh: {
                unknownRefreshCount += 1
                return snapshot
            },
            idProvider: { "unknown-leave-id" }
        )
        XCTAssertTrue(unknownCoordinator.requestConfirmation())
        await unknownCoordinator.confirm()
        XCTAssertEqual(unknownPostCount, 1)
        XCTAssertEqual(unknownCoordinator.retryTarget, .fullRefresh)
        await unknownCoordinator.retry()
        XCTAssertEqual(unknownPostCount, 1)
        XCTAssertEqual(unknownRefreshCount, 2)
    }

    func testLeaveCopyNamesClubAndKeepsTheFivePermanentConsequencesInBothLanguages() {
        let english = BookclubCopy(language: .englishUS)
        let portuguese = BookclubCopy(language: .portugueseBR)
        let englishFacts = english.clubLeaveFacts("Thursday readers")
        let portugueseFacts = portuguese.clubLeaveFacts("Leitores de quinta")

        XCTAssertEqual(englishFacts.count, 5)
        XCTAssertEqual(portugueseFacts.count, 5)
        XCTAssertTrue(english.clubLeaveTitle("Thursday readers").contains("Thursday readers"))
        XCTAssertTrue(portuguese.clubLeaveTitle("Leitores de quinta").contains("Leitores de quinta"))
        XCTAssertTrue(englishFacts[0].contains("permanently"))
        XCTAssertTrue(englishFacts[1].contains("ClubReading"))
        XCTAssertTrue(englishFacts[2].contains("personal"))
        XCTAssertTrue(englishFacts[3].contains("private"))
        XCTAssertTrue(englishFacts[4].contains("invitation"))
        XCTAssertTrue(portugueseFacts[0].contains("permanentemente"))
        XCTAssertTrue(portugueseFacts[1].contains("ClubReadings"))
        XCTAssertTrue(portugueseFacts[2].contains("pessoais"))
        XCTAssertTrue(portugueseFacts[3].contains("privado"))
        XCTAssertTrue(portugueseFacts[4].contains("convite"))
        XCTAssertEqual(
            english.clubLeaveAccessibility("Thursday readers"),
            "Leave Thursday readers"
        )
        XCTAssertEqual(
            portuguese.clubLeaveAccessibility("Leitores de quinta"),
            "Sair de Leitores de quinta"
        )
    }

    func testLifecycleCopyNamesClubAndExplainsReadOnlyPreservationInBothLanguages() {
        let english = BookclubCopy(language: .englishUS)
        let portuguese = BookclubCopy(language: .portugueseBR)

        let englishBody = english.clubCloseBody("Thursday readers")
        XCTAssertTrue(englishBody.contains("read-only"))
        XCTAssertTrue(englishBody.contains("invitations"))
        XCTAssertTrue(englishBody.contains("ClubBooks"))
        XCTAssertTrue(englishBody.contains("ClubReadings"))
        XCTAssertTrue(englishBody.contains("stay connected"))
        XCTAssertTrue(englishBody.contains("progress"))
        XCTAssertTrue(englishBody.contains("notes"))
        XCTAssertTrue(englishBody.contains("ratings"))
        XCTAssertFalse(englishBody.contains("withdrawn"))
        XCTAssertTrue(english.clubCloseTitle("Thursday readers").contains("Thursday readers"))

        let portugueseBody = portuguese.clubCloseBody("Leitores de quinta")
        XCTAssertTrue(portugueseBody.contains("somente leitura"))
        XCTAssertTrue(portugueseBody.contains("convites"))
        XCTAssertTrue(portugueseBody.contains("ClubBooks"))
        XCTAssertTrue(portugueseBody.contains("ClubReadings"))
        XCTAssertTrue(portugueseBody.contains("continuam vinculadas"))
        XCTAssertTrue(portugueseBody.contains("progresso"))
        XCTAssertTrue(portugueseBody.lowercased().contains("notas"))
        XCTAssertTrue(portugueseBody.contains("avaliações"))
        XCTAssertFalse(portugueseBody.contains("encerradas"))
        XCTAssertTrue(portuguese.clubCloseTitle("Leitores de quinta").contains("Leitores de quinta"))
    }

    func testReturnedClubProjectionUpdatesStoreAndServiceBeforeLaterRefresh() throws {
        let tokenStore = InMemoryTokenStore()
        try tokenStore.save("session-token-club-projection")
        let authService = try makeAuthService(tokenStore: tokenStore)
        let service = ClubService(client: authService.apiClient)
        let initial = makeTestClub(state: .open, availableActions: [.close])
        let returned = makeTestClub(state: .closed, availableActions: [.reopen])
        let snapshot = ClubSnapshot(
            club: initial,
            memberships: [],
            membershipPolicy: nil,
            books: [],
            readings: []
        )
        service.store(snapshot)
        let store = LibraryStore(
            clubService: service,
            clubs: [ClubSummary(apiClub: initial)]
        )

        store.applyUpdatedClub(returned)

        XCTAssertEqual(store.clubs.first?.state, ClubState.closed)
        XCTAssertEqual(service.snapshot(for: returned.id)?.club.state, ClubState.closed)
        XCTAssertEqual(service.snapshot(for: returned.id)?.club.availableActions, [.reopen])
    }

    func testLibraryReloadCannotReplaceReturnedClubWithStaleListProjection() async throws {
        let tokenStore = InMemoryTokenStore()
        try tokenStore.save("session-token-lifecycle-overlay")
        let authService = try makeAuthService(tokenStore: tokenStore)
        let service = ClubService(client: authService.apiClient)
        let initial = makeTestClub(state: .open, availableActions: [.close])
        let returned = makeTestClub(state: .closed, availableActions: [.reopen])
        service.store(
            ClubSnapshot(
                club: initial,
                memberships: [],
                membershipPolicy: nil,
                books: [],
                readings: []
            )
        )
        let store = LibraryStore(
            clubService: service,
            clubs: [ClubSummary(apiClub: initial)]
        )
        let requestCounter = RequestCounter()

        MockURLProtocol.asyncRequestHandler = { request in
            if request.url?.path == "/v1/clubs" {
                let requestNumber = await requestCounter.next()
                let source = Self.clubResponseJSON(id: returned.id)
                let response: Data
                if requestNumber == 1 {
                    response = source
                } else {
                    response = Data(
                        String(decoding: source, as: UTF8.self)
                            .replacingOccurrences(of: "\"state\":\"open\"", with: "\"state\":\"closed\"")
                            .replacingOccurrences(of: "\"closedAt\":null", with: "\"closedAt\":\"2026-08-24T00:00:00Z\"")
                            .replacingOccurrences(of: "\"availableActions\":[]", with: "\"availableActions\":[\"reopen_club\"]")
                            .data(using: .utf8)!
                    )
                }
                return (
                    try Self.emptyResponse(for: request, status: 200),
                    Data("[\(String(decoding: response, as: UTF8.self))]".utf8)
                )
            }
            return (try Self.emptyResponse(for: request, status: 500), Data())
        }
        defer { MockURLProtocol.asyncRequestHandler = nil }

        store.applyUpdatedClub(returned)
        _ = await store.reloadClubs()

        XCTAssertEqual(store.clubs.first?.state, .closed)
        XCTAssertEqual(service.snapshot(for: returned.id)?.club.state, .closed)
        XCTAssertEqual(service.snapshot(for: returned.id)?.club.availableActions, [.reopen])

        _ = await store.reloadClubs()
        XCTAssertEqual(store.clubs.first?.state, .closed)
        XCTAssertEqual(service.snapshot(for: returned.id)?.club.state, .closed)
    }

    func testSnapshotRefreshInstallsFullProjectionOnlyAfterReturnedClubFence() async {
        let viewer = makeTestMembership(role: "owner")
        let returned = makeLifecycleTestClub(
            state: .closed,
            viewerMembership: viewer,
            availableActions: [.reopen]
        )
        let stale = makeLifecycleTestClub(
            state: .open,
            viewerMembership: viewer,
            availableActions: [.close]
        )
        let staleReading = APIClubReading(
            id: contractFixtureUUID(12),
            clubMembershipId: contractFixtureUUID(3),
            clubBookId: contractFixtureUUID(11),
            trackedPages: 1,
            outcome: nil,
            startedAt: "2026-08-24T00:00:00Z",
            resolvedAt: nil
        )
        let projection = ClubDetailProjection(
            snapshot: ClubSnapshot(
                club: makeLifecycleTestClub(
                    viewerMembership: viewer,
                    availableActions: [.close]
                ),
                memberships: [viewer],
                membershipPolicy: nil,
                books: [],
                readings: []
            )
        )
        var events: [String] = []
        let coordinator = ClubLifecycleCoordinator(
            club: projection.club,
            close: { _ in returned },
            reopen: { _ in returned },
            refreshProjection: {
                events.append("refresh")
                return ClubSnapshot(
                    club: stale,
                    memberships: [viewer],
                    membershipPolicy: nil,
                    books: [],
                    readings: [staleReading]
                )
            },
            reloadLibrary: {
                events.append("library")
            },
            installReturnedClub: { club in
                projection.applyReturnedClub(club)
                events.append("install-\(club.state.rawValue)")
            },
            installRefreshedSnapshot: { snapshot in
                projection.apply(snapshot)
                events.append("projection-\(snapshot.club.state.rawValue)")
            },
            announce: { _ in events.append("announce") },
            idProvider: { "snapshot-fence-id" }
        )

        coordinator.requestCloseConfirmation()
        await coordinator.confirmClose()

        XCTAssertEqual(events, ["install-closed", "refresh"])
        XCTAssertEqual(projection.club?.state, .closed)
        XCTAssertTrue(projection.readings.isEmpty)
        XCTAssertEqual(coordinator.phase, .retryableFailure)
        XCTAssertEqual(coordinator.retryTarget, .fullRefresh)
    }

    func testSnapshotRefreshInstallsReturnedProjectionBeforeLibraryAndAnnouncement() async {
        let viewer = makeTestMembership(role: "owner")
        let returned = makeLifecycleTestClub(
            state: .closed,
            viewerMembership: viewer,
            availableActions: [.reopen]
        )
        let projection = ClubDetailProjection()
        var events: [String] = []
        let coordinator = ClubLifecycleCoordinator(
            club: makeLifecycleTestClub(
                viewerMembership: viewer,
                availableActions: [.close]
            ),
            close: { _ in returned },
            reopen: { _ in returned },
            refreshProjection: {
                events.append("refresh")
                return ClubSnapshot(
                    club: returned,
                    memberships: [viewer],
                    membershipPolicy: nil,
                    books: [],
                    readings: []
                )
            },
            reloadLibrary: {
                XCTAssertEqual(projection.club?.state, .closed)
                events.append("library")
            },
            installReturnedClub: { club in
                projection.applyReturnedClub(club)
                events.append("install")
            },
            installRefreshedSnapshot: { snapshot in
                projection.apply(snapshot)
                events.append("projection")
            },
            announce: { _ in
                XCTAssertEqual(projection.club?.state, .closed)
                events.append("announce")
            },
            idProvider: { "snapshot-order-id" }
        )

        coordinator.requestCloseConfirmation()
        await coordinator.confirmClose()

        XCTAssertEqual(events, ["install", "refresh", "library", "projection", "announce"])
    }

    func testLifecycleRefreshRejectsStaleProjectionAtomicallyAndRetriesWithoutPosting() async {
        let oldReading = APIClubReading(
            id: contractFixtureUUID(20),
            clubMembershipId: contractFixtureUUID(3),
            clubBookId: contractFixtureUUID(11),
            trackedPages: 1,
            outcome: nil,
            startedAt: "2026-08-20T00:00:00Z",
            resolvedAt: nil
        )
        let staleReading = APIClubReading(
            id: contractFixtureUUID(21),
            clubMembershipId: contractFixtureUUID(3),
            clubBookId: contractFixtureUUID(11),
            trackedPages: 99,
            outcome: nil,
            startedAt: "2026-08-24T00:00:00Z",
            resolvedAt: nil
        )
        let coherentReading = APIClubReading(
            id: contractFixtureUUID(22),
            clubMembershipId: contractFixtureUUID(3),
            clubBookId: contractFixtureUUID(11),
            trackedPages: 42,
            outcome: "withdrawn",
            startedAt: "2026-08-24T00:00:00Z",
            resolvedAt: "2026-08-24T01:00:00Z"
        )
        let viewer = makeTestMembership(role: "owner")
        let initial = makeLifecycleTestClub(
            viewerMembership: viewer,
            availableActions: [.close]
        )
        let returned = makeLifecycleTestClub(
            state: .closed,
            viewerMembership: viewer,
            availableActions: [.reopen]
        )
        let stale = makeLifecycleTestClub(
            state: .open,
            viewerMembership: viewer,
            availableActions: [.close]
        )
        let projection = ClubDetailProjection(
            snapshot: ClubSnapshot(
                club: initial,
                memberships: [viewer],
                membershipPolicy: nil,
                books: [],
                readings: [oldReading]
            )
        )
        var refreshCount = 0
        var postCount = 0
        var libraryRefreshCount = 0
        var events: [String] = []
        let coordinator = ClubLifecycleCoordinator(
            club: initial,
            close: { _ in
                postCount += 1
                events.append("post")
                return returned
            },
            reopen: { _ in returned },
            refreshProjection: {
                refreshCount += 1
                events.append("fetch-\(refreshCount)")
                if refreshCount == 1 {
                    return ClubSnapshot(
                        club: stale,
                        memberships: [viewer],
                        membershipPolicy: nil,
                        books: [],
                        readings: [staleReading]
                    )
                }
                return ClubSnapshot(
                    club: returned,
                    memberships: [viewer],
                    membershipPolicy: nil,
                    books: [],
                    readings: [coherentReading]
                )
            },
            reloadLibrary: {
                libraryRefreshCount += 1
                events.append("library")
            },
            installReturnedClub: { club in
                projection.applyReturnedClub(club)
                events.append("install-returned")
            },
            installRefreshedSnapshot: { snapshot in
                projection.apply(snapshot)
                events.append("install-snapshot")
            },
            announce: { event in
                if case .mutationSucceeded(.close) = event {
                    events.append("announce-close")
                }
            },
            returnedClubInstalled: { _ in
                events.append("sheet-dismiss")
            },
            idProvider: { "atomic-close-id" }
        )

        coordinator.requestCloseConfirmation()
        await coordinator.confirmClose()

        XCTAssertEqual(postCount, 1)
        XCTAssertEqual(coordinator.club?.state, .closed)
        XCTAssertEqual(coordinator.phase, .retryableFailure)
        XCTAssertEqual(coordinator.retryTarget, .fullRefresh)
        XCTAssertEqual(projection.club?.state, .closed)
        XCTAssertEqual(projection.readings.map(\.id), [oldReading.id])
        XCTAssertEqual(libraryRefreshCount, 0)
        XCTAssertFalse(events.contains("install-snapshot"))
        XCTAssertFalse(events.contains("announce-close"))
        XCTAssertEqual(Array(events.prefix(3)), ["post", "install-returned", "sheet-dismiss"])

        await coordinator.retry()

        XCTAssertEqual(postCount, 1)
        XCTAssertEqual(coordinator.phase, .idle)
        XCTAssertEqual(coordinator.retryTarget, .none)
        XCTAssertEqual(projection.club?.state, .closed)
        XCTAssertEqual(projection.readings.map(\.id), [coherentReading.id])
        XCTAssertEqual(libraryRefreshCount, 1)
        XCTAssertEqual(events.suffix(4), ["fetch-2", "library", "install-snapshot", "announce-close"])
    }

    func testLifecycleConflictFetchRetryNeverRepeatsClosePost() async {
        var postCount = 0
        var fetchCount = 0
        let viewer = makeTestMembership(role: "owner")
        let closed = makeLifecycleTestClub(
            state: .closed,
            viewerMembership: viewer,
            availableActions: [.reopen]
        )
        let coordinator = ClubLifecycleCoordinator(
            club: makeLifecycleTestClub(
                viewerMembership: viewer,
                availableActions: [.close]
            ),
            close: { _ in
                postCount += 1
                throw APIClientError.http(status: 409, code: .known("CLUB_CLOSED"), message: "closed")
            },
            reopen: { _ in closed },
            fetch: {
                fetchCount += 1
                if fetchCount == 1 { throw URLError(.notConnectedToInternet) }
                return closed
            },
            refresh: { closed },
            idProvider: { "conflict-fetch-id" }
        )

        coordinator.requestCloseConfirmation()
        await coordinator.confirmClose()
        XCTAssertEqual(postCount, 1)
        XCTAssertEqual(coordinator.retryTarget, .authoritativeFetch)
        XCTAssertNil(coordinator.pendingMutationID)

        await coordinator.retry()

        XCTAssertEqual(postCount, 1)
        XCTAssertEqual(fetchCount, 2)
        XCTAssertEqual(coordinator.phase, .idle)
    }

    func testLifecycleNotFoundFetchRetryNeverRepeatsClosePost() async {
        var postCount = 0
        var fetchCount = 0
        let viewer = makeTestMembership(role: "owner")
        let stillVisible = makeLifecycleTestClub(
            viewerMembership: viewer,
            availableActions: [.close]
        )
        let coordinator = ClubLifecycleCoordinator(
            club: stillVisible,
            close: { _ in
                postCount += 1
                throw APIClientError.http(status: 404, code: .known("NOT_FOUND"), message: "stale")
            },
            reopen: { _ in stillVisible },
            fetch: {
                fetchCount += 1
                if fetchCount == 1 { throw URLError(.notConnectedToInternet) }
                return stillVisible
            },
            refresh: { stillVisible },
            idProvider: { "not-found-fetch-id" }
        )

        coordinator.requestCloseConfirmation()
        await coordinator.confirmClose()
        XCTAssertEqual(postCount, 1)
        XCTAssertEqual(coordinator.retryTarget, .authoritativeFetch)
        XCTAssertNil(coordinator.pendingMutationID)

        await coordinator.retry()

        XCTAssertEqual(postCount, 1)
        XCTAssertEqual(fetchCount, 2)
        XCTAssertEqual(coordinator.phase, .idle)
    }

    func testLifecycleForbiddenFetchRetryNeverRepeatsClosePost() async {
        var postCount = 0
        var fetchCount = 0
        let viewer = makeTestMembership(role: "owner")
        let updated = makeLifecycleTestClub(viewerMembership: viewer)
        let coordinator = ClubLifecycleCoordinator(
            club: makeLifecycleTestClub(
                viewerMembership: viewer,
                availableActions: [.close]
            ),
            close: { _ in
                postCount += 1
                throw APIClientError.http(status: 403, code: .known("FORBIDDEN"), message: "changed")
            },
            reopen: { _ in updated },
            fetch: {
                fetchCount += 1
                if fetchCount == 1 { throw URLError(.notConnectedToInternet) }
                return updated
            },
            refresh: { updated },
            idProvider: { "forbidden-fetch-id" }
        )

        coordinator.requestCloseConfirmation()
        await coordinator.confirmClose()
        XCTAssertEqual(postCount, 1)
        XCTAssertEqual(coordinator.retryTarget, .authoritativeFetch)
        XCTAssertNil(coordinator.pendingMutationID)

        await coordinator.retry()

        XCTAssertEqual(postCount, 1)
        XCTAssertEqual(fetchCount, 2)
        XCTAssertEqual(coordinator.phase, .accessChanged)
    }

    func testLifecycleUnknownHTTPFetchRetryNeverRepeatsClosePost() async {
        var postCount = 0
        var fetchCount = 0
        let viewer = makeTestMembership(role: "owner")
        let closed = makeLifecycleTestClub(
            state: .closed,
            viewerMembership: viewer,
            availableActions: [.reopen]
        )
        let coordinator = ClubLifecycleCoordinator(
            club: makeLifecycleTestClub(
                viewerMembership: viewer,
                availableActions: [.close]
            ),
            close: { _ in
                postCount += 1
                throw APIClientError.http(status: 500, code: .known("INTERNAL_SERVER_ERROR"), message: "unknown")
            },
            reopen: { _ in closed },
            fetch: {
                fetchCount += 1
                if fetchCount == 1 { throw URLError(.notConnectedToInternet) }
                return closed
            },
            refresh: { closed },
            idProvider: { "unknown-fetch-id" }
        )

        coordinator.requestCloseConfirmation()
        await coordinator.confirmClose()
        XCTAssertEqual(postCount, 1)
        XCTAssertEqual(coordinator.retryTarget, .authoritativeFetch)
        XCTAssertNil(coordinator.pendingMutationID)

        await coordinator.retry()

        XCTAssertEqual(postCount, 1)
        XCTAssertEqual(fetchCount, 2)
        XCTAssertEqual(coordinator.phase, .idle)
    }

    func testLifecycleIdempotencyRetryRefreshesOnlyAndBlocksNewIntentUntilRefresh() async {
        var postCount = 0
        var refreshCount = 0
        var generatedIDs = 0
        let viewer = makeTestMembership(role: "owner")
        let open = makeLifecycleTestClub(
            viewerMembership: viewer,
            availableActions: [.close]
        )
        let coordinator = ClubLifecycleCoordinator(
            club: open,
            close: { _ in
                postCount += 1
                throw APIClientError.http(
                    status: 409,
                    code: .known("IDEMPOTENCY_KEY_REUSED"),
                    message: "implementation failure"
                )
            },
            reopen: { _ in open },
            refresh: {
                refreshCount += 1
                return open
            },
            idProvider: {
                generatedIDs += 1
                return "idempotency-id"
            }
        )

        coordinator.requestCloseConfirmation()
        await coordinator.confirmClose()
        XCTAssertEqual(postCount, 1)
        XCTAssertEqual(coordinator.retryTarget, .fullRefresh)
        XCTAssertNil(coordinator.pendingMutationID)

        coordinator.requestCloseConfirmation()
        XCTAssertEqual(coordinator.phase, .deterministicFailure)
        XCTAssertEqual(generatedIDs, 1)

        await coordinator.retry()

        XCTAssertEqual(postCount, 1)
        XCTAssertEqual(refreshCount, 1)
        XCTAssertEqual(generatedIDs, 1)
        XCTAssertEqual(coordinator.retryTarget, .none)
        XCTAssertEqual(coordinator.phase, .idle)
    }

    func testReopenProjectionNeverReactivatesWithdrawnReadings() {
        let withdrawn = APIClubReading(
            id: contractFixtureUUID(10),
            clubMembershipId: contractFixtureUUID(3),
            clubBookId: contractFixtureUUID(11),
            trackedPages: 42,
            outcome: "withdrawn",
            startedAt: "2026-08-20T00:00:00Z",
            resolvedAt: "2026-08-24T00:00:00Z"
        )
        let projection = ClubDetailProjection(
            snapshot: ClubSnapshot(
                club: makeTestClub(state: .closed, availableActions: [.reopen]),
                memberships: [],
                membershipPolicy: nil,
                books: [],
                readings: [withdrawn]
            )
        )

        projection.applyReturnedClub(makeTestClub(state: .open, availableActions: [.close]))

        XCTAssertEqual(projection.club?.state, ClubState.open)
        XCTAssertEqual(projection.readings.map(\.outcome), ["withdrawn"])
    }

    func testLifecycleCloseConfirmationDoesNotPostAndCancelAbandonsIntent() async {
        var postCount = 0
        var generatedIDs = 0
        let viewer = makeTestMembership(role: "owner")
        let coordinator = ClubLifecycleCoordinator(
            club: makeLifecycleTestClub(
                viewerMembership: viewer,
                availableActions: [.close]
            ),
            close: { _ in
                postCount += 1
                return self.makeLifecycleTestClub(
                    state: .closed,
                    viewerMembership: viewer,
                    availableActions: [.reopen]
                )
            },
            reopen: { _ in
                self.makeLifecycleTestClub(
                    viewerMembership: viewer,
                    availableActions: [.close]
                )
            },
            idProvider: {
                generatedIDs += 1
                return "close-intent-id"
            }
        )

        coordinator.requestCloseConfirmation()
        XCTAssertEqual(coordinator.phase, .confirmingClose)
        XCTAssertEqual(postCount, 0)
        XCTAssertEqual(generatedIDs, 0)

        coordinator.cancel()
        XCTAssertEqual(coordinator.phase, .idle)
        XCTAssertNil(coordinator.pendingMutationID)
        XCTAssertEqual(postCount, 0)
    }

    func testLifecycleCloseInstallsReturnedClubBeforeOneRefreshLibraryReloadAndAnnouncement() async {
        var events: [String] = []
        let viewer = makeTestMembership(role: "owner")
        let returned = makeLifecycleTestClub(
            state: .closed,
            viewerMembership: viewer,
            availableActions: [.reopen]
        )
        let coordinator = ClubLifecycleCoordinator(
            club: makeLifecycleTestClub(
                viewerMembership: viewer,
                availableActions: [.close]
            ),
            close: { _ in
                events.append("post")
                return returned
            },
            reopen: { _ in returned },
            refresh: {
                events.append("detail-refresh")
                return returned
            },
            reloadLibrary: {
                events.append("library-reload")
            },
            installReturnedClub: { club in
                events.append("install-\(club.state.rawValue)")
            },
            announce: { event in
                if case .mutationSucceeded(.close) = event {
                    events.append("announce-close")
                }
            },
            returnedClubInstalled: { operation in
                if operation == .close {
                    events.append("dismiss-close-sheet")
                }
            },
            idProvider: { "close-intent-id" }
        )

        coordinator.requestCloseConfirmation()
        await coordinator.confirmClose()

        XCTAssertEqual(
            events,
            [
                "post",
                "install-closed",
                "dismiss-close-sheet",
                "detail-refresh",
                "library-reload",
                "announce-close"
            ]
        )
        XCTAssertEqual(coordinator.club?.state, ClubState.closed)
        XCTAssertEqual(coordinator.phase, .idle)
        XCTAssertNil(coordinator.pendingMutationID)
    }

    func testAcceptedCloseSheetDismissalDoesNotCancelRefreshFailureButManualDismissalDoes() async {
        var acceptedPolicy = ClubCloseSheetPresentationPolicy()

        var postCount = 0
        var refreshCount = 0
        var announcements = 0
        var sheetPresented = true
        let viewer = makeTestMembership(role: "owner")
        let returned = makeLifecycleTestClub(
            state: .closed,
            viewerMembership: viewer,
            availableActions: [.reopen]
        )
        let coordinator = ClubLifecycleCoordinator(
            club: makeLifecycleTestClub(
                viewerMembership: viewer,
                availableActions: [.close]
            ),
            close: { _ in
                postCount += 1
                return returned
            },
            reopen: { _ in returned },
            refresh: {
                refreshCount += 1
                if refreshCount == 1 {
                    throw APIClientError.transport(URLError(.timedOut))
                }
                return returned
            },
            announce: { _ in announcements += 1 },
            returnedClubInstalled: { operation in
                if operation == .close {
                    acceptedPolicy.markAcceptedMutationDismissal()
                    sheetPresented = false
                }
            },
            idProvider: { "close-intent-id" }
        )

        coordinator.requestCloseConfirmation()
        await coordinator.confirmClose()

        XCTAssertFalse(sheetPresented)
        XCTAssertEqual(coordinator.phase, .retryableFailure)
        XCTAssertEqual(coordinator.retryTarget, .fullRefresh)
        XCTAssertEqual(postCount, 1)
        XCTAssertEqual(announcements, 0)

        // The accepted dismissal is a presentation event, not cancellation. A
        // refresh failure remains actionable and retrying it must not POST again.
        XCTAssertEqual(acceptedPolicy.consumeDismissal(), .acceptedMutation)
        await coordinator.retry()
        XCTAssertEqual(coordinator.phase, .idle)
        XCTAssertEqual(postCount, 1)
        XCTAssertEqual(refreshCount, 2)
        XCTAssertEqual(announcements, 1)

        var manualPolicy = ClubCloseSheetPresentationPolicy()
        let manualDismissal = manualPolicy.consumeDismissal()
        XCTAssertEqual(manualDismissal, .manual)
        coordinator.adopt(makeLifecycleTestClub(
            viewerMembership: viewer,
            availableActions: [.close]
        ))
        coordinator.requestCloseConfirmation()
        XCTAssertEqual(coordinator.phase, .confirmingClose)
        coordinator.cancel()
        XCTAssertEqual(coordinator.phase, .idle)
    }

    func testBookclubNoticePresentationMapsEachSemanticTone() {
        let info = BookclubNoticePresentation.resolve(tone: .info, leading: .automatic)
        XCTAssertEqual(info.surfaceRole, .primaryFixed)
        XCTAssertEqual(info.foregroundRole, .onPrimaryFixedVariant)
        XCTAssertEqual(info.iconName, "info.circle")

        let error = BookclubNoticePresentation.resolve(tone: .error, leading: .automatic)
        XCTAssertEqual(error.surfaceRole, .errorContainer)
        XCTAssertEqual(error.foregroundRole, .onErrorContainer)
        XCTAssertEqual(error.iconName, "exclamationmark.circle")

        let success = BookclubNoticePresentation.resolve(tone: .success, leading: .automatic)
        XCTAssertEqual(success.surfaceRole, .tertiaryContainer)
        XCTAssertEqual(success.foregroundRole, .onTertiary)
        XCTAssertEqual(success.iconName, "checkmark.circle")
    }

    func testBookclubNoticeLegacyFalseIsInfoAndProgressIsOneAccessibleElement() {
        let legacyInfo = BookclubNotice(text: "Closed", isError: false)
        XCTAssertEqual(legacyInfo.tone, .info)
        XCTAssertEqual(legacyInfo.presentation.iconName, "info.circle")

        let progress = BookclubNotice(
            text: "Refreshing",
            tone: .info,
            leading: .progress
        )
        XCTAssertTrue(progress.presentation.usesProgressIndicator)
        XCTAssertNil(progress.presentation.iconName)
        XCTAssertTrue(progress.presentation.accessibilityLabelUsesText)
        XCTAssertEqual(progress.presentation.surfaceRole, .primaryFixed)
        XCTAssertEqual(progress.presentation.foregroundRole, .onPrimaryFixedVariant)
    }

    func testLifecycleConnectivityRetryUsesSameIDForCloseAndReopenAndCancelClearsIt() async {
        var closeIDs: [String] = []
        var reopenIDs: [String] = []
        var closeAttempts = 0
        var reopenAttempts = 0
        let viewer = makeTestMembership(role: "owner")
        let closed = makeLifecycleTestClub(
            state: .closed,
            viewerMembership: viewer,
            availableActions: [.reopen]
        )
        let open = makeLifecycleTestClub(
            state: .open,
            viewerMembership: viewer,
            availableActions: [.close]
        )
        let coordinator = ClubLifecycleCoordinator(
            club: makeLifecycleTestClub(
                viewerMembership: viewer,
                availableActions: [.close]
            ),
            close: { id in
                closeIDs.append(id)
                closeAttempts += 1
                if closeAttempts == 1 {
                    throw APIClientError.transport(URLError(.notConnectedToInternet))
                }
                return closed
            },
            reopen: { id in
                reopenIDs.append(id)
                reopenAttempts += 1
                if reopenAttempts == 1 {
                    throw APIClientError.transport(URLError(.notConnectedToInternet))
                }
                return open
            },
            refresh: { closed },
            idProvider: {
                closeAttempts == 0 ? "close-intent-id" : "reopen-intent-id"
            }
        )

        coordinator.requestCloseConfirmation()
        await coordinator.confirmClose()
        XCTAssertEqual(coordinator.phase, .retryableFailure)
        XCTAssertEqual(coordinator.pendingMutationID, "close-intent-id")
        await coordinator.retry()
        XCTAssertEqual(closeIDs, ["close-intent-id", "close-intent-id"])

        coordinator.adopt(closed)
        await coordinator.reopen()
        XCTAssertEqual(coordinator.phase, .retryableFailure)
        XCTAssertEqual(coordinator.pendingMutationID, "reopen-intent-id")
        coordinator.cancel()
        XCTAssertNil(coordinator.pendingMutationID)
        XCTAssertEqual(reopenIDs, ["reopen-intent-id"])
    }

    func testLifecycleRefreshFailurePreservesReturnedClubAndRetryDoesNotRepeatMutation() async {
        var postCount = 0
        var refreshCount = 0
        let viewer = makeTestMembership(role: "owner")
        let returned = makeLifecycleTestClub(
            state: .closed,
            viewerMembership: viewer,
            availableActions: [.reopen]
        )
        let coordinator = ClubLifecycleCoordinator(
            club: makeLifecycleTestClub(
                viewerMembership: viewer,
                availableActions: [.close]
            ),
            close: { _ in
                postCount += 1
                return returned
            },
            reopen: { _ in returned },
            refresh: {
                refreshCount += 1
                if refreshCount == 1 {
                    throw APIClientError.transport(URLError(.timedOut))
                }
                return returned
            },
            idProvider: { "close-intent-id" }
        )

        coordinator.requestCloseConfirmation()
        await coordinator.confirmClose()
        XCTAssertEqual(coordinator.club?.state, ClubState.closed)
        XCTAssertEqual(coordinator.phase, .retryableFailure)
        XCTAssertEqual(coordinator.failure, .refresh)
        XCTAssertEqual(postCount, 1)

        await coordinator.retry()
        XCTAssertEqual(coordinator.phase, .idle)
        XCTAssertEqual(coordinator.club?.state, ClubState.closed)
        XCTAssertEqual(postCount, 1)
        XCTAssertEqual(refreshCount, 2)
    }

    func testLifecycleStaleRefreshCannotOverwriteReturnedClub() async {
        let viewer = makeTestMembership(role: "owner")
        let returned = makeLifecycleTestClub(
            state: .closed,
            viewerMembership: viewer,
            availableActions: [.reopen]
        )
        let staleOpen = makeLifecycleTestClub(
            state: .open,
            viewerMembership: viewer,
            availableActions: [.close]
        )
        let coordinator = ClubLifecycleCoordinator(
            club: makeLifecycleTestClub(
                viewerMembership: viewer,
                availableActions: [.close]
            ),
            close: { _ in returned },
            reopen: { _ in returned },
            refresh: { staleOpen },
            idProvider: { "close-intent-id" }
        )

        coordinator.requestCloseConfirmation()
        await coordinator.confirmClose()

        XCTAssertEqual(coordinator.phase, .retryableFailure)
        XCTAssertEqual(coordinator.retryTarget, .fullRefresh)
        XCTAssertEqual(coordinator.club?.state, ClubState.closed)
        XCTAssertEqual(coordinator.club?.availableActions, [.reopen])
    }

    func testLifecycleMutationFencesRefreshStartedBeforePost() async {
        let staleRefreshStarted = expectation(description: "stale refresh started")
        let staleRefreshGate = InvitationAcceptanceGate()
        var refreshCount = 0
        let viewer = makeTestMembership(role: "owner")
        let returned = makeLifecycleTestClub(
            state: .closed,
            viewerMembership: viewer,
            availableActions: [.reopen]
        )
        let coordinator = ClubLifecycleCoordinator(
            club: makeLifecycleTestClub(
                viewerMembership: viewer,
                availableActions: [.close]
            ),
            close: { _ in returned },
            reopen: { _ in returned },
            refresh: {
                refreshCount += 1
                if refreshCount == 1 {
                    staleRefreshStarted.fulfill()
                    await staleRefreshGate.wait()
                    return self.makeLifecycleTestClub(
                        viewerMembership: viewer,
                        availableActions: [.close]
                    )
                }
                return returned
            },
            idProvider: { "close-intent-id" }
        )

        let staleRefresh = Task { await coordinator.refresh() }
        await fulfillment(of: [staleRefreshStarted], timeout: 1)

        // The close intent replaces the old GET generation while that GET is still
        // suspended. Its response must not be allowed to overwrite the returned Club.
        coordinator.requestCloseConfirmation()
        XCTAssertEqual(coordinator.phase, .confirmingClose)
        await coordinator.confirmClose()
        XCTAssertEqual(coordinator.club?.state, ClubState.closed)

        await staleRefreshGate.open()
        await staleRefresh.value

        XCTAssertEqual(coordinator.club?.state, ClubState.closed)
        XCTAssertEqual(coordinator.phase, .idle)
        XCTAssertEqual(refreshCount, 2)
    }

    func testLifecycleConflictConvergesFromAuthoritativeFetchWithoutSecondPost() async {
        var postCount = 0
        var fetchCount = 0
        let viewer = makeTestMembership(role: "owner")
        let closed = makeLifecycleTestClub(
            state: .closed,
            viewerMembership: viewer,
            availableActions: [.reopen]
        )
        let coordinator = ClubLifecycleCoordinator(
            club: makeLifecycleTestClub(
                viewerMembership: viewer,
                availableActions: [.close]
            ),
            close: { _ in
                postCount += 1
                throw APIClientError.http(
                    status: 409,
                    code: .known("CLUB_CLOSED"),
                    message: "already closed"
                )
            },
            reopen: { _ in closed },
            fetch: {
                fetchCount += 1
                return closed
            },
            refresh: { closed },
            idProvider: { "close-intent-id" }
        )

        coordinator.requestCloseConfirmation()
        await coordinator.confirmClose()

        XCTAssertEqual(postCount, 1)
        XCTAssertEqual(fetchCount, 1)
        XCTAssertEqual(coordinator.club?.state, ClubState.closed)
        XCTAssertEqual(coordinator.phase, .idle)
    }

    func testLifecycleReopenConflictConvergesFromAuthoritativeFetchWithoutSecondPost() async {
        var postCount = 0
        var fetchCount = 0
        let viewer = makeTestMembership(role: "owner")
        let open = makeLifecycleTestClub(
            viewerMembership: viewer,
            availableActions: [.close]
        )
        let coordinator = ClubLifecycleCoordinator(
            club: makeLifecycleTestClub(
                state: .closed,
                viewerMembership: viewer,
                availableActions: [.reopen]
            ),
            close: { _ in open },
            reopen: { _ in
                postCount += 1
                throw APIClientError.http(
                    status: 409,
                    code: .known("CLUB_NOT_CLOSED"),
                    message: "already open"
                )
            },
            fetch: {
                fetchCount += 1
                return open
            },
            refresh: { open },
            idProvider: { "reopen-intent-id" }
        )

        await coordinator.reopen()

        XCTAssertEqual(postCount, 1)
        XCTAssertEqual(fetchCount, 1)
        XCTAssertEqual(coordinator.club?.state, .open)
        XCTAssertEqual(coordinator.phase, .idle)
    }

    func testLifecycleForbiddenReloadsActionsAndNotFoundRequiresConfirmedFetch() async {
        var forgotten = 0
        let viewer = makeTestMembership(role: "owner")
        let openWithReopen = makeLifecycleTestClub(
            viewerMembership: viewer,
            availableActions: [.reopen]
        )
        let forbiddenCoordinator = ClubLifecycleCoordinator(
            club: makeLifecycleTestClub(
                viewerMembership: viewer,
                availableActions: [.close]
            ),
            close: { _ in
                throw APIClientError.http(status: 403, code: .known("FORBIDDEN"), message: "changed")
            },
            reopen: { _ in openWithReopen },
            fetch: { openWithReopen },
            forgetAndDismiss: { forgotten += 1 },
            idProvider: { "close-intent-id" }
        )
        forbiddenCoordinator.requestCloseConfirmation()
        await forbiddenCoordinator.confirmClose()
        XCTAssertEqual(forbiddenCoordinator.phase, .accessChanged)
        XCTAssertEqual(forbiddenCoordinator.club?.availableActions, [.reopen])
        XCTAssertEqual(forgotten, 0)

        let notFoundCoordinator = ClubLifecycleCoordinator(
            club: makeLifecycleTestClub(
                viewerMembership: viewer,
                availableActions: [.close]
            ),
            close: { _ in
                throw APIClientError.http(status: 404, code: .known("NOT_FOUND"), message: "gone")
            },
            reopen: { _ in openWithReopen },
            fetch: {
                throw APIClientError.http(status: 404, code: .known("NOT_FOUND"), message: "gone")
            },
            forgetAndDismiss: { forgotten += 1 },
            idProvider: { "not-found-intent-id" }
        )
        notFoundCoordinator.requestCloseConfirmation()
        await notFoundCoordinator.confirmClose()
        XCTAssertEqual(notFoundCoordinator.phase, .notFound)
        XCTAssertEqual(forgotten, 1)
    }

    func testLifecycleRefreshNotFoundRetiresCachedClubInsteadOfOfferingRetry() async {
        var forgotten = 0
        let coordinator = ClubLifecycleCoordinator(
            club: makeLifecycleTestClub(),
            close: { _ in self.makeLifecycleTestClub() },
            reopen: { _ in self.makeLifecycleTestClub() },
            refresh: {
                throw APIClientError.http(
                    status: 404,
                    code: .known("NOT_FOUND"),
                    message: "club is no longer visible"
                )
            },
            forgetAndDismiss: { forgotten += 1 }
        )

        await coordinator.refresh()

        XCTAssertEqual(coordinator.phase, .notFound)
        XCTAssertEqual(coordinator.failure, .notFound)
        XCTAssertEqual(coordinator.retryTarget, .none)
        XCTAssertEqual(forgotten, 1)
    }

    func testLifecycleIdempotencyAndUnknownFailuresNeverGenerateAnotherID() async {
        var generated = 0
        var ids: [String] = []
        var refreshCount = 0
        let viewer = makeTestMembership(role: "owner")
        let coordinator = ClubLifecycleCoordinator(
            club: makeLifecycleTestClub(
                viewerMembership: viewer,
                availableActions: [.close]
            ),
            close: { id in
                ids.append(id)
                throw APIClientError.http(
                    status: 409,
                    code: .known("IDEMPOTENCY_KEY_REUSED"),
                    message: "implementation failure"
                )
            },
            reopen: { _ in
                self.makeLifecycleTestClub(
                    viewerMembership: viewer,
                    availableActions: [.close]
                )
            },
            refresh: {
                refreshCount += 1
                return self.makeLifecycleTestClub(
                    viewerMembership: viewer,
                    availableActions: [.close]
                )
            },
            idProvider: {
                generated += 1
                return "stable-intent-id"
            }
        )
        coordinator.requestCloseConfirmation()
        await coordinator.confirmClose()
        await coordinator.retry()

        XCTAssertEqual(generated, 1)
        XCTAssertEqual(ids, ["stable-intent-id"])
        XCTAssertEqual(refreshCount, 1)
        XCTAssertEqual(coordinator.retryTarget, .none)
        XCTAssertEqual(coordinator.phase, .idle)
    }

    func testInvitationManagementRouteIsReachableThroughTheShellPath() {
        let clubID = "00000000-0000-4000-8000-000000000001"
        var navigation = AppShellNavigationState()
        navigation.navigate(.club(clubID))
        navigation.path.append(.clubInvitations(clubID))

        XCTAssertEqual(navigation.selectedTab, .clubs)
        XCTAssertEqual(navigation.path.last, .clubInvitations(clubID))
    }

    func testDepartedClubReconcilesAuthoritativeRejoinAndInvitationCreatesNewIntent() {
        let clubID = "00000000-0000-4000-8000-000000000001"
        var navigation = AppShellNavigationState()
        navigation.navigate(.club(clubID))
        navigation.path.append(.clubBook(club: clubID, book: contractFixtureUUID(2)))
        navigation.path.append(.clubInvitations(clubID))

        navigation.markClubDeparted(clubID)

        XCTAssertTrue(navigation.path.isEmpty)
        navigation.navigate(.club(clubID))
        XCTAssertTrue(navigation.path.isEmpty)

        navigation.reconcilePublishedClubs([])
        navigation.navigate(.club(clubID))
        XCTAssertTrue(navigation.path.isEmpty)

        navigation.reconcilePublishedClubs([
            ClubSummary(
                id: clubID,
                name: "Thursday readers",
                memberCount: 1,
                isOwner: false,
                reading: nil
            )
        ])
        navigation.navigate(.club(clubID))
        XCTAssertEqual(navigation.path, [.club(clubID)])

        navigation.markClubDeparted(clubID)
        navigation.allowClubInvitation(clubID)
        navigation.navigate(.club(clubID))
        XCTAssertEqual(navigation.path, [.club(clubID)])
    }

    func testAcceptedInvitationBadgeUsesNeutralRoleAndAccessLostUsesBackCopy() {
        let english = BookclubCopy(language: .englishUS)
        let portuguese = BookclubCopy(language: .portugueseBR)
        XCTAssertEqual(
            ClubInvitationStatusPresentation.make(status: .accepted, copy: english).tone,
            .neutral
        )
        XCTAssertEqual(english.backAction, "Back")
        XCTAssertEqual(portuguese.backAction, "Voltar")
        XCTAssertNotEqual(english.backAction, english.clubRetry)
        XCTAssertNotEqual(portuguese.backAction, portuguese.clubRetry)
    }

    func testToastAnnouncesSuccessExactlyOnceThroughSharedSeam() {
        let announcer = RecordingAccessibilityAnnouncer()
        let center = BookclubToastCenter(announcer: announcer)
        let message = BookclubCopy(language: .portugueseBR).clubInvitationRevokedToast

        center.show(message)

        XCTAssertEqual(center.message, message)
        XCTAssertEqual(announcer.messages, [message])
    }

    func testNoteDeletionToastAnnouncesFailureAndResetsItsErrorToneAfterSuccess() {
        let announcer = RecordingAccessibilityAnnouncer()
        let center = BookclubToastCenter(announcer: announcer)
        let copy = BookclubCopy(language: .portugueseBR)

        center.show(copy.bookNoteDeleteFailed, isError: true)
        XCTAssertTrue(center.isError)
        XCTAssertEqual(center.message, copy.bookNoteDeleteFailed)

        center.show(copy.bookNoteDeleted)
        XCTAssertFalse(center.isError)
        XCTAssertEqual(announcer.messages, [copy.bookNoteDeleteFailed, copy.bookNoteDeleted])
    }

    func testClubServiceInvitationOperationsUseRealTransportAndSuppressDuplicatePost() async throws {
        let tokenStore = InMemoryTokenStore()
        try tokenStore.save("session-token-invitation-management")
        let authService = try makeAuthService(tokenStore: tokenStore)
        let service = ClubService(client: authService.apiClient)
        let clubID = "00000000-0000-4000-8000-000000000001"
        let invitationID = "00000000-0000-4000-8000-000000000002"
        let listBody = Data(#"{"page":1,"limit":100,"hasNextPage":false,"invitations":[]}"#.utf8)
        let revokedBody = Data(#"{"id":"00000000-0000-4000-8000-000000000002","clubId":"00000000-0000-4000-8000-000000000001","creatorMembershipId":"00000000-0000-4000-8000-000000000003","acceptedMembershipId":null,"expiresAt":"2026-08-30T00:00:00Z","closedAt":"2026-08-24T01:00:00Z","closeReason":"revoked","createdAt":"2026-08-23T00:00:00Z","status":"revoked"}"#.utf8)
        let postStarted = expectation(description: "real revoke POST started")
        let postGate = InvitationAcceptanceGate()
        var requests: [URLRequest] = []

        MockURLProtocol.asyncRequestHandler = { request in
            requests.append(request)
            switch (request.httpMethod, request.url?.path) {
            case ("GET", "/v1/clubs/\(clubID)/invitations"):
                return (try Self.emptyResponse(for: request, status: 200), listBody)
            case ("POST", "/v1/clubs/\(clubID)/invitations/\(invitationID)/revoke"):
                postStarted.fulfill()
                await postGate.wait()
                return (try Self.emptyResponse(for: request, status: 200), revokedBody)
            default:
                XCTFail("Unexpected ClubService request: \(request.url?.path ?? "missing")")
                throw URLError(.badServerResponse)
            }
        }
        defer { MockURLProtocol.asyncRequestHandler = nil }

        let listed = try await service.listInvitations(clubID: clubID)
        XCTAssertTrue(listed.isEmpty)
        let first = Task {
            try await service.revokeInvitation(
                clubID: clubID,
                invitationID: invitationID,
                clientMutationID: "00000000-0000-4000-8000-000000000004"
            )
        }
        await fulfillment(of: [postStarted], timeout: 1)
        let duplicate = Task {
            try? await service.revokeInvitation(
                clubID: clubID,
                invitationID: invitationID,
                clientMutationID: "00000000-0000-4000-8000-000000000005"
            )
        }
        let duplicateResult = await duplicate.value
        XCTAssertNil(duplicateResult)
        await postGate.open()
        let returned = try await first.value

        XCTAssertEqual(returned.typedStatus, .revoked)
        XCTAssertEqual(requests.count, 2)
        XCTAssertEqual(requests[0].httpMethod, "GET")
        XCTAssertEqual(requests[0].url?.path, "/v1/clubs/\(clubID)/invitations")
        XCTAssertNil(MockURLProtocol.bodyData(for: requests[0]))
        XCTAssertEqual(requests[1].httpMethod, "POST")
        XCTAssertEqual(
            requests[1].url?.path,
            "/v1/clubs/\(clubID)/invitations/\(invitationID)/revoke"
        )
        XCTAssertEqual(requests[0].value(forHTTPHeaderField: "Authorization"), "Bearer session-token-invitation-management")
        XCTAssertEqual(requests[1].value(forHTTPHeaderField: "Authorization"), "Bearer session-token-invitation-management")
        let body = try XCTUnwrap(MockURLProtocol.bodyData(for: requests[1]))
        let object = try XCTUnwrap(JSONSerialization.jsonObject(with: body) as? [String: Any])
        XCTAssertEqual(object["clientMutationId"] as? String, "00000000-0000-4000-8000-000000000004")
    }

    // MARK: Helpers

    func testResilientStoreKeepsTheSessionInMemoryWhenTheKeychainRefuses() throws {
        let store = ResilientTokenStore(persistent: RefusingTokenStore())

        // A keychain that will not take the token must not turn a good sign-in into
        // a failed one.
        try store.save("session-token-9")

        XCTAssertEqual(try store.read(), "session-token-9")
        XCTAssertTrue(store.isMemoryOnly)

        XCTAssertThrowsError(try store.delete())
        XCTAssertFalse(store.isMemoryOnly)
        XCTAssertNil(try store.read())
    }

    func testSignInSurvivesAKeychainThatRefusesAndSaysTheSessionIsMemoryOnly() async throws {
        let store = ResilientTokenStore(persistent: RefusingTokenStore())
        let service = try makeAuthService(tokenStore: store)

        MockURLProtocol.requestHandler = { request in
            (
                try XCTUnwrap(HTTPURLResponse(
                    url: try XCTUnwrap(request.url),
                    statusCode: 200,
                    httpVersion: nil,
                    headerFields: ["set-auth-token": "session-token-9"]
                )),
                Data(#"{"user":{"id":"user-9","name":"Alex Reader","email":"reader@example.com","emailVerified":true,"image":null}}"#.utf8)
            )
        }

        let user = try await service.signIn(
            email: "reader@example.com",
            password: "correct-horse"
        )

        XCTAssertEqual(user.email, "reader@example.com")
        XCTAssertTrue(service.isAuthenticated)
        // The reader gets in, and the account tab tells them the session ends with
        // this launch.
        XCTAssertTrue(service.sessionIsMemoryOnly)
        MockURLProtocol.requestHandler = nil
    }

    func testOwnershipTransferCandidatesRequireActiveOwnerAndExactOtherAction() {
        let viewer = APIClubMembership(
            id: "viewer-membership",
            role: "owner",
            state: "active",
            joinedAt: "2026-08-24T00:00:00Z",
            blockedAt: nil,
            createdAt: "2026-08-24T00:00:00Z",
            updatedAt: "2026-08-24T00:00:00Z",
            user: APIClubUser(id: "viewer", name: "Owner", image: nil),
            availableActions: [.transferOwnership]
        )
        let target = APIClubMembership(
            id: "target-membership",
            role: "member",
            state: "active",
            joinedAt: "2026-08-24T00:00:00Z",
            blockedAt: nil,
            createdAt: "2026-08-24T00:00:00Z",
            updatedAt: "2026-08-24T00:00:00Z",
            user: APIClubUser(id: "target-user", name: "Target Reader", image: "target.png"),
            availableActions: [.transferOwnership, .leaveClub]
        )
        let sameOwner = APIClubMembership(
            id: "viewer-membership",
            role: "owner",
            state: "active",
            joinedAt: viewer.joinedAt,
            blockedAt: nil,
            createdAt: viewer.createdAt,
            updatedAt: viewer.updatedAt,
            user: viewer.user,
            availableActions: [.transferOwnership]
        )
        let anotherOwner = APIClubMembership(
            id: "another-owner",
            role: "admin",
            state: "blocked",
            joinedAt: viewer.joinedAt,
            blockedAt: nil,
            createdAt: viewer.createdAt,
            updatedAt: viewer.updatedAt,
            user: APIClubUser(id: "another-owner-user", name: "Another Owner", image: nil),
            availableActions: [.transferOwnership]
        )
        let unknownAction = APIClubMembership(
            id: "unknown-action",
            role: "member",
            state: "active",
            joinedAt: viewer.joinedAt,
            blockedAt: nil,
            createdAt: viewer.createdAt,
            updatedAt: viewer.updatedAt,
            user: APIClubUser(id: "unknown-user", name: "Unknown", image: nil),
            availableActions: [.unknown("transfer_ownership")]
        )

        let club = makeTestClub(viewerMembership: viewer)
        let candidates = OwnershipTransferCandidateResolver.resolve(
            club: club,
            memberships: [sameOwner, anotherOwner, unknownAction, target]
        )

        XCTAssertEqual(candidates.map(\.id), ["another-owner", "target-membership"])
        XCTAssertEqual(candidates.first?.user?.name, "Another Owner")
        XCTAssertEqual(candidates.first?.role, "admin")
        XCTAssertEqual(candidates.first?.state, "blocked")
        XCTAssertEqual(candidates.last?.user?.name, "Target Reader")
        XCTAssertEqual(candidates.last?.role, "member")
        XCTAssertEqual(candidates.last?.state, "active")

        let inactiveViewer = makeTestClub(
            viewerMembership: APIClubMembership(
                id: viewer.id,
                role: "owner",
                state: "blocked",
                joinedAt: viewer.joinedAt,
                blockedAt: "2026-08-24T00:00:00Z",
                createdAt: viewer.createdAt,
                updatedAt: viewer.updatedAt,
                user: viewer.user,
                availableActions: viewer.availableActions
            )
        )
        XCTAssertTrue(
            OwnershipTransferCandidateResolver.resolve(
                club: inactiveViewer,
                memberships: [target]
            ).isEmpty
        )
    }

    func testOwnershipTransferRefreshRetainsThenReplacesCandidatesAndClearsVanishedSelection() async {
        let viewer = makeOwnershipMembership(id: contractFixtureUUID(101), role: "owner")
        let target = makeOwnershipMembership(id: contractFixtureUUID(102))
        let club = makeTestClub(viewerMembership: viewer)
        let policy = OwnershipTransferPolicy(
            maxOpenOwnedClubs: 3,
            openOwnedClubs: 1,
            openOwnedClubsAfterTransfer: 0
        )
        let coordinator = ClubOwnershipTransferCoordinator(
            club: club,
            memberships: [target],
            preview: { _, candidateID in
                OwnershipTransferPreview(
                    candidateMembershipID: candidateID,
                    eligible: true,
                    rejectionReason: nil,
                    policy: policy
                )
            }
        )

        let didSelect = await coordinator.select(candidateID: target.id)
        XCTAssertTrue(didSelect)
        XCTAssertTrue(coordinator.canConfirm)

        coordinator.updateSnapshot(club: club, memberships: [], isRefreshing: true)
        XCTAssertEqual(coordinator.candidates.map(\.id), [target.id])
        XCTAssertFalse(coordinator.canSelectCandidates)

        let removed = makeOwnershipMembership(id: target.id, availableActions: [])
        coordinator.updateSnapshot(club: club, memberships: [removed], isRefreshing: false)
        XCTAssertTrue(coordinator.candidates.isEmpty)
        XCTAssertNil(coordinator.selectedCandidate)
        XCTAssertEqual(coordinator.state, .selecting)
    }

    func testOwnershipTransferLatePreviewACannotReplaceSelectedPreviewB() async {
        let viewer = makeOwnershipMembership(id: contractFixtureUUID(103), role: "owner")
        let candidateA = makeOwnershipMembership(id: contractFixtureUUID(104))
        let candidateB = makeOwnershipMembership(id: contractFixtureUUID(105))
        let club = makeTestClub(viewerMembership: viewer)
        let policy = OwnershipTransferPolicy(
            maxOpenOwnedClubs: 3,
            openOwnedClubs: 1,
            openOwnedClubsAfterTransfer: 0
        )
        let gate = OwnershipTransferPreviewGate()
        let coordinator = ClubOwnershipTransferCoordinator(
            club: club,
            memberships: [candidateA, candidateB],
            preview: { _, candidateID in
                await gate.wait(for: candidateID)
            }
        )

        let taskA = Task { await coordinator.select(candidateID: candidateA.id) }
        await gate.waitUntilStarted(candidateA.id)
        let taskB = Task { await coordinator.select(candidateID: candidateB.id) }
        await gate.waitUntilStarted(candidateB.id)

        await gate.resolve(
            candidateB.id,
            OwnershipTransferPreview(
                candidateMembershipID: candidateB.id,
                eligible: true,
                rejectionReason: nil,
                policy: policy
            )
        )
        _ = await taskB.value

        await gate.resolve(
            candidateA.id,
            OwnershipTransferPreview(
                candidateMembershipID: candidateA.id,
                eligible: true,
                rejectionReason: nil,
                policy: policy
            )
        )
        _ = await taskA.value

        guard case let .eligible(candidate, _) = coordinator.state else {
            return XCTFail("candidate B should remain the applied preview")
        }
        XCTAssertEqual(candidate.id, candidateB.id)
    }

    func testOwnershipTransferIneligibleNilAndUnknownReasonsNeverEnableConfirm() async {
        let viewer = makeOwnershipMembership(id: contractFixtureUUID(106), role: "owner")
        let target = makeOwnershipMembership(id: contractFixtureUUID(107))
        let club = makeTestClub(viewerMembership: viewer)
        let policy = OwnershipTransferPolicy(
            maxOpenOwnedClubs: 3,
            openOwnedClubs: 1,
            openOwnedClubsAfterTransfer: 0
        )
        let coordinator = ClubOwnershipTransferCoordinator(
            club: club,
            memberships: [target],
            preview: { _, candidateID in
                OwnershipTransferPreview(
                    candidateMembershipID: candidateID,
                    eligible: false,
                    rejectionReason: nil,
                    policy: policy
                )
            }
        )

        let didSelect = await coordinator.select(candidateID: target.id)
        XCTAssertTrue(didSelect)
        guard case let .ineligible(candidate, reason, returnedPolicy) = coordinator.state else {
            return XCTFail("false eligibility must stay ineligible")
        }
        XCTAssertEqual(candidate.id, target.id)
        XCTAssertNil(reason)
        XCTAssertEqual(returnedPolicy, policy)
        XCTAssertFalse(coordinator.canConfirm)

        let unknownCoordinator = ClubOwnershipTransferCoordinator(
            club: club,
            memberships: [target],
            preview: { _, candidateID in
                OwnershipTransferPreview(
                    candidateMembershipID: candidateID,
                    eligible: false,
                    rejectionReason: .unknown("NEW_SERVER_REASON"),
                    policy: policy
                )
            }
        )

        let didSelectUnknown = await unknownCoordinator.select(candidateID: target.id)
        XCTAssertTrue(didSelectUnknown)
        guard case let .ineligible(_, reason, _) = unknownCoordinator.state else {
            return XCTFail("unknown rejection should remain an ineligible preview")
        }
        XCTAssertEqual(reason, .unknown("NEW_SERVER_REASON"))
        XCTAssertFalse(unknownCoordinator.canConfirm)
    }

    func testOwnershipTransferPreviewCandidateMismatchNeverBecomesEligible() async {
        let viewer = makeOwnershipMembership(id: contractFixtureUUID(110), role: "owner")
        let target = makeOwnershipMembership(id: contractFixtureUUID(111))
        let club = makeTestClub(viewerMembership: viewer)
        let policy = OwnershipTransferPolicy(
            maxOpenOwnedClubs: 3,
            openOwnedClubs: 1,
            openOwnedClubsAfterTransfer: 0
        )
        let mismatchCoordinator = ClubOwnershipTransferCoordinator(
            club: club,
            memberships: [target],
            preview: { _, _ in
                OwnershipTransferPreview(
                    candidateMembershipID: "different-candidate",
                    eligible: true,
                    rejectionReason: nil,
                    policy: policy
                )
            }
        )

        let didSelectMismatch = await mismatchCoordinator.select(candidateID: target.id)
        XCTAssertFalse(didSelectMismatch)
        XCTAssertEqual(mismatchCoordinator.state, .selecting)
        XCTAssertFalse(mismatchCoordinator.canConfirm)
    }

    func testOwnershipTransferCreatesMutationIDOnlyAtConfirmAndIgnoresDuplicateConfirm() async {
        let viewer = makeOwnershipMembership(id: contractFixtureUUID(120), role: "owner")
        let candidate = makeOwnershipMembership(id: contractFixtureUUID(121))
        let initialClub = makeTestClub(viewerMembership: viewer, availableActions: [.close])
        let returnedPrevious = makeOwnershipMembership(
            id: viewer.id,
            role: "member",
            availableActions: [.leaveClub]
        )
        let returnedNew = makeOwnershipMembership(
            id: candidate.id,
            role: "owner",
            availableActions: [.leaveClub]
        )
        let returnedClub = makeTestClub(
            viewerMembership: returnedPrevious,
            availableActions: [.reopen]
        )
        let result = OwnershipTransferResult(
            club: returnedClub,
            previousOwnerMembership: returnedPrevious,
            newOwnerMembership: returnedNew
        )
        let authoritative = makeOwnershipSnapshot(
            club: returnedClub,
            memberships: [returnedPrevious, returnedNew]
        )
        var idCalls = 0
        var commitCalls = 0
        var postedIDs: [String] = []
        let coordinator = ClubOwnershipTransferCoordinator(
            snapshot: makeOwnershipSnapshot(
                club: initialClub,
                memberships: [viewer, candidate]
            ),
            preview: { _, candidateID in
                self.makeOwnershipPreview(candidateID: candidateID)
            },
            commit: { _, _, mutationID in
                commitCalls += 1
                postedIDs.append(mutationID)
                return result
            },
            fullRefresh: {
                authoritative
            },
            idProvider: {
                idCalls += 1
                return "mutation-120"
            }
        )

        let didSelect = await coordinator.select(candidateID: candidate.id)
        XCTAssertTrue(didSelect)
        XCTAssertTrue(coordinator.requestConfirmation())
        XCTAssertEqual(idCalls, 0)
        XCTAssertNil(coordinator.pendingMutationID)

        let didConfirm = await coordinator.confirm()
        XCTAssertTrue(didConfirm)
        XCTAssertEqual(idCalls, 1)
        XCTAssertEqual(commitCalls, 1)
        XCTAssertEqual(postedIDs, ["mutation-120"])
        XCTAssertEqual(coordinator.state, .succeeded)
        let duplicateConfirm = await coordinator.confirm()
        XCTAssertFalse(duplicateConfirm)
        XCTAssertEqual(commitCalls, 1)
    }

    func testOwnershipTransferConnectivityRetryReusesMutationAndBlocksSelection() async {
        let viewer = makeOwnershipMembership(id: contractFixtureUUID(122), role: "owner")
        let candidate = makeOwnershipMembership(id: contractFixtureUUID(123))
        let initialClub = makeTestClub(viewerMembership: viewer)
        let returnedPrevious = makeOwnershipMembership(id: viewer.id, role: "member")
        let returnedNew = makeOwnershipMembership(id: candidate.id, role: "owner")
        let returnedClub = makeTestClub(viewerMembership: returnedPrevious)
        let result = OwnershipTransferResult(
            club: returnedClub,
            previousOwnerMembership: returnedPrevious,
            newOwnerMembership: returnedNew
        )
        let authoritative = makeOwnershipSnapshot(
            club: returnedClub,
            memberships: [returnedPrevious, returnedNew]
        )
        var attempts = 0
        var postedCandidates: [String] = []
        var postedIDs: [String] = []
        var idCalls = 0
        let coordinator = ClubOwnershipTransferCoordinator(
            snapshot: makeOwnershipSnapshot(
                club: initialClub,
                memberships: [viewer, candidate]
            ),
            preview: { _, candidateID in
                self.makeOwnershipPreview(candidateID: candidateID)
            },
            commit: { _, candidateID, mutationID in
                attempts += 1
                postedCandidates.append(candidateID)
                postedIDs.append(mutationID)
                if attempts == 1 { throw URLError(.timedOut) }
                return result
            },
            fullRefresh: {
                authoritative
            },
            idProvider: {
                idCalls += 1
                return "mutation-122"
            }
        )

        let didSelect = await coordinator.select(candidateID: candidate.id)
        XCTAssertTrue(didSelect)
        XCTAssertTrue(coordinator.requestConfirmation())
        let didConfirm = await coordinator.confirm()
        XCTAssertFalse(didConfirm)
        XCTAssertEqual(coordinator.failure, .connectivity)
        XCTAssertEqual(coordinator.retryTarget, .mutation)
        XCTAssertFalse(coordinator.canSelectCandidates)
        XCTAssertFalse(coordinator.canDismiss)
        let duplicateSelection = await coordinator.select(candidateID: candidate.id)
        XCTAssertFalse(duplicateSelection)

        let didRetry = await coordinator.retry()
        XCTAssertTrue(didRetry)
        XCTAssertEqual(idCalls, 1)
        XCTAssertEqual(postedCandidates, [candidate.id, candidate.id])
        XCTAssertEqual(postedIDs, ["mutation-122", "mutation-122"])
        XCTAssertEqual(coordinator.state, .succeeded)
    }

    func testOwnershipTransferValidCommitOrdersAtomicAcceptedRefreshAndPreservesActions() async {
        let viewer = makeOwnershipMembership(id: contractFixtureUUID(124), role: "owner")
        let candidate = makeOwnershipMembership(id: contractFixtureUUID(125))
        let initialClub = makeTestClub(viewerMembership: viewer, availableActions: [.close])
        let returnedPrevious = makeOwnershipMembership(
            id: viewer.id,
            role: "member",
            availableActions: [.leaveClub]
        )
        let returnedNew = makeOwnershipMembership(
            id: candidate.id,
            role: "owner",
            availableActions: [.transferOwnership]
        )
        let returnedClub = makeTestClub(
            viewerMembership: returnedPrevious,
            availableActions: [.reopen]
        )
        let result = OwnershipTransferResult(
            club: returnedClub,
            previousOwnerMembership: returnedPrevious,
            newOwnerMembership: returnedNew
        )
        let refreshedPrevious = makeOwnershipMembership(
            id: viewer.id,
            role: "member",
            availableActions: [.leaveClub, .remove]
        )
        let refreshedNew = makeOwnershipMembership(
            id: candidate.id,
            role: "owner",
            availableActions: [.transferOwnership, .leaveClub]
        )
        let refreshedClub = makeTestClub(
            viewerMembership: refreshedPrevious,
            availableActions: [.edit]
        )
        let authoritative = makeOwnershipSnapshot(
            club: refreshedClub,
            memberships: [refreshedPrevious, refreshedNew]
        )
        var events: [String] = []
        var installed: [ClubSnapshot] = []
        let coordinator = ClubOwnershipTransferCoordinator(
            snapshot: makeOwnershipSnapshot(
                club: initialClub,
                memberships: [viewer, candidate]
            ),
            preview: { _, candidateID in
                self.makeOwnershipPreview(candidateID: candidateID)
            },
            commit: { _, _, _ in
                events.append("POST")
                return result
            },
            fullRefresh: {
                events.append("GET")
                return authoritative
            },
            atomicInstall: { snapshot in
                events.append(installed.isEmpty ? "atomic-returned" : "atomic-refreshed")
                installed.append(snapshot)
            },
            acceptedCommit: {
                events.append("accepted")
            },
            dismissFlow: {
                events.append("dismiss")
            },
            announce: {
                events.append("announce")
            },
            idProvider: { "mutation-124" }
        )

        let didSelect = await coordinator.select(candidateID: candidate.id)
        XCTAssertTrue(didSelect)
        XCTAssertTrue(coordinator.requestConfirmation())
        let didConfirm = await coordinator.confirm()
        XCTAssertTrue(didConfirm)
        XCTAssertEqual(
            events,
            ["POST", "atomic-returned", "accepted", "GET", "atomic-refreshed", "dismiss", "announce"]
        )
        XCTAssertEqual(installed.count, 2)
        XCTAssertEqual(installed[0].club.availableActions, returnedClub.availableActions)
        XCTAssertEqual(installed[0].memberships[0].availableActions, returnedPrevious.availableActions)
        XCTAssertEqual(installed[0].memberships[1].availableActions, returnedNew.availableActions)
        XCTAssertEqual(installed[1].club.availableActions, refreshedClub.availableActions)
        XCTAssertEqual(installed[1].memberships[0].availableActions, refreshedPrevious.availableActions)
        XCTAssertEqual(installed[1].memberships[1].availableActions, refreshedNew.availableActions)
    }

    func testOwnershipTransferInvalidReturnedResultNeverInstallsItAndRefreshesWithoutAnnouncement() async {
        let viewer = makeOwnershipMembership(id: contractFixtureUUID(126), role: "owner")
        let candidate = makeOwnershipMembership(id: contractFixtureUUID(127))
        let initialClub = makeTestClub(viewerMembership: viewer)
        let returnedPrevious = makeOwnershipMembership(id: viewer.id, role: "member")
        let returnedNew = makeOwnershipMembership(id: candidate.id, role: "owner")
        let returnedClub = makeTestClub(viewerMembership: returnedPrevious, availableActions: [.close])
        let authoritative = makeOwnershipSnapshot(
            club: makeTestClub(viewerMembership: returnedPrevious, availableActions: [.reopen]),
            memberships: [returnedPrevious, returnedNew]
        )
        let wrongPrevious = makeOwnershipMembership(
            id: contractFixtureUUID(128),
            role: "member"
        )
        let invalidResults = [
            OwnershipTransferResult(
                club: returnedClub,
                previousOwnerMembership: wrongPrevious,
                newOwnerMembership: returnedNew
            ),
            OwnershipTransferResult(
                club: returnedClub,
                previousOwnerMembership: makeOwnershipMembership(id: viewer.id, role: "owner"),
                newOwnerMembership: returnedNew
            )
        ]

        for invalidResult in invalidResults {
            var installs: [ClubSnapshot] = []
            var postCount = 0
            var refreshCount = 0
            var acceptedCount = 0
            var dismissCount = 0
            var announceCount = 0
            let coordinator = ClubOwnershipTransferCoordinator(
                snapshot: makeOwnershipSnapshot(
                    club: initialClub,
                    memberships: [viewer, candidate]
                ),
                preview: { _, candidateID in
                    self.makeOwnershipPreview(candidateID: candidateID)
                },
                commit: { _, _, _ in
                    postCount += 1
                    return invalidResult
                },
                fullRefresh: {
                    refreshCount += 1
                    return authoritative
                },
                atomicInstall: { installs.append($0) },
                acceptedCommit: { acceptedCount += 1 },
                dismissFlow: { dismissCount += 1 },
                announce: { announceCount += 1 },
                idProvider: { "mutation-invalid" }
            )

            let didSelectInvalid = await coordinator.select(candidateID: candidate.id)
            XCTAssertTrue(didSelectInvalid)
            XCTAssertTrue(coordinator.requestConfirmation())
            let didConfirmInvalid = await coordinator.confirm()
            XCTAssertFalse(didConfirmInvalid)
            XCTAssertEqual(postCount, 1)
            XCTAssertEqual(refreshCount, 1)
            XCTAssertEqual(installs.count, 1)
            XCTAssertEqual(installs.first?.club.availableActions, authoritative.club.availableActions)
            XCTAssertEqual(acceptedCount, 0)
            XCTAssertEqual(dismissCount, 0)
            XCTAssertEqual(announceCount, 0)
        }
    }

    func testOwnershipTransferRefreshFailureRetriesOnlyGETAfterReturnedInstall() async {
        let viewer = makeOwnershipMembership(id: contractFixtureUUID(129), role: "owner")
        let candidate = makeOwnershipMembership(id: contractFixtureUUID(130))
        let initialClub = makeTestClub(viewerMembership: viewer)
        let returnedPrevious = makeOwnershipMembership(id: viewer.id, role: "member")
        let returnedNew = makeOwnershipMembership(id: candidate.id, role: "owner")
        let returnedClub = makeTestClub(viewerMembership: returnedPrevious)
        let result = OwnershipTransferResult(
            club: returnedClub,
            previousOwnerMembership: returnedPrevious,
            newOwnerMembership: returnedNew
        )
        let authoritative = makeOwnershipSnapshot(
            club: makeTestClub(viewerMembership: returnedPrevious, availableActions: [.edit]),
            memberships: [returnedPrevious, returnedNew]
        )
        var postCount = 0
        var refreshCount = 0
        var installs: [ClubSnapshot] = []
        var dismissCount = 0
        var announceCount = 0
        let coordinator = ClubOwnershipTransferCoordinator(
            snapshot: makeOwnershipSnapshot(
                club: initialClub,
                memberships: [viewer, candidate]
            ),
            preview: { _, candidateID in
                self.makeOwnershipPreview(candidateID: candidateID)
            },
            commit: { _, _, _ in
                postCount += 1
                return result
            },
            fullRefresh: {
                refreshCount += 1
                if refreshCount == 1 { throw URLError(.timedOut) }
                return authoritative
            },
            atomicInstall: { installs.append($0) },
            dismissFlow: { dismissCount += 1 },
            announce: { announceCount += 1 },
            idProvider: { "mutation-129" }
        )

        let didSelectRefresh = await coordinator.select(candidateID: candidate.id)
        XCTAssertTrue(didSelectRefresh)
        XCTAssertTrue(coordinator.requestConfirmation())
        let didConfirmRefresh = await coordinator.confirm()
        XCTAssertFalse(didConfirmRefresh)
        XCTAssertEqual(postCount, 1)
        XCTAssertEqual(refreshCount, 1)
        XCTAssertEqual(installs.count, 1)
        XCTAssertEqual(coordinator.retryTarget, .fullRefresh)

        let didRetryRefresh = await coordinator.retry()
        XCTAssertTrue(didRetryRefresh)
        XCTAssertEqual(postCount, 1)
        XCTAssertEqual(refreshCount, 2)
        XCTAssertEqual(installs.count, 2)
        XCTAssertEqual(dismissCount, 1)
        XCTAssertEqual(announceCount, 1)
    }

    func testOwnershipTransferSemanticFamiliesRefreshWithoutRepostAndRequireFreshPreview() async {
        let clearSelectionCodes = ["MEMBERSHIP_NOT_FOUND", "MEMBERSHIP_NOT_ACTIVE"]
        let freshPreviewCodes = [
            "USER_CLUB_LIMIT_REACHED",
            "MEMBERSHIP_ROLE_CONFLICT",
            "OWNERSHIP_TRANSFER_REQUIRED",
            "CLUB_OWNERSHIP_TRANSFER_REQUIRED",
            "CLUB_CLOSED",
            "NEW_SERVER_CODE"
        ]

        for (offset, code) in (clearSelectionCodes + freshPreviewCodes).enumerated() {
            let viewer = makeOwnershipMembership(
                id: contractFixtureUUID(140 + offset),
                role: "owner"
            )
            let candidate = makeOwnershipMembership(id: contractFixtureUUID(180 + offset))
            let initialClub = makeTestClub(viewerMembership: viewer)
            let authoritative = makeOwnershipSnapshot(
                club: initialClub,
                memberships: [viewer, candidate]
            )
            var previewCount = 0
            var postCount = 0
            var refreshCount = 0
            var idCount = 0
            let coordinator = ClubOwnershipTransferCoordinator(
                snapshot: makeOwnershipSnapshot(
                    club: initialClub,
                    memberships: [viewer, candidate]
                ),
                preview: { _, candidateID in
                    previewCount += 1
                    return self.makeOwnershipPreview(candidateID: candidateID)
                },
                commit: { _, _, _ in
                    postCount += 1
                    throw APIClientError.http(
                        status: 422,
                        code: APIErrorCode(rawValue: code),
                        message: code
                    )
                },
                fullRefresh: {
                    refreshCount += 1
                    return authoritative
                },
                idProvider: {
                    idCount += 1
                    return "mutation-(code)"
                }
            )

            let didSelect = await coordinator.select(candidateID: candidate.id)
            XCTAssertTrue(didSelect)
            XCTAssertTrue(coordinator.requestConfirmation())
            let didCommit = await coordinator.confirm()
            XCTAssertFalse(didCommit)
            XCTAssertEqual(previewCount, 1, code)
            XCTAssertEqual(postCount, 1, code)
            XCTAssertEqual(refreshCount, 1, code)
            XCTAssertEqual(idCount, 1, code)
            XCTAssertNil(coordinator.selectedCandidate, code)

            if clearSelectionCodes.contains(code) {
                XCTAssertEqual(coordinator.state, .selecting, code)
                XCTAssertEqual(coordinator.retryTarget, .none, code)
                let retried = await coordinator.retry()
                XCTAssertFalse(retried, code)
                XCTAssertEqual(previewCount, 1, code)
            } else {
                XCTAssertEqual(coordinator.retryTarget, .freshPreview, code)
                let retried = await coordinator.retry()
                XCTAssertTrue(retried, code)
                XCTAssertEqual(previewCount, 2, code)
                XCTAssertEqual(postCount, 1, code)
                XCTAssertEqual(idCount, 1, code)
            }
        }
    }

    func testOwnershipTransferSemanticRecoveryClearsSelectionWhenActionDisappears() async {
        let viewer = makeOwnershipMembership(id: contractFixtureUUID(198), role: "owner")
        let candidate = makeOwnershipMembership(id: contractFixtureUUID(199))
        let authoritativeCandidate = makeOwnershipMembership(
            id: candidate.id,
            availableActions: []
        )
        let snapshot = makeOwnershipSnapshot(
            club: makeTestClub(viewerMembership: viewer),
            memberships: [viewer, authoritativeCandidate]
        )
        var postCount = 0
        var refreshCount = 0
        let coordinator = ClubOwnershipTransferCoordinator(
            snapshot: makeOwnershipSnapshot(
                club: makeTestClub(viewerMembership: viewer),
                memberships: [viewer, candidate]
            ),
            preview: { _, candidateID in
                self.makeOwnershipPreview(candidateID: candidateID)
            },
            commit: { _, _, _ in
                postCount += 1
                throw APIClientError.http(
                    status: 409,
                    code: APIErrorCode(rawValue: "MEMBERSHIP_ROLE_CONFLICT"),
                    message: "role changed"
                )
            },
            fullRefresh: {
                refreshCount += 1
                return snapshot
            },
            idProvider: { "mutation-action-removed" }
        )

        let didSelect = await coordinator.select(candidateID: candidate.id)
        XCTAssertTrue(didSelect)
        XCTAssertTrue(coordinator.requestConfirmation())
        let didConfirm = await coordinator.confirm()
        XCTAssertFalse(didConfirm)
        XCTAssertEqual(postCount, 1)
        XCTAssertEqual(refreshCount, 1)
        XCTAssertEqual(coordinator.state, .selecting)
        XCTAssertEqual(coordinator.retryTarget, .none)
        XCTAssertNil(coordinator.selectedCandidate)
        let didRetry = await coordinator.retry()
        XCTAssertFalse(didRetry)
        XCTAssertEqual(postCount, 1)

    }

    func testOwnershipTransferForbiddenDismissesWhenAuthoritativeViewerLosesOwnership() async {
        let viewer = makeOwnershipMembership(id: contractFixtureUUID(200), role: "owner")
        let candidate = makeOwnershipMembership(id: contractFixtureUUID(201))
        let initialClub = makeTestClub(viewerMembership: viewer)
        let refreshedViewer = makeOwnershipMembership(id: viewer.id, role: "member")
        let refreshedCandidate = makeOwnershipMembership(
            id: candidate.id,
            role: "owner",
            availableActions: [.leaveClub]
        )
        let authoritative = makeOwnershipSnapshot(
            club: makeTestClub(viewerMembership: refreshedViewer),
            memberships: [refreshedViewer, refreshedCandidate]
        )
        var postCount = 0
        var refreshCount = 0
        var dismissCount = 0
        let coordinator = ClubOwnershipTransferCoordinator(
            snapshot: makeOwnershipSnapshot(
                club: initialClub,
                memberships: [viewer, candidate]
            ),
            preview: { _, candidateID in
                self.makeOwnershipPreview(candidateID: candidateID)
            },
            commit: { _, _, _ in
                postCount += 1
                throw APIClientError.http(
                    status: 403,
                    code: APIErrorCode(rawValue: "FORBIDDEN"),
                    message: "forbidden"
                )
            },
            fullRefresh: {
                refreshCount += 1
                return authoritative
            },
            dismissFlow: {
                dismissCount += 1
            },
            idProvider: { "mutation-forbidden" }
        )

        let didSelectForbidden = await coordinator.select(candidateID: candidate.id)
        XCTAssertTrue(didSelectForbidden)
        XCTAssertTrue(coordinator.requestConfirmation())
        let didConfirmForbidden = await coordinator.confirm()
        XCTAssertFalse(didConfirmForbidden)
        XCTAssertEqual(postCount, 1)
        XCTAssertEqual(refreshCount, 1)
        XCTAssertEqual(dismissCount, 1)
        XCTAssertEqual(coordinator.state, .dismissed)
        XCTAssertNil(coordinator.selectedCandidate)
        let didRetryForbidden = await coordinator.retry()
        XCTAssertFalse(didRetryForbidden)
    }

    func testOwnershipTransferForbiddenWithAuthorityRemainingRequiresFreshPreview() async {
        let viewer = makeOwnershipMembership(id: contractFixtureUUID(202), role: "owner")
        let candidate = makeOwnershipMembership(id: contractFixtureUUID(203))
        let club = makeTestClub(viewerMembership: viewer)
        let removedCandidate = makeOwnershipMembership(
            id: candidate.id,
            availableActions: []
        )
        let authoritative = makeOwnershipSnapshot(
            club: club,
            memberships: [viewer, removedCandidate]
        )
        var dismissCount = 0
        var refreshCount = 0
        let coordinator = ClubOwnershipTransferCoordinator(
            snapshot: makeOwnershipSnapshot(
                club: club,
                memberships: [viewer, candidate]
            ),
            preview: { _, candidateID in
                self.makeOwnershipPreview(candidateID: candidateID)
            },
            commit: { _, _, _ in
                throw APIClientError.http(
                    status: 403,
                    code: APIErrorCode(rawValue: "FORBIDDEN"),
                    message: "forbidden"
                )
            },
            fullRefresh: {
                refreshCount += 1
                return authoritative
            },
            dismissFlow: {
                dismissCount += 1
            },
            idProvider: { "mutation-forbidden-owner" }
        )

        let didSelectForbiddenOwner = await coordinator.select(candidateID: candidate.id)
        XCTAssertTrue(didSelectForbiddenOwner)
        XCTAssertTrue(coordinator.requestConfirmation())
        let didConfirmForbiddenOwner = await coordinator.confirm()
        XCTAssertFalse(didConfirmForbiddenOwner)
        XCTAssertEqual(refreshCount, 1)
        XCTAssertEqual(dismissCount, 0)
        XCTAssertEqual(coordinator.state, .selecting)
        XCTAssertEqual(coordinator.retryTarget, .none)
        XCTAssertNil(coordinator.selectedCandidate)
    }

    func testOwnershipTransferIdempotencyKeyReusedStaysTerminalUntilAuthoritativeRefresh() async {
        let viewer = makeOwnershipMembership(id: contractFixtureUUID(204), role: "owner")
        let candidate = makeOwnershipMembership(id: contractFixtureUUID(205))
        let snapshot = makeOwnershipSnapshot(
            club: makeTestClub(viewerMembership: viewer),
            memberships: [viewer, candidate]
        )
        var postCount = 0
        var refreshCount = 0
        var idCount = 0
        let coordinator = ClubOwnershipTransferCoordinator(
            snapshot: snapshot,
            preview: { _, candidateID in
                self.makeOwnershipPreview(candidateID: candidateID)
            },
            commit: { _, _, _ in
                postCount += 1
                throw APIClientError.http(
                    status: 409,
                    code: APIErrorCode(rawValue: "IDEMPOTENCY_KEY_REUSED"),
                    message: "same key"
                )
            },
            fullRefresh: {
                refreshCount += 1
                return snapshot
            },
            idProvider: {
                idCount += 1
                return "mutation-reused"
            }
        )

        let didSelectIdempotency = await coordinator.select(candidateID: candidate.id)
        XCTAssertTrue(didSelectIdempotency)
        XCTAssertTrue(coordinator.requestConfirmation())
        let didConfirmIdempotency = await coordinator.confirm()
        XCTAssertFalse(didConfirmIdempotency)
        XCTAssertEqual(postCount, 1)
        XCTAssertEqual(refreshCount, 0)
        XCTAssertEqual(idCount, 1)
        XCTAssertEqual(coordinator.failure, .semantic(code: "IDEMPOTENCY_KEY_REUSED"))
        XCTAssertEqual(coordinator.retryTarget, .none)
        let didRetryIdempotency = await coordinator.retry()
        XCTAssertFalse(didRetryIdempotency)
        XCTAssertEqual(postCount, 1)
        XCTAssertEqual(idCount, 1)

        let repeatedSelection = await coordinator.select(candidateID: candidate.id)
        XCTAssertFalse(repeatedSelection)
        let didRefreshIdempotency = await coordinator.refresh()
        XCTAssertTrue(didRefreshIdempotency)
        XCTAssertEqual(refreshCount, 1)

        let selectedAfterRefresh = await coordinator.select(candidateID: candidate.id)
        XCTAssertTrue(selectedAfterRefresh)
        XCTAssertTrue(coordinator.requestConfirmation())
        let didConfirmAfterRefresh = await coordinator.confirm()
        XCTAssertFalse(didConfirmAfterRefresh)
        XCTAssertEqual(postCount, 2)
        XCTAssertEqual(idCount, 2)
    }

    func testOwnershipTransferSemanticRecoveryRefreshFailureRetriesOnlyGET() async {
        let viewer = makeOwnershipMembership(id: contractFixtureUUID(206), role: "owner")
        let candidate = makeOwnershipMembership(id: contractFixtureUUID(207))
        let snapshot = makeOwnershipSnapshot(
            club: makeTestClub(viewerMembership: viewer),
            memberships: [viewer, candidate]
        )
        var postCount = 0
        var refreshCount = 0
        let coordinator = ClubOwnershipTransferCoordinator(
            snapshot: snapshot,
            preview: { _, candidateID in
                self.makeOwnershipPreview(candidateID: candidateID)
            },
            commit: { _, _, _ in
                postCount += 1
                throw APIClientError.http(
                    status: 422,
                    code: APIErrorCode(rawValue: "USER_CLUB_LIMIT_REACHED"),
                    message: "limit"
                )
            },
            fullRefresh: {
                refreshCount += 1
                if refreshCount == 1 { throw URLError(.timedOut) }
                return snapshot
            },
            idProvider: { "mutation-recovery" }
        )

        let didSelectRecovery = await coordinator.select(candidateID: candidate.id)
        XCTAssertTrue(didSelectRecovery)
        XCTAssertTrue(coordinator.requestConfirmation())
        let didConfirmRecovery = await coordinator.confirm()
        XCTAssertFalse(didConfirmRecovery)
        XCTAssertEqual(postCount, 1)
        XCTAssertEqual(refreshCount, 1)
        XCTAssertEqual(coordinator.retryTarget, .fullRefresh)

        let didRetryRecovery = await coordinator.retry()
        XCTAssertFalse(didRetryRecovery)
        XCTAssertEqual(postCount, 1)
        XCTAssertEqual(refreshCount, 2)
        XCTAssertEqual(coordinator.retryTarget, .freshPreview)
    }

    func testOwnershipTransferCapabilityRendersTransferOnlyMenuFromServerCandidates() {
        let viewer = makeOwnershipMembership(id: contractFixtureUUID(300), role: "owner")
        let target = makeOwnershipMembership(
            id: contractFixtureUUID(301),
            role: "admin",
            state: "blocked",
            availableActions: [.transferOwnership]
        )
        let club = makeTestClub(viewerMembership: viewer, availableActions: [])

        let capability = ClubDetailSurfaceCapabilities.resolve(
            club: club,
            memberships: [viewer, target]
        )

        XCTAssertTrue(capability.canTransferOwnership)
        XCTAssertTrue(capability.hasRenderableMenuAction)

        let refreshing = ClubDetailSurfaceCapabilities.resolve(
            club: club,
            memberships: [viewer, target],
            isRefreshing: true
        )
        XCTAssertTrue(refreshing.canTransferOwnership)
        XCTAssertTrue(refreshing.hasRenderableMenuAction)
        XCTAssertTrue(refreshing.isRefreshing)
        XCTAssertTrue(refreshing.canManageInvitations)
        XCTAssertFalse(refreshing.allowsMutation(true))
        XCTAssertTrue(capability.allowsMutation(true))
    }

    func testOwnershipTransferCapabilityFailsClosedForNonOwnerOrMissingTarget() {
        let memberViewer = makeOwnershipMembership(id: contractFixtureUUID(302), role: "member")
        let target = makeOwnershipMembership(id: contractFixtureUUID(303))
        let nonOwner = ClubDetailSurfaceCapabilities.resolve(
            club: makeTestClub(viewerMembership: memberViewer),
            memberships: [memberViewer, target]
        )
        XCTAssertFalse(nonOwner.canTransferOwnership)
        XCTAssertFalse(nonOwner.hasRenderableMenuAction)

        let owner = makeOwnershipMembership(id: contractFixtureUUID(304), role: "owner")
        let noTarget = ClubDetailSurfaceCapabilities.resolve(
            club: makeTestClub(viewerMembership: owner),
            memberships: [owner]
        )
        XCTAssertFalse(noTarget.canTransferOwnership)
    }

    func testOwnershipTransferAuthoritativeRefreshDisablesSelectionAndDismissal() async {
        let viewer = makeOwnershipMembership(id: contractFixtureUUID(305), role: "owner")
        let target = makeOwnershipMembership(id: contractFixtureUUID(306))
        let snapshot = makeOwnershipSnapshot(
            club: makeTestClub(viewerMembership: viewer),
            memberships: [viewer, target]
        )
        let getStarted = expectation(description: "authoritative GET started")
        let releaseGET = expectation(description: "authoritative GET released")
        let coordinator = ClubOwnershipTransferCoordinator(
            snapshot: snapshot,
            preview: { _, candidateID in
                self.makeOwnershipPreview(candidateID: candidateID)
            },
            fullRefresh: {
                getStarted.fulfill()
                await self.fulfillment(of: [releaseGET], timeout: 1)
                return snapshot
            }
        )

        let refreshTask = Task { await coordinator.refresh() }
        await fulfillment(of: [getStarted], timeout: 1)
        XCTAssertFalse(coordinator.canSelectCandidates)
        XCTAssertFalse(coordinator.canDismiss)
        let selectedDuringRefresh = await coordinator.select(candidateID: target.id)
        XCTAssertFalse(selectedDuringRefresh)
        XCTAssertFalse(coordinator.dismiss())

        releaseGET.fulfill()
        let didRefresh = await refreshTask.value
        XCTAssertTrue(didRefresh)
        XCTAssertTrue(coordinator.canSelectCandidates)
        XCTAssertTrue(coordinator.canDismiss)
    }

    func testOwnershipTransferCopyMapsEnglishPortugueseReasonsAndPolicyNumbers() {
        let english = BookclubCopy(language: .englishUS)
        let portuguese = BookclubCopy(language: .portugueseBR)

        let englishPolicy = english.clubTransferPolicy(current: 2, after: 3, max: 5)
        let portuguesePolicy = portuguese.clubTransferPolicy(current: 2, after: 3, max: 5)
        XCTAssertTrue(englishPolicy.contains("2"))
        XCTAssertTrue(englishPolicy.contains("3"))
        XCTAssertTrue(englishPolicy.contains("5"))
        XCTAssertTrue(portuguesePolicy.contains("2"))
        XCTAssertTrue(portuguesePolicy.contains("3"))
        XCTAssertTrue(portuguesePolicy.contains("5"))
        XCTAssertNotEqual(englishPolicy, portuguesePolicy)

        XCTAssertNotEqual(
            english.clubTransferRejection(.membershipNotFound),
            portuguese.clubTransferRejection(.membershipNotFound)
        )
        XCTAssertFalse(english.clubTransferRejection(.unknown("NEW_REASON")).isEmpty)
        XCTAssertFalse(english.clubTransferFailure(.semantic(code: "NEW_REASON")).isEmpty)
        XCTAssertEqual(english.clubTransferRole("admin"), "Admin")
        XCTAssertEqual(portuguese.clubTransferState("blocked"), "Bloqueado")

        let englishConsequences = english.clubTransferConfirmationConsequences(
            clubName: "Thursday readers",
            candidateName: "Alex"
        )
        let portugueseConsequences = portuguese.clubTransferConfirmationConsequences(
            clubName: "Leitores de quinta",
            candidateName: "Alex"
        )
        XCTAssertEqual(englishConsequences.count, 4)
        XCTAssertTrue(englishConsequences[0].contains("Alex"))
        XCTAssertTrue(englishConsequences[0].contains("owner"))
        XCTAssertTrue(englishConsequences[1].contains("admin"))
        XCTAssertTrue(englishConsequences[2].contains("Only the new owner"))
        XCTAssertTrue(englishConsequences[3].contains("leave this club"))
        XCTAssertEqual(portugueseConsequences.count, 4)
        XCTAssertTrue(portugueseConsequences[2].contains("nova pessoa proprietária"))
        XCTAssertTrue(portugueseConsequences[3].contains("sair deste clube"))
    }

    func testOwnershipTransferPresentationMapsSemanticStateAndRetryLabels() {
        let copy = BookclubCopy(language: .englishUS)
        let labels = [
            copy.clubTransferFailure(.connectivity),
            copy.clubTransferFailure(.refresh),
            copy.clubTransferFailure(.semantic(code: "UNKNOWN")),
            copy.clubTransferRejection(nil),
            copy.clubTransferRejection(.userClubLimitReached)
        ]

        XCTAssertEqual(labels.count, 5)
        XCTAssertTrue(labels.allSatisfy { !$0.isEmpty })
        XCTAssertNotEqual(
            OwnershipTransferRetryTarget.mutation,
            OwnershipTransferRetryTarget.fullRefresh
        )
        XCTAssertNotEqual(
            OwnershipTransferRetryTarget.freshPreview,
            OwnershipTransferRetryTarget.none
        )
    }

    func testUnverifiedSignInUsesDedicatedFlowOnlyForTheDecodedCode() async throws {
        let tokenStore = InMemoryTokenStore()
        let service = try makeAuthService(tokenStore: tokenStore)
        MockURLProtocol.requestHandler = { request in
            XCTAssertEqual(request.httpMethod, "POST")
            XCTAssertEqual(request.url?.path, "/v1/auth/sign-in")
            XCTAssertNil(request.value(forHTTPHeaderField: "Authorization"))
            return (
                try Self.emptyResponse(for: request, status: 403),
                Data(#"{"code":"EMAIL_NOT_VERIFIED","message":"Please verify your email."}"#.utf8)
            )
        }
        defer { MockURLProtocol.requestHandler = nil }

        let model = AccountViewModel(authService: service)
        model.email = " Reader@Example.COM "
        model.password = "secret-password"

        let route = await model.signIn()

        XCTAssertEqual(route, .emailNotVerified)
        XCTAssertEqual(model.email, "reader@example.com")
        XCTAssertEqual(model.password, "")
        XCTAssertNil(try tokenStore.read())
        XCTAssertFalse(service.isAuthenticated)
        let copy = BookclubCopy(language: .portugueseBR)
        XCTAssertEqual(copy.emailNotVerifiedTitle, "Verifique seu e-mail")
        XCTAssertEqual(
            copy.emailNotVerifiedBody,
            "Você precisa verificar seu e-mail para acessar. Confira a mensagem enviada no cadastro ou solicite um novo link."
        )
        XCTAssertEqual(copy.resendVerificationAction, "Reenviar e-mail")
    }

    func testInvalidCredentialsAndOtherForbiddenSignInRemainOrdinaryFailures() async throws {
        for (status, code) in [(401, "INVALID_EMAIL_OR_PASSWORD"), (403, "FORBIDDEN")] {
            let tokenStore = InMemoryTokenStore()
            let service = try makeAuthService(tokenStore: tokenStore)
            MockURLProtocol.requestHandler = { request in
                (
                    try Self.emptyResponse(for: request, status: status),
                    Data("{\"code\":\"\(code)\",\"message\":\"Server wording is not product copy.\"}".utf8)
                )
            }
            defer { MockURLProtocol.requestHandler = nil }

            let model = AccountViewModel(authService: service)
            model.email = "reader@example.com"
            model.password = "secret-password"

            let route = await model.signIn()

            XCTAssertNil(route)
            XCTAssertFalse(model.validationMessage?.isEmpty ?? true)
            XCTAssertEqual(model.password, "secret-password")
            XCTAssertNil(try tokenStore.read())
            if status == 401 {
                XCTAssertEqual(
                    model.validationMessage,
                    BookclubCopy(language: .englishUS).invalidCredentials
                )
            }
        }
    }

    func testSignupAcceptedRetainsNormalizedEmailClearsPasswordsAndShowsNeutralCopy() async throws {
        let tokenStore = InMemoryTokenStore()
        let service = try makeAuthService(tokenStore: tokenStore)
        MockURLProtocol.requestHandler = { request in
            XCTAssertEqual(request.url?.path, "/v1/auth/sign-up")
            let body = try XCTUnwrap(MockURLProtocol.bodyData(for: request))
            let json = try XCTUnwrap(JSONSerialization.jsonObject(with: body) as? [String: String])
            XCTAssertEqual(json["email"], "reader@example.com")
            return (try Self.emptyResponse(for: request, status: 202), Data())
        }
        defer { MockURLProtocol.requestHandler = nil }

        let model = AccountViewModel(authService: service)
        model.name = "Reader"
        model.email = " Reader@Example.COM "
        model.password = "secret-password"
        model.confirmPassword = "secret-password"

        let signupAccepted = await model.createAccount()
        XCTAssertTrue(signupAccepted)
        XCTAssertEqual(model.email, "reader@example.com")
        XCTAssertEqual(model.password, "")
        XCTAssertEqual(model.confirmPassword, "")
        XCTAssertNil(try tokenStore.read())
        XCTAssertEqual(
            BookclubCopy(language: .portugueseBR).signupPasswordSetupMessage(model.email),
            "Enviamos instruções para reader@example.com. Abra a mensagem para concluir seu cadastro."
        )
    }

    func testVerificationResendUsesPreservedEmailAndAcceptedCopy() async throws {
        let service = try makeAuthService()
        MockURLProtocol.requestHandler = { request in
            XCTAssertEqual(request.httpMethod, "POST")
            XCTAssertEqual(request.url?.path, "/v1/auth/email-verification/resend")
            XCTAssertNil(request.value(forHTTPHeaderField: "Authorization"))
            let body = try XCTUnwrap(MockURLProtocol.bodyData(for: request))
            let json = try XCTUnwrap(JSONSerialization.jsonObject(with: body) as? [String: String])
            XCTAssertEqual(json["email"], "reader@example.com")
            return (try Self.emptyResponse(for: request, status: 202), Data())
        }
        defer { MockURLProtocol.requestHandler = nil }

        let model = AccountViewModel(authService: service)
        model.email = " Reader@Example.COM "

        let resendAccepted = await model.resendEmailVerification(language: .portugueseBR)
        XCTAssertTrue(resendAccepted)
        XCTAssertEqual(model.infoMessage, "Solicitação enviada. Confira sua caixa de entrada e a pasta de spam.")
        XCTAssertEqual(model.resendCooldownSeconds, 60)
    }

    func testVerificationResendHonorsRetryAfter() async throws {
        let service = try makeAuthService()
        MockURLProtocol.requestHandler = { request in
            (
                try XCTUnwrap(HTTPURLResponse(
                    url: try XCTUnwrap(request.url), statusCode: 429,
                    httpVersion: nil, headerFields: ["Retry-After": "17"]
                )),
                Data(#"{"code":"TOO_MANY_REQUESTS","message":"Try later."}"#.utf8)
            )
        }
        defer { MockURLProtocol.requestHandler = nil }

        let model = AccountViewModel(authService: service)
        model.email = "reader@example.com"

        let resendAccepted = await model.resendEmailVerification()
        XCTAssertFalse(resendAccepted)
        XCTAssertEqual(model.resendCooldownSeconds, 17)
        XCTAssertEqual(model.validationMessage, BookclubCopy(language: .englishUS).apiErrorTooManyRequests)
    }

    func testSignupAndResendRequireTheContract202Status() async throws {
        let service = try makeAuthService()
        MockURLProtocol.requestHandler = { request in
            (try Self.emptyResponse(for: request, status: 204), Data())
        }
        defer { MockURLProtocol.requestHandler = nil }

        do {
            try await service.signUp(
                name: "Reader",
                email: "reader@example.com",
                password: "secret123",
                confirmPassword: "secret123"
            )
            XCTFail("sign-up must reject a non-202 success status")
        } catch APIClientError.invalidResponse {
            // The operation-specific 202 contract remains enforced.
        }

        do {
            _ = try await service.resendEmailVerification(email: "reader@example.com")
            XCTFail("resend must reject a non-202 success status")
        } catch APIClientError.invalidResponse {
            // The operation-specific 202 contract remains enforced.
        }
    }

    // MARK: Reactions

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

    func testFirstReactionToastIsLocalized() {
        XCTAssertEqual(BookclubCopy(language: .englishUS).reactionsFirstSaved, "First reaction posted 🎉")
        XCTAssertEqual(BookclubCopy(language: .portugueseBR).reactionsFirstSaved, "Primeira reação publicada 🎉")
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

    func testReactionClubBookGateRequiresMatchingCatalogueEdition() {
        let clubBook = makeTestClubBook(state: "available")

        func personalBook(id: String, source: String = "GOOGLE_BOOKS", externalID: String?) -> APIBook {
            APIBook(
                id: id,
                source: source,
                externalId: externalID,
                title: "A club book",
                subtitle: nil,
                description: nil,
                authors: ["An author"],
                pageCount: 100,
                publisher: "Publisher",
                publishedDate: nil,
                mainCategory: nil,
                categories: [],
                coverImageUrl: nil,
                language: "en",
                averageRating: nil,
                ratingsCount: nil
            )
        }

        XCTAssertTrue(
            reactionClubBookMatchesPersonalEdition(
                clubBook,
                personalBook: personalBook(id: clubBook.book.id, externalID: clubBook.book.externalId)
            )
        )
        XCTAssertTrue(
            reactionClubBookMatchesPersonalEdition(
                clubBook,
                personalBook: personalBook(id: "personal-edition", externalID: clubBook.book.externalId)
            )
        )
        XCTAssertFalse(
            reactionClubBookMatchesPersonalEdition(
                clubBook,
                personalBook: personalBook(id: "other-edition", externalID: "other-external-id")
            )
        )
        XCTAssertFalse(
            reactionClubBookMatchesPersonalEdition(
                clubBook,
                personalBook: personalBook(id: clubBook.book.id, source: "open_library", externalID: clubBook.book.externalId)
            )
        )
        XCTAssertTrue(reactionClubBookMatchesPersonalEdition(clubBook, personalBook: nil))
    }

    func testCreateReactionEncodesContractFieldsAndWholeBookCanOmitRecord() async throws {
        let authService = try makeAuthService()
        let service = UserBookService(client: authService.apiClient)
        var requestPayload: [String: Any]?
        MockURLProtocol.requestHandler = { request in
            requestPayload = try JSONSerialization.jsonObject(
                with: XCTUnwrap(MockURLProtocol.bodyData(for: request))
            ) as? [String: Any]
            return (
                try Self.emptyResponse(for: request, status: 200),
                Data(#"{"annotationId":"reaction-1","ownerUserBookId":"book-1","readingRecordId":null,"text":"A warm moment","reaction":"moved","visibility":"private","clubBookIds":[],"page":null,"totalPagesSnapshot":null,"createdAt":"2026-09-01T00:00:00Z","updatedAt":"2026-09-01T00:00:00Z"}"#.utf8)
            )
        }
        defer { MockURLProtocol.requestHandler = nil }

        _ = try await service.createReaction(
            userBookId: "book-1",
            reaction: "moved",
            commentary: "  A warm moment  ",
            mutationID: "00000000-0000-0000-0000-000000000001"
        )

        let payload = try XCTUnwrap(requestPayload)
        XCTAssertEqual(payload["text"] as? String, "A warm moment")
        XCTAssertEqual(payload["reaction"] as? String, "moved")
        XCTAssertEqual(payload["visibility"] as? String, "private")
        XCTAssertEqual(payload["clubBookIds"] as? [String], [])
        XCTAssertNil(payload["page"])
        XCTAssertNil(payload["readingRecordId"])
        XCTAssertEqual(payload["clientMutationId"] as? String, "00000000-0000-0000-0000-000000000001")
    }

    func testCreateReactionRejectsEmptyOrOversizedCommentaryBeforeTransport() async throws {
        let authService = try makeAuthService()
        let service = UserBookService(client: authService.apiClient)
        var requestCount = 0
        MockURLProtocol.requestHandler = { _ in
            requestCount += 1
            throw URLError(.cannotConnectToHost)
        }
        defer { MockURLProtocol.requestHandler = nil }

        do {
            _ = try await service.createReaction(
                userBookId: "book-1",
                reaction: "moved",
                commentary: String(repeating: "x", count: 2_001),
                mutationID: "00000000-0000-0000-0000-000000000002"
            )
            XCTFail("Expected oversized commentary to fail validation")
        } catch UserBookAnnotationServiceError.invalidContent { }

        XCTAssertEqual(requestCount, 0)

        do {
            _ = try await service.createReaction(
                userBookId: "book-1",
                reaction: "moved",
                commentary: String(repeating: "👩‍👩‍👧‍👦", count: 300),
                mutationID: "00000000-0000-0000-0000-000000000003"
            )
            XCTFail("Expected scalar-count oversized commentary to fail validation")
        } catch UserBookAnnotationServiceError.invalidContent { }

        XCTAssertEqual(requestCount, 0)
    }

    func testAnnotationPatchOmitsUnchangedFieldsAndEncodesNullClears() async throws {
        let authService = try makeAuthService()
        let service = UserBookService(client: authService.apiClient)
        var requestCount = 0
        MockURLProtocol.requestHandler = { request in
            XCTAssertEqual(request.httpMethod, "PATCH")
            requestCount += 1
            let body = try XCTUnwrap(MockURLProtocol.bodyData(for: request))
            let payload = try XCTUnwrap(JSONSerialization.jsonObject(with: body) as? [String: Any])
            if requestCount == 1 {
                XCTAssertNil(payload["text"])
                XCTAssertTrue(payload.keys.contains("reaction"))
                XCTAssertTrue(payload["reaction"] is NSNull)
            } else {
                XCTAssertEqual(payload["text"] as? String, "Keep this commentary")
                XCTAssertNil(payload["reaction"])
            }
            return (
                try Self.emptyResponse(for: request, status: 200),
                Data(#"{"annotationId":"annotation-1","ownerUserBookId":"book-1","readingRecordId":null,"text":"Keep this commentary","reaction":null,"visibility":"private","clubBookIds":[],"page":0,"totalPagesSnapshot":100,"createdAt":"2026-09-01T00:00:00Z","updatedAt":"2026-09-01T00:00:00Z"}"#.utf8)
            )
        }
        defer { MockURLProtocol.requestHandler = nil }

        _ = try await service.updateAnnotation(
            userBookId: "book-1",
            annotationID: "annotation-1",
            reaction: .null,
            mutationID: "clear-reaction"
        )
        _ = try await service.updateAnnotation(
            userBookId: "book-1",
            annotationID: "annotation-1",
            text: .value("Keep this commentary"),
            mutationID: "text-only"
        )
        XCTAssertEqual(requestCount, 2)
    }

    func testReactionAudienceMutationReusesOnlyAmbiguousMutationIDs() async throws {
        let authService = try makeAuthService(tokenStore: InMemoryTokenStore())
        var entry = makeLibraryEntry(id: "reaction-book", status: .reading)
        entry.userBook.annotations = [
            makeReactionAnnotation(
                id: "reaction-1",
                reaction: "moved",
                page: 4,
                createdAt: "2026-09-01T00:00:00Z",
                text: "Keep this commentary"
            )
        ]
        let store = LibraryStore(
            service: UserBookService(client: authService.apiClient),
            books: [entry]
        )
        let responseBody = Data(#"{"annotationId":"reaction-1","ownerUserBookId":"reaction-book","readingRecordId":null,"text":"Keep this commentary","reaction":"moved","visibility":"all_clubs","clubBookIds":[],"page":4,"totalPagesSnapshot":100,"createdAt":"2026-09-01T00:00:00Z","updatedAt":"2026-09-01T00:00:00Z"}"#.utf8)
        var mutationIDs: [String] = []
        MockURLProtocol.requestHandler = { request in
            let body = try XCTUnwrap(MockURLProtocol.bodyData(for: request))
            let payload = try XCTUnwrap(JSONSerialization.jsonObject(with: body) as? [String: Any])
            mutationIDs.append(try XCTUnwrap(payload["clientMutationId"] as? String))
            if mutationIDs.count == 1 {
                throw URLError(.timedOut)
            }
            return (try Self.emptyResponse(for: request, status: 200), responseBody)
        }
        defer { MockURLProtocol.requestHandler = nil }

        do {
            _ = try await store.updateNoteAudience(.allClubs, annotationID: "reaction-1", for: entry.id)
            XCTFail("Expected the response-less transport failure")
        } catch { }
        _ = try await store.updateNoteAudience(.allClubs, annotationID: "reaction-1", for: entry.id)
        XCTAssertEqual(mutationIDs.count, 2)
        XCTAssertEqual(mutationIDs[0], mutationIDs[1])

        mutationIDs.removeAll()
        MockURLProtocol.requestHandler = { request in
            let body = try XCTUnwrap(MockURLProtocol.bodyData(for: request))
            let payload = try XCTUnwrap(JSONSerialization.jsonObject(with: body) as? [String: Any])
            mutationIDs.append(try XCTUnwrap(payload["clientMutationId"] as? String))
            if mutationIDs.count == 1 {
                return (
                    try Self.emptyResponse(for: request, status: 422),
                    Data(#"{"code":"INVALID_BODY","message":"Rejected"}"#.utf8)
                )
            }
            return (
                try Self.emptyResponse(for: request, status: 200),
                Data(#"{"annotationId":"reaction-1","ownerUserBookId":"reaction-book","readingRecordId":null,"text":"Keep this commentary","reaction":"moved","visibility":"private","clubBookIds":[],"page":4,"totalPagesSnapshot":100,"createdAt":"2026-09-01T00:00:00Z","updatedAt":"2026-09-01T00:00:00Z"}"#.utf8)
            )
        }
        do {
            _ = try await store.updateNoteAudience(.private, annotationID: "reaction-1", for: entry.id)
            XCTFail("Expected the deterministic validation failure")
        } catch { }
        _ = try await store.updateNoteAudience(.private, annotationID: "reaction-1", for: entry.id)
        XCTAssertEqual(mutationIDs.count, 2)
        XCTAssertNotEqual(mutationIDs[0], mutationIDs[1])
    }

    private func makeAuthService(
        tokenStore: any AuthTokenStore = InMemoryTokenStore()
    ) throws -> AuthService {
        let configuration = try AppConfiguration(infoDictionary: [
            "API_BASE_URL": "https://bookclub-api-staging.vercel.app",
            "APP_LINK_BASE_URL": "https://bookclub-api-staging.vercel.app"
        ])
        let sessionConfiguration = URLSessionConfiguration.ephemeral
        sessionConfiguration.protocolClasses = [MockURLProtocol.self]

        return AuthService(
            configuration: configuration,
            session: URLSession(configuration: sessionConfiguration),
            tokenStore: tokenStore
        )
    }

    private static func emptyResponse(
        for request: URLRequest,
        status: Int
    ) throws -> HTTPURLResponse {
        try XCTUnwrap(HTTPURLResponse(
            url: try XCTUnwrap(request.url),
            statusCode: status,
            httpVersion: nil,
            headerFields: nil
        ))
    }

    private func makeSharedReadingRound(
        id: String = contractFixtureUUID(10),
        clubID: String = contractFixtureUUID(1),
        bookID: String = contractFixtureUUID(2),
        state: SharedReadingRoundState = .active,
        startsAt: String = "2026-09-01T18:00:00Z",
        readings: [APIClubReading] = []
    ) -> APISharedReadingRound {
        APISharedReadingRound(
            id: id,
            clubId: clubID,
            clubBookId: bookID,
            state: state,
            startsAt: startsAt,
            deadlineAt: "2026-10-01T18:00:00Z",
            durationDays: 30,
            lateJoinPolicySnapshot: "join_current",
            startedAt: state == .active ? startsAt : nil,
            finalizedAt: nil,
            readings: readings
        )
    }

    private func makeSharedReadingPoll(
        id: String = contractFixtureUUID(20),
        clubID: String = contractFixtureUUID(1),
        firstBookID: String = contractFixtureUUID(2),
        secondBookID: String = contractFixtureUUID(3)
    ) -> APISharedReadingPoll {
        APISharedReadingPoll(
            id: id,
            clubId: clubID,
            state: .open,
            selectedClubBookId: nil,
            options: [
                APISharedReadingPollOption(clubBookId: firstBookID, voteCount: 1),
                APISharedReadingPollOption(clubBookId: secondBookID, voteCount: 0)
            ],
            totalVotes: 1,
            viewerVoteClubBookId: firstBookID,
            createdAt: "2026-09-01T18:00:00Z",
            closedAt: nil
        )
    }

    private func makeTestClub(
        id: String = contractFixtureUUID(1),
        state: ClubState = .open,
        viewerMembership: APIClubMembership? = nil,
        availableActions: [ClubAction] = []
    ) -> APIClub {
        APIClub(
            id: id,
            name: "Thursday readers",
            description: nil,
            image: nil,
            state: state,
            closedAt: nil,
            createdAt: nil,
            updatedAt: nil,
            viewerMembership: viewerMembership,
            availableActions: availableActions
        )
    }

    private func makeLifecycleTestClub(
        id: String = contractFixtureUUID(1),
        state: ClubState = .open,
        viewerMembership: APIClubMembership? = nil,
        availableActions: [ClubAction] = []
    ) -> APIClub {
        makeTestClub(
            id: id,
            state: state,
            viewerMembership: viewerMembership ?? makeTestMembership(role: "owner"),
            availableActions: availableActions
        )
    }

    private func makeTestMembership(
        id: String = contractFixtureUUID(3),
        role: String,
        state: String = "active",
        availableActions: [MembershipAction]? = nil
    ) -> APIClubMembership {
        APIClubMembership(
            id: id,
            role: role,
            state: state,
            joinedAt: nil,
            blockedAt: nil,
            createdAt: "2026-08-24T00:00:00Z",
            updatedAt: "2026-08-24T00:00:00Z",
            user: nil,
            availableActions: availableActions
        )
    }

    private static func clubBookJSON(id: String, clubID: String) -> Data {
        Data(#"{"id":"\#(id)","clubId":"\#(clubID)","state":"available","registeredAt":"2026-08-24T00:00:00Z","archivedAt":null,"createdAt":"2026-08-24T00:00:00Z","updatedAt":"2026-08-24T00:00:00Z","book":{"id":"\#(id)","source":"google_books","externalId":"external-\#(id)","title":"A club book","subtitle":null,"description":null,"authors":["An author"],"pageCount":100,"publisher":"Publisher","publishedDate":null,"mainCategory":null,"categories":[],"isbn10":null,"isbn13":null,"coverImageUrl":null,"language":"en","averageRating":null,"ratingsCount":null,"createdAt":"2026-08-24T00:00:00Z","updatedAt":"2026-08-24T00:00:00Z"}}"#.utf8)
    }

    private func makeTestClubBook(
        id: String = contractFixtureUUID(20),
        state: String
    ) -> APIClubBook {
        APIClubBook(
            id: id,
            clubId: contractFixtureUUID(1),
            state: state,
            registeredAt: "2026-08-24T00:00:00Z",
            archivedAt: state == "archived" ? "2026-08-24T01:00:00Z" : nil,
            createdAt: "2026-08-24T00:00:00Z",
            updatedAt: "2026-08-24T00:00:00Z",
            book: APIBook(
                id: id,
                source: "google_books",
                externalId: "external-\(id)",
                title: "A club book",
                subtitle: nil,
                description: nil,
                authors: ["An author"],
                pageCount: 100,
                publisher: "Publisher",
                publishedDate: nil,
                mainCategory: nil,
                categories: [],
                coverImageUrl: nil,
                language: "en",
                averageRating: nil,
                ratingsCount: nil
            )
        )
    }

    private func makeClubReading(
        id: String = contractFixtureUUID(10),
        membershipID: String = contractFixtureUUID(3),
        bookID: String = contractFixtureUUID(20),
        outcome: String?,
        startedAt: String = "2026-08-24T00:00:00Z",
        lifecycle: String? = nil
    ) -> APIClubReading {
        APIClubReading(
            id: id,
            clubMembershipId: membershipID,
            clubBookId: bookID,
            trackedPages: 24,
            outcome: outcome,
            startedAt: startedAt,
            resolvedAt: outcome == nil ? nil : "2026-08-24T01:00:00Z",
            lifecycle: lifecycle
        )
    }

    private func makeOwnershipMembership(
        id: String,
        role: String = "member",
        state: String = "active",
        availableActions: [MembershipAction]? = [.transferOwnership]
    ) -> APIClubMembership {
        APIClubMembership(
            id: id,
            role: role,
            state: state,
            joinedAt: "2026-08-24T00:00:00Z",
            blockedAt: nil,
            createdAt: "2026-08-24T00:00:00Z",
            updatedAt: "2026-08-24T00:00:00Z",
            user: APIClubUser(id: "user-\(id)", name: "Reader \(id)", image: nil),
            availableActions: availableActions
        )
    }

    private func makeOwnershipSnapshot(
        club: APIClub,
        memberships: [APIClubMembership]
    ) -> ClubSnapshot {
        ClubSnapshot(
            club: club,
            memberships: memberships,
            membershipPolicy: nil,
            books: [],
            readings: []
        )
    }

    private func makeOwnershipPreview(
        candidateID: String,
        eligible: Bool = true,
        rejectionReason: OwnershipTransferRejectionReason? = nil
    ) -> OwnershipTransferPreview {
        OwnershipTransferPreview(
            candidateMembershipID: candidateID,
            eligible: eligible,
            rejectionReason: rejectionReason,
            policy: OwnershipTransferPolicy(
                maxOpenOwnedClubs: 3,
                openOwnedClubs: 1,
                openOwnedClubsAfterTransfer: 0
            )
        )
    }

    private func jsonData(_ object: [String: Any]) throws -> Data {
        try JSONSerialization.data(withJSONObject: object, options: [])
    }

    private func waitForAcceptanceToSettle(_ coordinator: AppLinkCoordinator) async {
        let clock = ContinuousClock()
        let deadline = clock.now.advanced(by: .seconds(2))
        while clock.now < deadline {
            if coordinator.activeAcceptCount == 0 { return }
            try? await Task.sleep(for: .milliseconds(10))
        }
        if coordinator.activeAcceptCount == 0 { return }
        XCTFail("Invitation acceptance did not settle")
    }

    func testBadgesDecodeUnknownFamilyAndPreserveNullableServerFields() throws {
        let data = Data(
            #"{"items":[{"id":"server_future","family":"future_family","title":"Future","description":"From the server","threshold":null,"earnedAt":null,"seenAt":null}],"families":[{"family":"future_family","current":null,"nextThreshold":null,"nextBadgeId":null}]}"#.utf8
        )

        let response = try JSONDecoder().decode(BadgesResponse.self, from: data)

        XCTAssertEqual(response.items.first?.family, .unknown("future_family"))
        XCTAssertNil(response.items.first?.threshold)
        XCTAssertNil(response.items.first?.earnedAt)
        XCTAssertNil(response.items.first?.seenAt)
        XCTAssertEqual(response.families.first?.family, .unknown("future_family"))
    }

    func testBadgesLocalizeSpecialFamilyAliases() {
        let portuguese = BookclubCopy(language: .portugueseBR)
        let english = BookclubCopy(language: .englishUS)

        XCTAssertEqual(portuguese.badgeFamilyTitle(.firstEvents), "Primeiras conquistas")
        XCTAssertEqual(english.badgeFamilyTitle(.firstEvents), "First milestones")
        XCTAssertEqual(english.badgeFamilyTitle(.specials), "Specials")
        XCTAssertEqual(BadgeFamily(rawValue: "SPECIAL"), .specials)
        XCTAssertEqual(portuguese.badgeFamilyTitle(.unknown("SPECIAL")), "Especiais")
        XCTAssertEqual(portuguese.badgeFamilyTitle(.unknown("specials")), "Especiais")
        XCTAssertEqual(english.badgeFamilyTitle(.unknown("special")), "Specials")
    }

    func testBadgesDecodeSeenAtAndSeenReceipt() throws {
        let data = Data(
            #"{"items":[{"id":"earned","family":"first_events","title":"Earned","description":"Done","threshold":null,"earnedAt":"2026-09-01T00:00:00Z","seenAt":"2026-09-02T00:00:00Z"}],"families":[]}"#.utf8
        )
        let response = try JSONDecoder().decode(BadgesResponse.self, from: data)
        XCTAssertEqual(response.items.first?.seenAt, "2026-09-02T00:00:00Z")

        let receipt = try JSONDecoder().decode(
            BadgeSeenReceipt.self,
            from: Data(#"{"id":"earned","seenAt":"2026-09-02T00:00:00Z"}"#.utf8)
        )
        XCTAssertEqual(receipt.id, "earned")
        XCTAssertEqual(receipt.seenAt, "2026-09-02T00:00:00Z")

        let missingSeenAt = Data(
            #"{"items":[{"id":"earned","family":"first_events","title":"Earned","description":"Done","threshold":null,"earnedAt":null}],"families":[]}"#.utf8
        )
        XCTAssertThrowsError(try JSONDecoder().decode(BadgesResponse.self, from: missingSeenAt))
    }

    func testBadgesEarnedOrderUsesAwardDateThenCatalogueOrderAndGroupsByCanonicalOrder() async {
        let response = BadgesResponse(
            items: [
                makeBadge(id: "older", family: .libraryMilestones, earnedAt: "2026-08-01T00:00:00Z"),
                makeBadge(id: "newer", family: .firstEvents, earnedAt: "2026-08-03T00:00:00Z"),
                makeBadge(id: "same-date-first", family: .firstEvents, earnedAt: "2026-08-02T00:00:00Z"),
                makeBadge(id: "same-date-second", family: .duration, earnedAt: "2026-08-02T00:00:00Z"),
                makeBadge(id: "locked", family: .duration)
            ],
            families: []
        )
        let service = StubBadgesService(result: .success(response))
        let store = BadgesStore(service: service)

        XCTAssertTrue(store.isInitialLoading)
        await store.loadIfNeeded()
        XCTAssertEqual(
            store.earnedItems.map(\.id),
            ["newer", "same-date-first", "same-date-second", "older"]
        )
        XCTAssertEqual(response.groupedItems.map(\.family), [.firstEvents, .libraryMilestones, .duration])
        XCTAssertEqual(
            response.groupedItems.flatMap(\.items).map(\.id),
            ["newer", "same-date-first", "older", "same-date-second", "locked"]
        )
    }

    func testBadgesMergesSpecialAliasesIntoSecondGroupAndLeavesUnknownFamiliesLast() {
        let response = BadgesResponse(
            items: [
                makeBadge(id: "duration", family: .duration),
                makeBadge(id: "special", family: .unknown("special")),
                makeBadge(id: "first", family: .firstEvents),
                makeBadge(id: "specials", family: .unknown("specials")),
                makeBadge(id: "library", family: .libraryMilestones),
                makeBadge(id: "future", family: .unknown("future_family")),
                makeBadge(id: "reading", family: .readingMilestones)
            ],
            families: []
        )

        XCTAssertEqual(
            response.groupedItems.map(\.family),
            [.firstEvents, .specials, .libraryMilestones, .readingMilestones, .duration, .unknown("future_family")]
        )
        XCTAssertEqual(response.groupedItems[1].items.map(\.id), ["special", "specials"])
    }

    func testBadgesStorePreservesSnapshotOnRecoverableRefreshAndClearsOnSessionLoss() async {
        let initial = BadgesResponse(
            items: [
                makeBadge(id: "first_book_added", family: .firstEvents, earnedAt: "2026-08-01T00:00:00Z"),
                makeBadge(id: "library_books_2", family: .libraryMilestones, threshold: 2)
            ],
            families: [
                BadgeFamilyProgress(family: .libraryMilestones, current: 1, nextThreshold: 2, nextBadgeId: "library_books_2")
            ]
        )
        let service = StubBadgesService(result: .success(initial))
        let store = BadgesStore(service: service)

        await store.loadIfNeeded()
        XCTAssertEqual(store.state, .loaded)
        XCTAssertEqual(store.earnedItems.map(\.id), ["first_book_added"])
        store.select("library_books_2")
        XCTAssertEqual(store.selectedID, "library_books_2")

        service.result = .failure(URLError(.notConnectedToInternet))
        await store.refresh()
        XCTAssertEqual(store.state, .failed)
        XCTAssertEqual(store.items.map(\.id), initial.items.map(\.id))
        XCTAssertEqual(store.selectedID, "library_books_2")
        XCTAssertTrue(store.hasLoaded)
        XCTAssertFalse(store.isSuccessfulEmpty)

        store.clearForSessionLoss()
        XCTAssertEqual(store.state, .sessionLost)
        XCTAssertTrue(store.items.isEmpty)
        XCTAssertTrue(store.families.isEmpty)
        XCTAssertNil(store.selectedID)
        XCTAssertTrue(store.awardQueue.isEmpty)
        XCTAssertFalse(store.isAwardPresented)
    }

    func testBadgesStoreQueuesEveryUnseenEarnedBadgeAndSuppressesPresentedIDsForTheSession() async {
        let historical = makeBadge(
            id: "first_book_added",
            family: .firstEvents,
            earnedAt: "2026-08-01T00:00:00Z"
        )
        let newlyEarned = makeBadge(
            id: "first_book_completed",
            family: .firstEvents,
            earnedAt: "2026-09-01T00:00:00Z"
        )
        let service = StubBadgesService(result: .success(BadgesResponse(
            items: [historical],
            families: []
        )))
        let store = BadgesStore(service: service)

        await store.loadIfNeeded()
        XCTAssertEqual(store.awardQueue.map(\.id), [historical.id])
        XCTAssertTrue(store.isAwardPresented)

        store.dismissAwardPresentation()
        store.advanceAwardQueue()
        XCTAssertTrue(store.awardQueue.isEmpty)

        service.result = .success(BadgesResponse(items: [historical, newlyEarned, newlyEarned], families: []))
        await store.refresh()
        XCTAssertEqual(store.awardQueue.map(\.id), [newlyEarned.id])
        XCTAssertTrue(store.isAwardPresented)

        await store.refresh()
        XCTAssertEqual(store.awardQueue.map(\.id), [newlyEarned.id], "Repeated responses must not duplicate an award")

        store.dismissAwardPresentation()
        let secondAward = makeBadge(
            id: "first_club_created",
            family: .firstEvents,
            earnedAt: "2026-09-02T00:00:00Z"
        )
        service.result = .success(BadgesResponse(
            items: [historical, newlyEarned, secondAward],
            families: []
        ))
        await store.refresh()
        XCTAssertEqual(store.awardQueue.map(\.id), [newlyEarned.id, secondAward.id])
        XCTAssertFalse(store.isAwardPresented, "A response during dismissal must wait for the native cover to finish")

        store.advanceAwardQueue()
        XCTAssertEqual(store.awardQueue.map(\.id), [secondAward.id])
        XCTAssertTrue(store.isAwardPresented)
        store.dismissAwardPresentation()
        store.advanceAwardQueue()
        XCTAssertTrue(store.awardQueue.isEmpty)
        XCTAssertFalse(store.isAwardPresented)

        service.result = .success(BadgesResponse(items: [historical, newlyEarned], families: []))
        await store.refresh()
        XCTAssertTrue(store.awardQueue.isEmpty, "Presented IDs stay suppressed until the session ends")

        store.clearForSessionLoss()
        let nextSession = BadgesStore(service: service)
        await nextSession.loadIfNeeded()
        XCTAssertEqual(nextSession.awardQueue.map(\.id), [historical.id, newlyEarned.id])
    }

    func testBadgesStoreRetriesOnlyAmbiguousSeenAcknowledgementWithTheSameMutationIDAfterDismissal() async {
        let earned = makeBadge(id: "earned", family: .firstEvents, earnedAt: "2026-09-01T00:00:00Z")
        let service = StubBadgesService(result: .success(BadgesResponse(items: [earned], families: [])))
        service.seenResults = [
            .failure(URLError(.networkConnectionLost)),
            .success(BadgeSeenReceipt(id: earned.id, seenAt: "2026-09-02T00:00:00Z"))
        ]
        let store = BadgesStore(service: service)

        await store.loadIfNeeded()
        store.awardDidAppear(earned.id)
        for _ in 0..<4 { await Task.yield() }
        store.dismissAwardPresentation()
        store.advanceAwardQueue()
        XCTAssertTrue(store.awardQueue.isEmpty)

        await store.refresh()
        for _ in 0..<4 { await Task.yield() }
        XCTAssertEqual(service.seenCalls.count, 2)
        XCTAssertEqual(service.seenCalls[0].mutationID, service.seenCalls[1].mutationID)
        XCTAssertEqual(store.items.first?.seenAt, "2026-09-02T00:00:00Z")
        XCTAssertTrue(store.awardQueue.isEmpty)
        XCTAssertFalse(store.isAwardPresented)
    }

    func testBadgesStoreResumesJournaledSeenAcknowledgementWithSameIDAfterRelaunch() async throws {
        let earned = makeBadge(id: "earned", family: .firstEvents, earnedAt: "2026-09-01T00:00:00Z")
        let persistence = InMemoryPendingMutationJournalDataStore()
        let firstJournal = KeychainPendingMutationJournal(dataStore: persistence)
        let firstService = StubBadgesService(result: .success(BadgesResponse(items: [earned], families: [])))
        firstService.seenResults = [.failure(URLError(.networkConnectionLost))]
        let firstStore = BadgesStore(
            service: firstService,
            pendingMutationJournal: firstJournal,
            accountID: "account-a"
        )

        await firstStore.loadIfNeeded()
        firstStore.awardDidAppear(earned.id)
        for _ in 0..<4 { await Task.yield() }
        XCTAssertEqual(firstService.seenCalls.count, 1)
        let originalMutationID = try XCTUnwrap(firstService.seenCalls.first?.mutationID)

        let restartedJournal = KeychainPendingMutationJournal(dataStore: persistence)
        let restartedService = StubBadgesService(result: .success(BadgesResponse(items: [earned], families: [])))
        restartedService.seenResults = [.success(BadgeSeenReceipt(id: earned.id, seenAt: "2026-09-02T00:00:00Z"))]
        let restartedStore = BadgesStore(
            service: restartedService,
            pendingMutationJournal: restartedJournal,
            accountID: "account-a"
        )

        await restartedStore.loadIfNeeded()
        for _ in 0..<4 { await Task.yield() }
        XCTAssertEqual(restartedService.seenCalls.map(\.mutationID), [originalMutationID])
        XCTAssertEqual(restartedStore.items.first?.seenAt, "2026-09-02T00:00:00Z")
        let intent = PendingMutationIntentDescriptor(operation: "badge.markSeen", target: earned.id)
        XCTAssertEqual(restartedJournal.latest(for: intent, accountID: "account-a")?.phase, .completed)
    }

    func testBadgesStoreNeverReusesSeenMutationIDAcrossAccounts() async throws {
        let earned = makeBadge(id: "earned", family: .firstEvents, earnedAt: "2026-09-01T00:00:00Z")
        let persistence = InMemoryPendingMutationJournalDataStore()
        let journal = KeychainPendingMutationJournal(dataStore: persistence)
        let firstService = StubBadgesService(result: .success(BadgesResponse(items: [earned], families: [])))
        firstService.seenResults = [.failure(URLError(.networkConnectionLost))]
        let firstStore = BadgesStore(service: firstService, pendingMutationJournal: journal, accountID: "account-a")

        await firstStore.loadIfNeeded()
        firstStore.awardDidAppear(earned.id)
        for _ in 0..<4 { await Task.yield() }
        let firstMutationID = try XCTUnwrap(firstService.seenCalls.first?.mutationID)

        let secondService = StubBadgesService(result: .success(BadgesResponse(items: [earned], families: [])))
        secondService.seenResults = [.success(BadgeSeenReceipt(id: earned.id, seenAt: "2026-09-03T00:00:00Z"))]
        let secondStore = BadgesStore(service: secondService, pendingMutationJournal: journal, accountID: "account-b")
        await secondStore.loadIfNeeded()
        secondStore.awardDidAppear(earned.id)
        for _ in 0..<4 { await Task.yield() }

        XCTAssertEqual(secondService.seenCalls.count, 1)
        XCTAssertNotEqual(secondService.seenCalls.first?.mutationID, firstMutationID)
        let intent = PendingMutationIntentDescriptor(operation: "badge.markSeen", target: earned.id)
        XCTAssertNotNil(journal.latest(for: intent, accountID: "account-a"))
        XCTAssertEqual(journal.latest(for: intent, accountID: "account-b")?.phase, .completed)
    }

    func testBadgesStoreStartsFreshSeenMutationIDAfterJournalExpiry() async throws {
        let earned = makeBadge(id: "earned", family: .firstEvents, earnedAt: "2026-09-01T00:00:00Z")
        let persistence = InMemoryPendingMutationJournalDataStore()
        var now = Date()
        let journal = KeychainPendingMutationJournal(dataStore: persistence, now: { now })
        let firstService = StubBadgesService(result: .success(BadgesResponse(items: [earned], families: [])))
        firstService.seenResults = [.failure(URLError(.networkConnectionLost))]
        let firstStore = BadgesStore(service: firstService, pendingMutationJournal: journal, accountID: "account-a")

        await firstStore.loadIfNeeded()
        firstStore.awardDidAppear(earned.id)
        for _ in 0..<4 { await Task.yield() }
        let oldMutationID = try XCTUnwrap(firstService.seenCalls.first?.mutationID)

        now = now.addingTimeInterval(KeychainPendingMutationJournal.maxAge + 1)
        let restartedService = StubBadgesService(result: .success(BadgesResponse(items: [earned], families: [])))
        restartedService.seenResults = [.success(BadgeSeenReceipt(id: earned.id, seenAt: "2026-09-04T00:00:00Z"))]
        let restartedStore = BadgesStore(service: restartedService, pendingMutationJournal: journal, accountID: "account-a")
        await restartedStore.loadIfNeeded()
        for _ in 0..<4 { await Task.yield() }

        let newMutationID = try XCTUnwrap(restartedService.seenCalls.first?.mutationID)
        XCTAssertNotEqual(newMutationID, oldMutationID)
        let intent = PendingMutationIntentDescriptor(operation: "badge.markSeen", target: earned.id)
        XCTAssertEqual(journal.latest(for: intent, accountID: "account-a")?.phase, .completed)
        XCTAssertTrue(journal.allIntents(accountID: "account-a").contains {
            $0.mutationID == oldMutationID && $0.phase == .expired
        })
    }

    func testBadgesStoreDoesNotRetryKnownSeenAcknowledgementFailure() async {
        let earned = makeBadge(id: "earned", family: .firstEvents, earnedAt: "2026-09-01T00:00:00Z")
        let service = StubBadgesService(result: .success(BadgesResponse(items: [earned], families: [])))
        service.seenResults = [.failure(APIClientError.http(status: 400, code: APIErrorCode(rawValue: "BAD_REQUEST"), message: "invalid"))]
        let store = BadgesStore(service: service)

        await store.loadIfNeeded()
        store.awardDidAppear(earned.id)
        for _ in 0..<4 { await Task.yield() }
        store.dismissAwardPresentation()
        store.advanceAwardQueue()
        await store.refresh()
        await store.refresh()
        XCTAssertEqual(service.seenCalls.count, 1)
    }

    func testBadgesStoreMergesConfirmedSeenAtOverAStaleGET() async {
        let unseen = makeBadge(id: "earned", family: .firstEvents, earnedAt: "2026-09-01T00:00:00Z")
        let service = StubBadgesService(result: .success(BadgesResponse(items: [unseen], families: [])))
        service.seenResults = [.success(BadgeSeenReceipt(id: unseen.id, seenAt: "2026-09-02T00:00:00Z"))]
        let store = BadgesStore(service: service)

        await store.loadIfNeeded()
        store.awardDidAppear(unseen.id)
        for _ in 0..<4 { await Task.yield() }
        await store.refresh() // Deliberately returns the stale unseen projection.

        XCTAssertEqual(store.items.first?.seenAt, "2026-09-02T00:00:00Z")
        XCTAssertEqual(store.awardQueue.first?.seenAt, "2026-09-02T00:00:00Z")
    }

    func testBadgesStoreDrainsMutationRefreshRequestedWhileBaselineIsInFlight() async {
        let initial = makeBadge(id: "first_book_added", family: .firstEvents)
        let earned = makeBadge(
            id: "first_book_added",
            family: .firstEvents,
            earnedAt: "2026-09-01T00:00:00Z"
        )
        let gate = BadgeResponseGate()
        let service = SequencedBadgesService(
            responses: [
                BadgesResponse(items: [initial], families: []),
                BadgesResponse(items: [earned], families: [])
            ],
            firstResponseGate: gate
        )
        let store = BadgesStore(service: service)

        let initialLoad = Task { await store.loadIfNeeded() }
        while service.callCount == 0 { await Task.yield() }
        let mutationRefresh = Task { await store.refresh() }
        await Task.yield()
        await gate.open()

        await initialLoad.value
        await mutationRefresh.value
        XCTAssertEqual(service.callCount, 2)
        XCTAssertEqual(store.awardQueue.map(\.id), [earned.id])
    }

    func testBadgesUnknownDefinitionUsesAPICopyWithoutInventedCriterion() {
        let copy = BookclubCopy(language: .englishUS)

        XCTAssertEqual(copy.badgeTitle(id: "server_future", fallback: "Future from API"), "Future from API")
        XCTAssertEqual(
            copy.badgeDescription(id: "server_future", fallback: "The server description"),
            "The server description"
        )
        XCTAssertNil(copy.badgeCriterion(id: "server_future", threshold: 99))
    }

    private func makeBadge(
        id: String,
        family: BadgeFamily,
        threshold: Int? = nil,
        earnedAt: String? = nil,
        seenAt: String? = nil
    ) -> BadgeDefinition {
        BadgeDefinition(
            id: id,
            family: family,
            title: "API (id)",
            description: "API description for (id)",
            threshold: threshold,
            earnedAt: earnedAt,
            seenAt: seenAt
        )
    }
}

@MainActor
private final class StubBadgesService: BadgesFetching {
    var result: Result<BadgesResponse, Error>
    var seenResults: [Result<BadgeSeenReceipt, Error>] = []
    private(set) var seenCalls: [(id: String, mutationID: String)] = []

    init(result: Result<BadgesResponse, Error>) {
        self.result = result
    }

    func getBadges() async throws -> BadgesResponse {
        try result.get()
    }

    func markBadgeSeen(id: String, clientMutationID: String) async throws -> BadgeSeenReceipt {
        seenCalls.append((id, clientMutationID))
        guard !seenResults.isEmpty else { throw BadgesServiceError.seenAcknowledgementUnavailable }
        return try seenResults.removeFirst().get()
    }
}

private actor BadgeResponseGate {
    private var isOpen = false
    private var waiters: [CheckedContinuation<Void, Never>] = []

    func wait() async {
        if isOpen { return }
        await withCheckedContinuation { continuation in
            waiters.append(continuation)
        }
    }

    func open() {
        isOpen = true
        let pending = waiters
        waiters.removeAll()
        pending.forEach { $0.resume() }
    }
}

@MainActor
private final class SequencedBadgesService: BadgesFetching {
    let responses: [BadgesResponse]
    let firstResponseGate: BadgeResponseGate
    private(set) var callCount = 0

    init(responses: [BadgesResponse], firstResponseGate: BadgeResponseGate) {
        self.responses = responses
        self.firstResponseGate = firstResponseGate
    }

    func getBadges() async throws -> BadgesResponse {
        let index = callCount
        callCount += 1
        if index == 0 { await firstResponseGate.wait() }
        return responses[min(index, responses.count - 1)]
    }
}

private actor RequestCounter {
    private var value = 0

    func next() -> Int {
        value += 1
        return value
    }

    func count() -> Int {
        value
    }
}

private actor InvitationAcceptanceGate {
    private var isOpen = false
    private var waiters: [CheckedContinuation<Void, Never>] = []

    func wait() async {
        if isOpen { return }
        await withCheckedContinuation { continuation in
            waiters.append(continuation)
        }
    }

    func open() {
        isOpen = true
        let pending = waiters
        waiters.removeAll()
        pending.forEach { $0.resume() }
    }
}

final class InMemoryTokenStore: AuthTokenStore {
    private var token: String?

    func read() throws -> String? {
        token
    }

    func save(_ token: String) throws {
        self.token = token
    }

    func delete() throws {
        token = nil
    }
}

final class InMemoryPendingMutationJournalDataStore: PendingMutationJournalDataStore {
    var data: Data?

    func read() throws -> Data? { data }

    func write(_ data: Data) throws { self.data = data }

    func delete() throws { data = nil }
}

/// Stands in for a device whose keychain is unavailable — a missing entitlement
/// reads exactly like this.
final class RefusingTokenStore: AuthTokenStore {
    func read() throws -> String? {
        throw AuthTokenStoreError.unexpectedStatus(-34018)
    }

    func save(_ token: String) throws {
        throw AuthTokenStoreError.unexpectedStatus(-34018)
    }

    func delete() throws {
        throw AuthTokenStoreError.unexpectedStatus(-34018)
    }
}

private final class MockURLProtocolCallback: @unchecked Sendable {
    private weak var protocolObject: MockURLProtocol?
    private let client: URLProtocolClient?

    init(protocolObject: MockURLProtocol, client: URLProtocolClient?) {
        self.protocolObject = protocolObject
        self.client = client
    }

    func didReceive(_ response: HTTPURLResponse, data: Data) {
        guard let protocolObject else { return }
        client?.urlProtocol(protocolObject, didReceive: response, cacheStoragePolicy: .notAllowed)
        client?.urlProtocol(protocolObject, didLoad: data)
        client?.urlProtocolDidFinishLoading(protocolObject)
    }

    func didFail(with error: Error) {
        guard let protocolObject else { return }
        client?.urlProtocol(protocolObject, didFailWithError: error)
    }
}

final class MockURLProtocol: URLProtocol, @unchecked Sendable {
    nonisolated(unsafe) static var requestHandler: ((URLRequest) throws -> (HTTPURLResponse, Data))?
    nonisolated(unsafe) static var asyncRequestHandler: ((URLRequest) async throws -> (HTTPURLResponse, Data))?

    static func bodyData(for request: URLRequest) -> Data? {
        if let httpBody = request.httpBody {
            return httpBody
        }

        guard let stream = request.httpBodyStream else { return nil }

        stream.open()
        defer { stream.close() }

        let bufferSize = 1_024
        let buffer = UnsafeMutablePointer<UInt8>.allocate(capacity: bufferSize)
        defer { buffer.deallocate() }

        var data = Data()
        while stream.hasBytesAvailable {
            let count = stream.read(buffer, maxLength: bufferSize)
            guard count > 0 else { break }
            data.append(buffer, count: count)
        }

        return data.isEmpty ? nil : data
    }

    override class func canInit(with request: URLRequest) -> Bool {
        true
    }

    override class func canonicalRequest(for request: URLRequest) -> URLRequest {
        request
    }

    override func startLoading() {
        if Self.asyncRequestHandler != nil {
            let request = request
            let callback = MockURLProtocolCallback(protocolObject: self, client: client)
            Task { @MainActor in
                do {
                    let (response, data) = try await Self.loadAsync(request)
                    callback.didReceive(response, data: data)
                } catch {
                    callback.didFail(with: error)
                }
            }
            return
        }

        guard let requestHandler = Self.requestHandler else {
            client?.urlProtocol(self, didFailWithError: URLError(.badServerResponse))
            return
        }

        do {
            let (response, data) = try requestHandler(request)
            client?.urlProtocol(self, didReceive: response, cacheStoragePolicy: .notAllowed)
            client?.urlProtocol(self, didLoad: data)
            client?.urlProtocolDidFinishLoading(self)
        } catch {
            client?.urlProtocol(self, didFailWithError: error)
        }
    }

    private static func loadAsync(_ request: URLRequest) async throws -> (HTTPURLResponse, Data) {
        guard let asyncRequestHandler else {
            throw URLError(.badServerResponse)
        }
        return try await asyncRequestHandler(request)
    }

    override func stopLoading() {}
}

@MainActor
private final class RecordingAccessibilityAnnouncer: AccessibilityAnnouncing {
    private(set) var messages: [String] = []

    func announce(_ message: String) {
        messages.append(message)
    }
}

@MainActor
private func makeDefaults() -> UserDefaults {
    UserDefaults(suiteName: "tests.\(UUID().uuidString)")!
}

@MainActor
private func makeSettings(
    region: String?,
    defaults: UserDefaults? = nil,
    profileImages: ProfileImageStore? = nil
) -> AppSettings {
    AppSettings(
        regionProvider: StubRegionProvider(regionCode: region),
        defaults: defaults ?? makeDefaults(),
        profileImages: profileImages
            ?? ProfileImageStore(
                directory: FileManager.default.temporaryDirectory
                    .appendingPathComponent(UUID().uuidString)
            )
    )
}

func makeReactionAnnotation(
    id: String,
    reaction: String?,
    page: Int?,
    createdAt: String,
    text: String? = nil,
    visibility: String = "private",
    clubBookIDs: [String] = []
) -> APIUserBookAnnotation {
    APIUserBookAnnotation(
        annotationId: id,
        ownerUserBookId: "reaction-book",
        readingRecordId: nil,
        text: text,
        reaction: reaction,
        visibility: visibility,
        clubBookIds: clubBookIDs,
        page: page,
        totalPagesSnapshot: 300,
        createdAt: createdAt,
        updatedAt: createdAt
    )
}

private func makeImageData(width: CGFloat, height: CGFloat) -> Data? {
    UIGraphicsImageRenderer(size: CGSize(width: width, height: height))
        .image { context in
            UIColor.systemBlue.setFill()
            context.fill(CGRect(x: 0, y: 0, width: width, height: height))
        }
        .pngData()
}

private actor OwnershipTransferPreviewGate {
    private var waiters: [String: [CheckedContinuation<OwnershipTransferPreview, Never>]] = [:]
    private var started: Set<String> = []
    private var startWaiters: [String: [CheckedContinuation<Void, Never>]] = [:]

    func wait(for candidateID: String) async -> OwnershipTransferPreview {
        started.insert(candidateID)
        let pendingStarts = startWaiters.removeValue(forKey: candidateID) ?? []
        pendingStarts.forEach { $0.resume() }
        return await withCheckedContinuation { continuation in
            waiters[candidateID, default: []].append(continuation)
        }
    }

    func waitUntilStarted(_ candidateID: String) async {
        if started.contains(candidateID) { return }
        await withCheckedContinuation { continuation in
            startWaiters[candidateID, default: []].append(continuation)
        }
    }

    func resolve(_ candidateID: String, _ preview: OwnershipTransferPreview) {
        guard let continuation = waiters[candidateID]?.removeFirst() else { return }
        if waiters[candidateID]?.isEmpty == true {
            waiters[candidateID] = nil
        }
        continuation.resume(returning: preview)
    }
}

private struct StubRegionProvider: RegionProviding {
    let regionCode: String?

    func currentRegionCode() async -> String? {
        regionCode
    }
}
