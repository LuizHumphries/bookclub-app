import Foundation
import XCTest
@testable import Bookclub

extension ClubTransportTests {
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
}
