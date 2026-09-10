import XCTest
@testable import Bookclub

final class PushPayloadTests: XCTestCase {
    private let clubID = "00000000-0000-4000-8000-000000000001"
    private let clubBookID = "00000000-0000-4000-8000-000000000002"
    private let userBookID = "00000000-0000-4000-8000-000000000003"

    func testVersionedDestinationsAcceptOnlyTheirDeclaredFields() throws {
        XCTAssertEqual(
            PushPayload.parse(["schemaVersion": "1", "type": "home"]),
            PushPayload(schemaVersion: 1, type: "home", destination: .home)
        )
        XCTAssertEqual(
            PushPayload.parse([
                "schemaVersion": "1", "type": "clubBook", "clubId": clubID,
                "clubBookId": clubBookID
            ]),
            PushPayload(
                schemaVersion: 1,
                type: "clubBook",
                destination: .clubBook(clubID: clubID, clubBookID: clubBookID)
            )
        )
        XCTAssertEqual(
            PushPayload.parse(["schemaVersion": "1", "type": "userBook", "userBookId": userBookID]),
            PushPayload(schemaVersion: 1, type: "userBook", destination: .userBook(userBookID: userBookID))
        )

        XCTAssertNil(PushPayload.parse(["schemaVersion": "1", "type": "home", "extra": "value"]))
        XCTAssertNil(PushPayload.parse(["schemaVersion": "2", "type": "home"]))
        XCTAssertNil(PushPayload.parse(["schemaVersion": "1", "type": "club", "clubId": "not-a-uuid"]))
    }

    func testCurrentBackendEnvelopesNormalizeToStableDestinations() {
        XCTAssertEqual(
            PushPayload.parse([
                "type": "new_club_book", "clubId": clubID, "clubBookId": clubBookID
            ])?.destination,
            .clubBook(clubID: clubID, clubBookID: clubBookID)
        )
        XCTAssertEqual(
            PushPayload.parse([
                "type": "streak_at_risk", "personalAtRisk": "false", "clubsAtRisk": "2",
                "localDate": "2026-09-10"
            ])?.destination,
            .home
        )
    }

    func testBackendEnvelopeRejectsMalformedDateCountsAndUnknownFields() {
        XCTAssertNil(PushPayload.parse([
            "type": "streak_at_risk", "personalAtRisk": "false", "clubsAtRisk": "2",
            "localDate": "2026-02-29"
        ]))
        XCTAssertNil(PushPayload.parse([
            "type": "streak_at_risk", "personalAtRisk": "false", "clubsAtRisk": "-1",
            "localDate": "2026-09-10"
        ]))
        XCTAssertNil(PushPayload.parse([
            "type": "new_club_book", "clubId": clubID, "clubBookId": clubBookID,
            "unexpected": "field"
        ]))
    }

    func testSystemNotificationKeysAreFilteredBeforeStrictParsing() {
        let payload = PushPayload.parse(userInfo: [
            "aps": ["alert": ["title": "A new book"]],
            "gcm.message_id": "message-1",
            "type": "new_club_book",
            "clubId": clubID,
            "clubBookId": clubBookID
        ])

        XCTAssertEqual(
            payload?.destination,
            .clubBook(clubID: clubID, clubBookID: clubBookID)
        )
    }
}
