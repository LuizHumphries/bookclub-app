import Foundation
import SwiftUI
import UIKit
import XCTest
@testable import Bookclub

func validInvitationToken(_ suffix: String = "fixture") -> String {
    let prefixLength = max(0, InvitationTokenPolicy.minimumLength - suffix.count)
    return String(repeating: "a", count: prefixLength) + suffix
}

func contractFixtureUUID(_ suffix: Int) -> String {
    String(format: "00000000-0000-4000-8000-%012d", suffix)
}

func makeInvitationFixture(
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

func makePageReactionFixture(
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
func makeDefaults() -> UserDefaults {
    UserDefaults(suiteName: "tests.\(UUID().uuidString)")!
}

@MainActor
func makeSettings(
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

func makeImageData(width: CGFloat, height: CGFloat) -> Data? {
    UIGraphicsImageRenderer(size: CGSize(width: width, height: height))
        .image { context in
            UIColor.systemBlue.setFill()
            context.fill(CGRect(x: 0, y: 0, width: width, height: height))
        }
        .pngData()
}
