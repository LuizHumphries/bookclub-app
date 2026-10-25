import Foundation
import XCTest
@testable import Bookclub

extension ClubTransportTests {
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
            "id", "name", "description", "state", "allowsReadingImport",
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
            "avatarPreset": NSNull(),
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
        for key in ["description", "avatarPreset", "closedAt"] {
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
        for key in ["description", "avatarPreset", "closedAt"] {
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

    func testClubServiceAcceptsInvitationReplayWithStatus201() async throws {
        let service = try makeAuthService()
        let clubService = ClubService(client: service.apiClient)
        try service.apiClient.tokenStore.save("session-token-1")
        let clubJSON = Data(#"{"id":"club-1","name":"Thursday readers","description":null,"avatarPreset":null,"state":"open","allowsReadingImport":true,"closedAt":null,"createdAt":"2026-08-19T00:00:00Z","updatedAt":"2026-08-20T00:00:00Z","viewerMembership":{"id":"membership-2","role":"member","state":"active","joinedAt":"2026-08-20T00:00:00Z","blockedAt":null,"createdAt":"2026-08-20T00:00:00Z","updatedAt":"2026-08-20T00:00:00Z"},"availableActions":[]}"#.utf8)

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

    func testClubServiceUpdatesAdvancedRulesWithoutNullFields() async throws {
        let service = try makeAuthService()
        let clubService = ClubService(client: service.apiClient)
        let clubJSON = Data(#"{"id":"club-1","name":"Thursday readers","description":null,"avatarPreset":null,"state":"open","allowsReadingImport":true,"closedAt":null,"createdAt":"2026-08-20T00:00:00Z","updatedAt":"2026-08-20T00:00:00Z","viewerMembership":{"id":"membership-2","role":"member","state":"active","joinedAt":"2026-08-20T00:00:00Z","blockedAt":null,"createdAt":"2026-08-20T00:00:00Z","updatedAt":"2026-08-20T00:00:00Z"},"availableActions":[]}"#.utf8)

        MockURLProtocol.requestHandler = { request in
            XCTAssertEqual(request.httpMethod, "PATCH")
            XCTAssertEqual(request.url?.path, "/v1/clubs/club-1")

            let body = try XCTUnwrap(MockURLProtocol.bodyData(for: request))
            let json = try XCTUnwrap(JSONSerialization.jsonObject(with: body) as? [String: Any])
            XCTAssertNil(json["name"])
            XCTAssertNil(json["description"])
            XCTAssertNil(json["avatarPreset"])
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
        let clubJSON = Data(#"{"id":"club-1","name":"Restricted club","description":null,"avatarPreset":null,"state":"open","allowsReadingImport":true,"closedAt":null,"createdAt":"2026-08-19T00:00:00Z","updatedAt":"2026-08-20T00:00:00Z","viewerMembership":{"id":"membership-2","role":"member","state":"active","joinedAt":"2026-08-20T00:00:00Z","blockedAt":null,"createdAt":"2026-08-20T00:00:00Z","updatedAt":"2026-08-20T00:00:00Z"},"availableActions":[],"isRestricted":true}"#.utf8)
        defer { MockURLProtocol.requestHandler = nil }

        MockURLProtocol.requestHandler = { request in
            let body = try XCTUnwrap(MockURLProtocol.bodyData(for: request))
            let json = try XCTUnwrap(JSONSerialization.jsonObject(with: body) as? [String: Any])
            XCTAssertNil(json["name"])
            XCTAssertNil(json["description"])
            XCTAssertNil(json["avatarPreset"])
            XCTAssertEqual(json["allowsReadingImport"] as? Bool, true)
            XCTAssertNotNil(json["clientMutationId"] as? String)
            return (try Self.emptyResponse(for: request, status: 200), clubJSON)
        }

        let updated = try await clubService.updateClub(
            id: "club-1",
            name: nil,
            description: nil,
            avatarPreset: nil,
            allowsReadingImport: true
        )
        XCTAssertEqual(updated.allowsReadingImport, true)
    }

    func testClubSettingsIncludeExplicitlyEditedFieldsInPatch() async throws {
        let service = try makeAuthService()
        let clubService = ClubService(client: service.apiClient)
        try service.apiClient.tokenStore.save("session-token-1")
        let clubJSON = Data(#"{"id":"club-1","name":"New name","description":"New description","avatarPreset":"book-09","state":"open","allowsReadingImport":true,"closedAt":null,"createdAt":"2026-08-19T00:00:00Z","updatedAt":"2026-08-20T00:00:00Z","viewerMembership":{"id":"membership-2","role":"member","state":"active","joinedAt":"2026-08-20T00:00:00Z","blockedAt":null,"createdAt":"2026-08-20T00:00:00Z","updatedAt":"2026-08-20T00:00:00Z"},"availableActions":[]}"#.utf8)
        defer { MockURLProtocol.requestHandler = nil }

        MockURLProtocol.requestHandler = { request in
            let body = try XCTUnwrap(MockURLProtocol.bodyData(for: request))
            let json = try XCTUnwrap(JSONSerialization.jsonObject(with: body) as? [String: Any])
            XCTAssertEqual(json["name"] as? String, "New name")
            XCTAssertEqual(json["description"] as? String, "New description")
            XCTAssertEqual(json["avatarPreset"] as? String, "book-09")
            XCTAssertEqual(json["allowsReadingImport"] as? Bool, true)
            XCTAssertNotNil(json["clientMutationId"] as? String)
            return (try Self.emptyResponse(for: request, status: 200), clubJSON)
        }

        let updated = try await clubService.updateClub(
            id: "club-1",
            name: "New name",
            description: .some("New description"),
            avatarPreset: .some("book-09"),
            allowsReadingImport: true
        )
        XCTAssertEqual(updated.name, "New name")
    }
}
