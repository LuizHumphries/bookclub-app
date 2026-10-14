import Foundation
import XCTest
@testable import Bookclub

extension ClubTransportTests {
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
                case let .communityNote(bookID, noteID):
                    XCTAssertEqual(targetJSON["type"] as? String, "community_note")
                    XCTAssertEqual(targetJSON["bookId"] as? String, bookID)
                    XCTAssertEqual(targetJSON["noteId"] as? String, noteID)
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
}
