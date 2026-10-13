import Foundation
import Observation
import PhotosUI
import SwiftUI
import UIKit


struct ClubMutationRequest: Encodable {
    let name: String
    let description: String?
    let image: String?
    let clientMutationId: String
    let allowsReadingImport: Bool?
    let readingMode: String?
    let sharedReadingDurationDays: Int?
    let lateJoinPolicy: String?

    init(name: String, description: String?, image: String?, clientMutationId: String, readingMode: String? = nil, sharedReadingDurationDays: Int? = nil, lateJoinPolicy: String? = nil, allowsReadingImport: Bool? = nil) {
        self.name = name
        self.description = description
        self.image = image
        self.clientMutationId = clientMutationId
        self.allowsReadingImport = allowsReadingImport
        self.readingMode = readingMode
        self.sharedReadingDurationDays = sharedReadingDurationDays
        self.lateJoinPolicy = lateJoinPolicy
    }
}

struct ClubBookMutationRequest: Encodable {
    let source = "google_books"
    let externalId: String
    let clientMutationId: String
}

struct ClubInvitationRequest: Encodable {
    let clientMutationId: String
}

struct ClubCommandRequest: Encodable {
    let clientMutationId: String
}

struct APIClubInvitation: Decodable, Hashable, Sendable, Identifiable {
    let id: String
    let clubId: String
    let creatorMembershipId: String
    let acceptedMembershipId: String?
    let expiresAt: String
    let closedAt: String?
    let closeReason: String?
    let createdAt: String
    let status: String

    private enum CodingKeys: String, CodingKey {
        case id, clubId, creatorMembershipId, acceptedMembershipId
        case expiresAt, closedAt, closeReason, createdAt, status
    }

    init(from decoder: Decoder) throws {
        let container = try decoder.container(keyedBy: CodingKeys.self)
        id = try container.decode(String.self, forKey: .id)
        clubId = try container.decode(String.self, forKey: .clubId)
        creatorMembershipId = try container.decode(String.self, forKey: .creatorMembershipId)
        acceptedMembershipId = try container.decode(String?.self, forKey: .acceptedMembershipId)
        expiresAt = try container.decode(String.self, forKey: .expiresAt)
        closedAt = try container.decode(String?.self, forKey: .closedAt)
        closeReason = try container.decode(String?.self, forKey: .closeReason)
        createdAt = try container.decode(String.self, forKey: .createdAt)
        status = try container.decode(String.self, forKey: .status)
    }
}

struct APIIssuedClubInvitation: Decodable, Hashable, Sendable {
    let invitation: APIClubInvitation
    let token: String
    let shareUrl: URL?

    private enum CodingKeys: String, CodingKey {
        case invitation, token, shareUrl
    }

    init(invitation: APIClubInvitation, token: String, shareUrl: URL?) {
        self.invitation = invitation
        self.token = token
        self.shareUrl = shareUrl
    }

    init(from decoder: Decoder) throws {
        let container = try decoder.container(keyedBy: CodingKeys.self)
        invitation = try container.decode(APIClubInvitation.self, forKey: .invitation)
        token = try container.decode(String.self, forKey: .token)
        // `decode(URL?.self, forKey:)` distinguishes the required nullable key from
        // an omitted key: `null` is the supported fallback, while a malformed envelope
        // remains a decoding error instead of silently becoming a token-only invite.
        shareUrl = try container.decode(URL?.self, forKey: .shareUrl)
    }
}

/// The only two values the share sheet may receive. A missing backend URL is a
/// token fallback, never an URL reconstructed from the API transport origin.
enum ClubInviteSharePayload: Equatable, Sendable {
    case url(URL)
    case token(String)

    init(invitation: APIIssuedClubInvitation) {
        if let shareURL = invitation.shareUrl {
            self = .url(shareURL)
        } else {
            self = .token(invitation.token)
        }
    }
}

/// Reserves invitation issuance synchronously on the main actor. The view must not rely
/// on a SwiftUI `@State` write that lands after a second tap has already scheduled another
/// Task: one reservation owns one mutation ID and one request for the whole intent.
@MainActor
@Observable
final class InvitationIssueCoordinator {
    private(set) var isCreating = false
    private(set) var clientMutationID: String?

    var canDismiss: Bool { !isCreating }

    @discardableResult
    func reserve() -> String? {
        guard !isCreating else { return nil }
        let mutationID = clientMutationID ?? UUID().uuidString
        clientMutationID = mutationID
        isCreating = true
        return mutationID
    }

    /// Runs the operation reserved by the synchronous tap. A response-less transport
    /// failure releases the spinner but keeps the ID for an explicit replay. A
    /// CancellationError releases the busy state after the awaited operation has
    /// actually returned. The same mutation ID remains attached to the intent so a
    /// response-less or canceled attempt can be explicitly replayed without inventing
    /// a second server mutation.
    func execute<Value>(
        _ operation: @escaping (String) async throws -> Value
    ) async throws -> Value {
        guard isCreating, let mutationID = clientMutationID else {
            throw CancellationError()
        }

        do {
            let value = try await operation(mutationID)
            isCreating = false
            clientMutationID = nil
            return value
        } catch is CancellationError {
            isCreating = false
            throw CancellationError()
        } catch let error as APIClientError {
            isCreating = false
            if case APIClientError.transport = error {
                // The server may have committed the issue without a response. Keep the
                // same ID so the next explicit tap can safely replay it.
            } else {
                clientMutationID = nil
            }
            throw error
        } catch {
            isCreating = false
            clientMutationID = nil
            throw error
        }
    }
}

struct ClubUpdateRequest: Encodable {
    let name: String?
    let description: String??
    let image: String??
    let allowsReadingImport: Bool?
    let readingMode: ClubReadingMode?
    let sharedReadingDurationDays: Int?
    let lateJoinPolicy: ClubLateJoinPolicy?
    let clientMutationId: String

    init(name: String?, description: String??, image: String??, allowsReadingImport: Bool?, clientMutationId: String, readingMode: ClubReadingMode? = nil, sharedReadingDurationDays: Int? = nil, lateJoinPolicy: ClubLateJoinPolicy? = nil) {
        self.name = name; self.description = description; self.image = image
        self.allowsReadingImport = allowsReadingImport
        self.clientMutationId = clientMutationId; self.readingMode = readingMode
        self.sharedReadingDurationDays = sharedReadingDurationDays; self.lateJoinPolicy = lateJoinPolicy
    }

    private enum CodingKeys: String, CodingKey {
        case name
        case description
        case image
        case allowsReadingImport
        case readingMode, sharedReadingDurationDays, lateJoinPolicy
        case clientMutationId
    }

    func encode(to encoder: Encoder) throws {
        var container = encoder.container(keyedBy: CodingKeys.self)
        try container.encodeIfPresent(name, forKey: .name)
        if let description {
            try container.encode(description, forKey: .description)
        }
        if let image {
            try container.encode(image, forKey: .image)
        }
        try container.encodeIfPresent(allowsReadingImport, forKey: .allowsReadingImport)
        try container.encodeIfPresent(readingMode, forKey: .readingMode)
        try container.encodeIfPresent(sharedReadingDurationDays, forKey: .sharedReadingDurationDays)
        try container.encodeIfPresent(lateJoinPolicy, forKey: .lateJoinPolicy)
        try container.encode(clientMutationId, forKey: .clientMutationId)
    }
}
