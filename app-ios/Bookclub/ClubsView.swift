import Foundation
import PhotosUI
import SwiftUI
import UIKit

// MARK: - Club transport

enum ClubState: String, Hashable, Sendable {
    case open
    case closed
    case unknown
}

/// Club permissions stay in one place so a role can never accidentally gain access
/// to the shared reading history just because a section was moved in the layout.
enum ClubAccess {
    static func canManage(role: String?) -> Bool {
        role == "owner" || role == "admin"
    }

    static func canViewReadingHistory(role: String?) -> Bool {
        canManage(role: role)
    }
}

extension ClubState: Decodable {
    init(from decoder: any Decoder) throws {
        let raw = try decoder.singleValueContainer().decode(String.self)
        self = ClubState(rawValue: raw) ?? .unknown
    }
}

struct APIClubUser: Decodable, Hashable, Sendable {
    let id: String
    let name: String?
    let image: String?
}

struct APIClubMembership: Decodable, Hashable, Sendable, Identifiable {
    let id: String
    let role: String
    let state: String
    let joinedAt: String?
    let blockedAt: String?
    let createdAt: String
    let updatedAt: String
    let user: APIClubUser?
    let availableActions: [String]?
}

struct APIClub: Decodable, Hashable, Sendable, Identifiable {
    let id: String
    let name: String
    let description: String?
    /// The API stores the club artwork as the same string image reference used by accounts.
    let image: String?
    let state: ClubState
    let importCountingPolicy: String?
    let importedReadingPointPolicy: String?
    let closedAt: String?
    let createdAt: String?
    let updatedAt: String?
    let viewerMembership: APIClubMembership?
    let availableActions: [String]?
}

struct APIClubMembershipsResponse: Decodable, Sendable {
    let memberships: [APIClubMembership]
    let policy: ClubMembershipPolicy?
}

struct ClubMembershipPolicy: Decodable, Sendable {
    let maxMembershipsPerClub: Int?
    let totalMemberships: Int?
}

struct APIClubBook: Decodable, Hashable, Sendable, Identifiable {
    let id: String
    let clubId: String
    let state: String
    let registeredAt: String?
    let archivedAt: String?
    let createdAt: String?
    let updatedAt: String?
    let book: APIBook
}

struct APIClubBooksResponse: Decodable, Sendable {
    let clubBooks: [APIClubBook]
    let policy: ClubBookPolicy?
}

struct ClubBookPolicy: Decodable, Sendable {
    let maxAvailableClubBooks: Int?
    let availableClubBooks: Int?
}

struct APIClubReading: Decodable, Hashable, Sendable, Identifiable {
    let id: String
    let clubMembershipId: String
    let clubBookId: String
    let recordSelection: String?
    let importCountingPolicySnapshot: String?
    let pointEligible: Bool?
    let trackedPages: Int?
    let outcome: String?
    let startedAt: String?
    let resolvedAt: String?
}

/// The API reference is compact by design, but a selected club image should not
/// immediately degrade into that compact thumbnail on the device that chose it.
/// The full local image is the preferred detail artwork; the API value remains the
/// fallback for another device or a cold launch.
@MainActor
private final class ClubImageCache {
    static let shared = ClubImageCache()

    private let storage = NSCache<NSString, UIImage>()

    private init() {
        storage.countLimit = 12
    }

    func image(for clubID: String) -> UIImage? {
        storage.object(forKey: clubID as NSString)
    }

    func insert(_ image: UIImage, for clubID: String) {
        storage.setObject(image, forKey: clubID as NSString)
    }

    func remove(for clubID: String) {
        storage.removeObject(forKey: clubID as NSString)
    }
}

struct APIClubReadingsResponse: Decodable, Sendable {
    let readings: [APIClubReading]
}

enum ClubImportCountingPolicy: String, CaseIterable, Codable, Hashable, Identifiable, Sendable {
    case forbidden
    case afterImport = "after_import"
    case fullRecord = "full_record"

    var id: String { rawValue }
}

enum ClubImportedReadingPointPolicy: String, CaseIterable, Codable, Hashable, Identifiable, Sendable {
    case eligible
    case notEligible = "not_eligible"

    var id: String { rawValue }
}

private struct ClubMutationRequest: Encodable {
    let name: String
    let description: String?
    let image: String?
    let clientMutationId: String
}

private struct ClubBookMutationRequest: Encodable {
    let source = "google_books"
    let externalId: String
    let clientMutationId: String
}

private struct ClubInvitationRequest: Encodable {
    let clientMutationId: String
}

private struct ClubCommandRequest: Encodable {
    let clientMutationId: String
}

struct APIClubInvitation: Decodable, Hashable, Sendable {
    let id: String?
    let token: String
    let expiresAt: String?
}

private struct ClubUpdateRequest: Encodable {
    let name: String?
    let description: String??
    let image: String??
    let importCountingPolicy: ClubImportCountingPolicy?
    let importedReadingPointPolicy: ClubImportedReadingPointPolicy?
    let clientMutationId: String

    private enum CodingKeys: String, CodingKey {
        case name
        case description
        case image
        case importCountingPolicy
        case importedReadingPointPolicy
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
        try container.encodeIfPresent(importCountingPolicy, forKey: .importCountingPolicy)
        try container.encodeIfPresent(importedReadingPointPolicy, forKey: .importedReadingPointPolicy)
        try container.encode(clientMutationId, forKey: .clientMutationId)
    }
}

@MainActor
final class ClubService {
    private let client: APIClient

    init(client: APIClient) {
        self.client = client
    }

    func listClubs() async throws -> [APIClub] {
        try await client.get(
            path: "v1/clubs",
            response: [APIClub].self,
            authenticated: true
        ).value
    }

    /// The list endpoint identifies the clubs but does not carry the room's active book
    /// or membership count. Enrich it once per session so Home can show a useful club
    /// preview without making each card refetch when it redraws.
    func listClubSummaries() async throws -> [ClubSummary] {
        let clubs = try await listClubs()
        var summaries: [ClubSummary] = []
        summaries.reserveCapacity(clubs.count)

        for club in clubs {
            async let membershipRequest = memberships(clubID: club.id)
            async let booksRequest = books(clubID: club.id)
            async let readingsRequest = readings(clubID: club.id)

            let clubMemberships = (try? await membershipRequest) ?? []
            let clubBooks = (try? await booksRequest) ?? []
            let clubReadings = (try? await readingsRequest) ?? []
            let activeReading = clubReadings.first {
                $0.clubMembershipId == club.viewerMembership?.id && $0.outcome == nil
            }
            let activeBook = activeReading.flatMap { reading in
                clubBooks.first { $0.id == reading.clubBookId }
            }
            let focusReading = activeBook.flatMap { book in
                ClubReading(
                    book: BookSummary(book.book),
                    targetPage: book.book.pageCount,
                    readerPage: activeReading?.trackedPages ?? 0
                )
            }

            summaries.append(
                ClubSummary(
                    apiClub: club,
                    memberCount: clubMemberships.filter { $0.state == "active" }.count,
                    reading: focusReading
                )
            )
        }

        return summaries
    }

    func createClub(name: String, description: String?, image: String? = nil) async throws -> APIClub {
        try await client.post(
            path: "v1/clubs",
            body: ClubMutationRequest(
                name: name,
                description: description,
                image: image,
                clientMutationId: UUID().uuidString
            ),
            response: APIClub.self,
            authenticated: true
        ).value
    }

    func updateClub(
        id: String,
        name: String? = nil,
        description: String?? = nil,
        image: String?? = nil,
        importCountingPolicy: ClubImportCountingPolicy?,
        importedReadingPointPolicy: ClubImportedReadingPointPolicy?
    ) async throws -> APIClub {
        try await client.patch(
            path: "v1/clubs/\(id)",
            body: ClubUpdateRequest(
                name: name,
                description: description,
                image: image,
                importCountingPolicy: importCountingPolicy,
                importedReadingPointPolicy: importedReadingPointPolicy,
                clientMutationId: UUID().uuidString
            ),
            response: APIClub.self,
            authenticated: true
        ).value
    }

    func club(id: String) async throws -> APIClub {
        try await client.get(
            path: "v1/clubs/\(id)",
            response: APIClub.self,
            authenticated: true
        ).value
    }

    func memberships(clubID: String) async throws -> [APIClubMembership] {
        try await client.get(
            path: "v1/clubs/\(clubID)/memberships",
            response: APIClubMembershipsResponse.self,
            authenticated: true
        ).value.memberships
    }

    func books(clubID: String) async throws -> [APIClubBook] {
        try await client.get(
            path: "v1/clubs/\(clubID)/club-books",
            response: APIClubBooksResponse.self,
            authenticated: true
        ).value.clubBooks
    }

    func createClubBook(clubID: String, externalID: String) async throws -> APIClubBook {
        try await client.post(
            path: "v1/clubs/\(clubID)/club-books",
            body: ClubBookMutationRequest(
                externalId: externalID,
                clientMutationId: UUID().uuidString
            ),
            response: APIClubBook.self,
            authenticated: true
        ).value
    }

    func createInvitation(clubID: String) async throws -> APIClubInvitation {
        try await client.post(
            path: "v1/clubs/\(clubID)/invitations",
            body: ClubInvitationRequest(clientMutationId: UUID().uuidString),
            response: APIClubInvitation.self,
            authenticated: true
        ).value
    }

    func readings(clubID: String) async throws -> [APIClubReading] {
        try await client.get(
            path: "v1/clubs/\(clubID)/readings",
            response: APIClubReadingsResponse.self,
            authenticated: true
        ).value.readings
    }

    func deleteClub(id: String) async throws {
        try await client.delete(
            path: "v1/clubs/\(id)",
            body: ClubCommandRequest(clientMutationId: UUID().uuidString),
            authenticated: true
        )
    }

    func promoteMembership(clubID: String, membershipID: String) async throws -> APIClubMembership {
        try await changeMembership(
            clubID: clubID,
            membershipID: membershipID,
            action: "promote"
        )
    }

    func demoteMembership(clubID: String, membershipID: String) async throws -> APIClubMembership {
        try await changeMembership(
            clubID: clubID,
            membershipID: membershipID,
            action: "demote"
        )
    }

    func removeMembership(clubID: String, membershipID: String) async throws {
        try await client.post(
            path: "v1/clubs/\(clubID)/memberships/\(membershipID)/remove",
            body: ClubCommandRequest(clientMutationId: UUID().uuidString),
            authenticated: true
        )
    }

    private func changeMembership(
        clubID: String,
        membershipID: String,
        action: String
    ) async throws -> APIClubMembership {
        try await client.post(
            path: "v1/clubs/\(clubID)/memberships/\(membershipID)/\(action)",
            body: ClubCommandRequest(clientMutationId: UUID().uuidString),
            response: APIClubMembership.self,
            authenticated: true
        ).value
    }

    func createClubReading(
        clubID: String,
        clubBookID: String,
        selection: ClubReadingSelection,
        readingRecordID: String? = nil
    ) async throws -> APIClubReading {
        try await client.post(
            path: "v1/clubs/\(clubID)/readings",
            body: ClubReadingRequest(
                selection: selection.rawValue,
                clubBookId: clubBookID,
                readingRecordId: readingRecordID,
                clientMutationId: UUID().uuidString
            ),
            response: APIClubReading.self,
            authenticated: true
        ).value
    }
}

enum ClubReadingSelection: String, Hashable, Sendable {
    case startNew = "start_new"
    case importExisting = "import_existing"
}

private struct ClubReadingRequest: Encodable {
    let selection: String
    let clubBookId: String
    let readingRecordId: String?
    let clientMutationId: String

    private enum CodingKeys: String, CodingKey {
        case selection, clubBookId, readingRecordId, clientMutationId
    }

    func encode(to encoder: Encoder) throws {
        var container = encoder.container(keyedBy: CodingKeys.self)
        try container.encode(selection, forKey: .selection)
        try container.encode(clubBookId, forKey: .clubBookId)
        try container.encodeIfPresent(readingRecordId, forKey: .readingRecordId)
        try container.encode(clientMutationId, forKey: .clientMutationId)
    }
}

// MARK: - Club list

/// Clubs the reader belongs to. There is no public directory: this is the reader's own
/// small reading room, with creation and invite-driven membership handled separately.
struct ClubsView: View {
    let store: LibraryStore

    @Environment(AppSettings.self) private var settings

    private var copy: BookclubCopy {
        BookclubCopy(language: settings.language)
    }

    var body: some View {
        BookclubPage(topPadding: 0, showsPattern: false) {
            Text(copy.clubsTitle)
                .bookclubText(.headlineLg)
                .foregroundStyle(BookclubColor.onSurface)

            if store.isLoading && store.clubs.isEmpty {
                ClubsLoadingState(label: copy.clubsLoading)
            } else if store.loadFailed && store.clubs.isEmpty {
                BookclubEmptyState(
                    title: copy.clubsLoadFailed,
                    message: copy.clubLoadFailed,
                    glyph: "wifi.exclamationmark",
                    accent: .sunset
                ) {
                    Button(copy.clubRetry) { Task { await store.reload() } }
                        .buttonStyle(BookclubButtonStyle(variant: .solid, size: .md))
                }
            } else if store.clubs.isEmpty {
                BookclubEmptyState(
                    title: copy.noClubsTitle,
                    message: copy.noClubsBody,
                    glyph: "person.2",
                    accent: .lagoon
                ) {
                    NavigationLink(value: AppRoute.createClub) {
                        Text(copy.clubsCreateAction)
                    }
                    .buttonStyle(BookclubButtonStyle(variant: .solid, size: .md))
                }
            } else {
                VStack(spacing: BookclubSpace.gutter) {
                    ForEach(store.clubs) { club in
                        NavigationLink(value: AppRoute.club(club.id)) {
                            ClubRow(club: club, copy: copy)
                        }
                        .buttonStyle(.plain)
                    }
                }

                NavigationLink(value: AppRoute.createClub) {
                    Text(copy.clubsCreateAction)
                }
                .buttonStyle(
                    BookclubButtonStyle(variant: .solid, size: .md, fullWidth: false)
                )
                .padding(.top, BookclubSpace.s1)
            }
        }
        .task { await store.loadIfNeeded() }
    }
}

private struct ClubsLoadingState: View {
    let label: String

    var body: some View {
        VStack(spacing: BookclubSpace.gutter) {
            ForEach(0..<3, id: \.self) { _ in
                HStack(spacing: BookclubSpace.gutter) {
                    RoundedRectangle(cornerRadius: BookclubRadius.cover, style: .continuous)
                        .fill(BookclubColor.surfaceContainerHigh)
                        .frame(
                            width: BookclubCover.Size.sm.width,
                            height: (BookclubCover.Size.sm.width * 1.5).rounded()
                        )

                    VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                        RoundedRectangle(cornerRadius: BookclubRadius.sm, style: .continuous)
                            .fill(BookclubColor.surfaceContainerHigh)
                            .frame(width: BookclubSpace.s6 * 2, height: BookclubSpace.stackSm)
                        RoundedRectangle(cornerRadius: BookclubRadius.sm, style: .continuous)
                            .fill(BookclubColor.surfaceContainerHigh)
                            .frame(width: BookclubSpace.s6 * 3, height: BookclubSpace.s1)
                    }
                    .frame(maxWidth: .infinity, alignment: .leading)
                }
                .padding(BookclubSpace.cardPadding)
                .background(BookclubColor.surfaceContainerLowest)
                .clipShape(RoundedRectangle(cornerRadius: BookclubRadius.card, style: .continuous))
            }
        }
        .redacted(reason: .placeholder)
        .accessibilityLabel(label)
    }
}

private struct ClubRow: View {
    let club: ClubSummary
    let copy: BookclubCopy

    private var stateLabel: String {
        switch club.state {
        case .open: return copy.clubOpen
        case .closed, .unknown: return copy.clubClosed
        }
    }

    var body: some View {
        BookclubCard(padding: BookclubSpace.cardPadding) {
            HStack(alignment: .top, spacing: BookclubSpace.gutter) {
                if let reading = club.reading {
                    BookclubCover(title: reading.book.title, url: reading.book.coverURL, size: .sm)
                } else {
                    BookclubCoverPlaceholder(size: .sm)
                }

                VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                    Text(club.name)
                        .bookclubText(.headlineSm)
                        .foregroundStyle(BookclubColor.onSurface)
                        .fixedSize(horizontal: false, vertical: true)

                    Text(
                        club.memberCount > 0
                            ? (club.isOwner
                                ? "\(copy.clubMemberCount(club.memberCount)) · \(copy.clubOwnerBadge)"
                                : copy.clubMemberCount(club.memberCount))
                            : stateLabel
                    )
                    .bookclubText(.labelSm)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)

                    if let reading = club.reading {
                        Text(reading.book.title)
                            .bookclubText(.bodyMd)
                            .foregroundStyle(BookclubColor.onSurfaceVariant)
                            .lineLimit(1)
                            .padding(.top, BookclubSpace.s1)
                    } else {
                        Text(copy.clubNoBookYet)
                            .bookclubText(.bodyMd)
                            .foregroundStyle(BookclubColor.onSurfaceVariant)
                            .padding(.top, BookclubSpace.s1)
                    }
                }
                .frame(maxWidth: .infinity, alignment: .leading)

                Image(systemName: "chevron.right")
                    .font(.system(size: 13, weight: .semibold))
                    .foregroundStyle(BookclubColor.outline)
                    .padding(.top, BookclubSpace.s1)
            }
            .frame(maxWidth: .infinity, alignment: .leading)
        }
    }
}

// MARK: - Create

struct CreateClubView: View {
    let store: LibraryStore
    var onCreated: ((String) -> Void)?

    @Environment(AppSettings.self) private var settings
    @Environment(\.dismiss) private var dismiss
    @FocusState private var focusedField: Field?
    @State private var name = ""
    @State private var description = ""
    @State private var pickedPhoto: PhotosPickerItem?
    @State private var clubImage: UIImage?
    @State private var clubImageReference: String?
    @State private var clubImageErrorMessage: String?
    @State private var isShowingAdvancedRules = false
    @State private var isShowingRulesInfo = false
    @State private var importCountingPolicy: ClubImportCountingPolicy?
    @State private var importedReadingPointPolicy: ClubImportedReadingPointPolicy?
    @State private var isSaving = false
    @State private var errorMessage: String?

    private enum Field { case name, description }
    private struct PolicyOption: Identifiable {
        let id: String
        let label: String
    }

    private var copy: BookclubCopy {
        BookclubCopy(language: settings.language)
    }

    var body: some View {
        BookclubPage(showsPattern: false) {
            Text(copy.clubCreateTitle)
                .bookclubText(.headlineLg)
                .foregroundStyle(BookclubColor.onSurface)

            Text(copy.clubCreateSubtitle)
                .bookclubText(.bodyLg)
                .foregroundStyle(BookclubColor.onSurfaceVariant)
                .fixedSize(horizontal: false, vertical: true)

            ClubImagePicker(
                copy: copy,
                selectedItem: $pickedPhoto,
                localImage: clubImage,
                remoteImage: nil,
                errorMessage: clubImageErrorMessage,
                onRemove: {
                    clubImage = nil
                    clubImageReference = nil
                    clubImageErrorMessage = nil
                }
            )

            BookclubField(
                label: copy.clubNameLabel,
                placeholder: copy.clubNamePlaceholder,
                text: $name,
                isFocused: focusedField == .name,
                errorMessage: name.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty
                    && errorMessage != nil ? copy.enterName : nil,
                textContentType: .name,
                submitLabel: .next,
                inputAutocapitalization: .sentences,
                onSubmit: { focusedField = .description }
            )
            .focused($focusedField, equals: .name)

            VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                Text(copy.clubDescriptionLabel)
                    .bookclubText(.labelBold)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)

                TextField(
                    "",
                    text: $description,
                    prompt: Text(copy.clubDescriptionPlaceholder)
                        .foregroundStyle(BookclubColor.outline),
                    axis: .vertical
                )
                    .bookclubText(.bodyMd)
                    .foregroundStyle(BookclubColor.onSurface)
                    .textInputAutocapitalization(.sentences)
                    .autocorrectionDisabled()
                    .lineLimit(4...6)
                    .focused($focusedField, equals: .description)
                    .submitLabel(.return)
                    .accessibilityLabel(copy.clubDescriptionLabel)
                    .padding(.horizontal, BookclubSpace.cardPadding)
                    .padding(.vertical, BookclubSpace.stackMd)
                    .frame(minHeight: BookclubSpace.controlHeight * 2, alignment: .topLeading)
                    .background(BookclubColor.surfaceContainerLowest)
                    .clipShape(RoundedRectangle(cornerRadius: BookclubRadius.input, style: .continuous))
                    .overlay {
                        RoundedRectangle(cornerRadius: BookclubRadius.input, style: .continuous)
                            .stroke(BookclubColor.outlineVariant, lineWidth: BookclubRadius.hairline)
                    }
            }

            advancedRules

            if let errorMessage {
                BookclubNotice(text: errorMessage, isError: true)
            }

            Button {
                Task { await save() }
            } label: {
                ZStack {
                    Text(copy.clubCreateSubmit)
                        .opacity(isSaving ? 0 : 1)

                    if isSaving {
                        ProgressView()
                            .tint(BookclubColor.onPrimary)
                            .accessibilityLabel(copy.clubCreateSubmit)
                    }
                }
            }
            .buttonStyle(BookclubButtonStyle(variant: .solid, size: .lg, isEnabled: !isSaving))
            .disabled(isSaving)
        }
        .navigationTitle(copy.clubCreateTitle)
        .navigationBarTitleDisplayMode(.inline)
        .sheet(isPresented: $isShowingRulesInfo) {
            ClubRulesInfoSheet(copy: copy)
        }
        .onChange(of: pickedPhoto) { _, item in
            guard item != nil else { return }
            Task { await loadClubImage(item) }
        }
    }

    private var advancedRules: some View {
        VStack(alignment: .leading, spacing: 0) {
            HStack(spacing: BookclubSpace.stackSm) {
                Button {
                    withAnimation(BookclubMotion.standard) {
                        isShowingAdvancedRules.toggle()
                    }
                } label: {
                    HStack(spacing: BookclubSpace.stackSm) {
                        VStack(alignment: .leading, spacing: 2) {
                            Text(copy.clubRulesTitle)
                                .bookclubText(.labelBold)
                                .foregroundStyle(BookclubColor.onSurface)

                            Text(copy.clubRulesSubtitle)
                                .bookclubText(.labelSm)
                                .foregroundStyle(BookclubColor.onSurfaceVariant)
                                .fixedSize(horizontal: false, vertical: true)
                        }

                        Spacer(minLength: 0)

                        Text(copy.clubRulesOptional)
                            .bookclubText(.labelSm)
                            .foregroundStyle(BookclubColor.onSurfaceVariant)

                        Image(systemName: isShowingAdvancedRules ? "chevron.up" : "chevron.down")
                            .font(.system(size: 13, weight: .semibold))
                            .foregroundStyle(BookclubColor.outline)
                    }
                    .frame(maxWidth: .infinity, minHeight: BookclubSpace.tapTarget, alignment: .leading)
                    .contentShape(Rectangle())
                }
                .buttonStyle(.plain)

                Button {
                    isShowingRulesInfo = true
                } label: {
                    Image(systemName: "info.circle")
                        .font(.system(size: 19, weight: .medium))
                        .foregroundStyle(BookclubColor.primary)
                        .frame(width: BookclubSpace.tapTarget, height: BookclubSpace.tapTarget)
                }
                .buttonStyle(BookclubPressStyle())
                .accessibilityLabel(copy.clubRulesInfoTitle)
            }

            if isShowingAdvancedRules {
                Rectangle()
                    .fill(BookclubColor.outlineVariant.opacity(0.6))
                    .frame(height: BookclubRadius.hairline)

                VStack(alignment: .leading, spacing: BookclubSpace.stackMd) {
                    policyPicker(
                        title: copy.clubRuleImportLabel,
                        selectedLabel: importCountingPolicyLabel,
                        options: ClubImportCountingPolicy.allCases.map { policy in
                            PolicyOption(id: policy.rawValue, label: importCountingPolicyLabel(for: policy))
                        },
                        selectedID: importCountingPolicy?.rawValue
                    ) { id in
                        importCountingPolicy = ClubImportCountingPolicy(rawValue: id)
                    } onDefault: {
                        importCountingPolicy = nil
                    }

                    policyPicker(
                        title: copy.clubRulePointsLabel,
                        selectedLabel: importedReadingPointPolicyLabel,
                        options: ClubImportedReadingPointPolicy.allCases.map { policy in
                            PolicyOption(
                                id: policy.rawValue,
                                label: importedReadingPointPolicyLabel(for: policy)
                            )
                        },
                        selectedID: importedReadingPointPolicy?.rawValue
                    ) { id in
                        importedReadingPointPolicy = ClubImportedReadingPointPolicy(rawValue: id)
                    } onDefault: {
                        importedReadingPointPolicy = nil
                    }
                }
                .padding(.top, BookclubSpace.stackMd)
            }
        }
        .padding(.horizontal, BookclubSpace.cardPadding)
        .padding(.vertical, BookclubSpace.stackSm)
        .background(BookclubColor.surfaceContainerLowest)
        .clipShape(RoundedRectangle(cornerRadius: BookclubRadius.card, style: .continuous))
        .bookclubShadow(.level1)
    }

    private var importCountingPolicyLabel: String {
        importCountingPolicy.map { importCountingPolicyLabel(for: $0) } ?? copy.clubRulesUseDefault
    }

    private func importCountingPolicyLabel(for policy: ClubImportCountingPolicy) -> String {
        switch policy {
        case .forbidden: return copy.clubRuleImportForbidden
        case .afterImport: return copy.clubRuleImportAfterImport
        case .fullRecord: return copy.clubRuleImportFullRecord
        }
    }

    private var importedReadingPointPolicyLabel: String {
        importedReadingPointPolicy.map { importedReadingPointPolicyLabel(for: $0) }
            ?? copy.clubRulesUseDefault
    }

    private func importedReadingPointPolicyLabel(
        for policy: ClubImportedReadingPointPolicy
    ) -> String {
        switch policy {
        case .eligible: return copy.clubRulePointsEligible
        case .notEligible: return copy.clubRulePointsNotEligible
        }
    }

    private func policyPicker(
        title: String,
        selectedLabel: String,
        options: [PolicyOption],
        selectedID: String?,
        onSelect: @escaping (String) -> Void,
        onDefault: @escaping () -> Void
    ) -> some View {
        VStack(alignment: .leading, spacing: BookclubSpace.s1) {
            HStack(spacing: BookclubSpace.stackSm) {
                Text(title)
                    .bookclubText(.labelBold)
                    .foregroundStyle(BookclubColor.onSurface)

                Spacer(minLength: 0)

                Text(selectedLabel)
                    .bookclubText(.labelSm)
                    .foregroundStyle(BookclubColor.primary)
                    .lineLimit(1)
            }

            ScrollView(.horizontal, showsIndicators: false) {
                HStack(spacing: BookclubSpace.s1) {
                    BookclubChip(
                        label: copy.clubRulesUseDefault,
                        isSelected: selectedID == nil,
                        action: onDefault
                    )

                    ForEach(options) { option in
                        BookclubChip(
                            label: option.label,
                            isSelected: selectedID == option.id,
                            action: { onSelect(option.id) }
                        )
                    }
                }
            }
            .scrollClipDisabled()
        }
    }

    private func save() async {
        let trimmedName = name.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !trimmedName.isEmpty else {
            errorMessage = copy.enterName
            focusedField = .name
            return
        }

        isSaving = true
        errorMessage = nil
        defer { isSaving = false }

        do {
            let summary = try await store.createClub(
                name: trimmedName,
                description: description.trimmingCharacters(in: .whitespacesAndNewlines).nilIfEmpty,
                image: clubImageReference,
                importCountingPolicy: importCountingPolicy,
                importedReadingPointPolicy: importedReadingPointPolicy
            )
            guard let summary else {
                errorMessage = copy.clubCreateFailed
                return
            }
            if let clubImage {
                ClubImageCache.shared.insert(clubImage, for: summary.id)
            }
            if let onCreated {
                // The shell owns the navigation path. Updating it directly avoids a
                // dismiss-and-push race that can leave the detail screen empty.
                onCreated(summary.id)
            } else {
                dismiss()
            }
        } catch {
            errorMessage = copy.clubCreateFailed
        }
    }

    private func loadClubImage(_ item: PhotosPickerItem?) async {
        defer { pickedPhoto = nil }
        guard let item else { return }

        do {
            guard let data = try await item.loadTransferable(type: Data.self) else {
                clubImageErrorMessage = copy.clubImageFailed
                return
            }
            guard let image = UIImage(data: data) else {
                clubImageErrorMessage = copy.clubImageFailed
                return
            }
            clubImageReference = try settings.imageReference(data)
            clubImage = image
            clubImageErrorMessage = nil
        } catch let error as ProfileImageError {
            switch error {
            case .tooLarge:
                clubImageErrorMessage = copy.clubImageTooLarge
            case .unreadable:
                clubImageErrorMessage = copy.clubImageFailed
            }
        } catch {
            clubImageErrorMessage = copy.clubImageFailed
        }
    }
}

private struct ClubImagePicker: View {
    let copy: BookclubCopy
    @Binding var selectedItem: PhotosPickerItem?
    let localImage: UIImage?
    let remoteImage: String?
    let errorMessage: String?
    let onRemove: () -> Void

    private var remoteUIImage: UIImage? { remoteImage?.bookclubImage }
    private var remoteURL: URL? { remoteImage?.bookclubImageURL }
    private var hasImage: Bool { localImage != nil || remoteImage != nil }

    var body: some View {
        let pickerTitle = hasImage ? copy.clubImageChange : copy.clubImageAdd

        BookclubCard(padding: BookclubSpace.cardPadding) {
            HStack(alignment: .center, spacing: BookclubSpace.gutter) {
                preview
                    .frame(width: BookclubSpace.controlHeight, height: BookclubSpace.controlHeight)
                    .clipShape(RoundedRectangle(cornerRadius: BookclubRadius.sm, style: .continuous))

                VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                    Text(copy.clubImageLabel)
                        .bookclubText(.labelBold)
                        .foregroundStyle(BookclubColor.onSurface)

                    Text(copy.clubImageSubtitle)
                        .bookclubText(.labelSm)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)
                        .fixedSize(horizontal: false, vertical: true)

                    HStack(spacing: BookclubSpace.stackSm) {
                        PhotosPicker(selection: $selectedItem, matching: .images, photoLibrary: .shared()) {
                            ClubPhotoPickerLabel(
                                title: pickerTitle
                            )
                        }

                        if hasImage {
                            Button(copy.clubImageRemove, action: onRemove)
                                .bookclubText(.labelSm)
                                .foregroundStyle(BookclubColor.onSurfaceVariant)
                                .frame(minHeight: BookclubSpace.tapTarget)
                        }
                    }
                }
                .frame(maxWidth: .infinity, alignment: .leading)
            }

            if let errorMessage {
                Text(errorMessage)
                    .bookclubText(.labelSm)
                    .foregroundStyle(BookclubColor.error)
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .padding(.top, BookclubSpace.stackSm)
            }
        }
    }

    @ViewBuilder
    private var preview: some View {
        if let localImage {
            Image(uiImage: localImage)
                .resizable()
                .scaledToFill()
        } else if let remoteUIImage {
            Image(uiImage: remoteUIImage)
                .resizable()
                .scaledToFill()
        } else if let remoteURL {
            BookclubCachedRemoteImage(url: remoteURL) { image in
                Image(uiImage: image)
                    .resizable()
                    .scaledToFill()
            } placeholder: {
                previewPlaceholder
            } failure: {
                previewPlaceholder
            }
        } else {
            previewPlaceholder
        }
    }

    private var previewPlaceholder: some View {
        Image(systemName: "photo.on.rectangle.angled")
            .font(.system(size: 19, weight: .medium))
            .foregroundStyle(BookclubColor.primary)
            .frame(maxWidth: .infinity, maxHeight: .infinity)
            .background(BookclubColor.primaryTint10)
    }
}

private struct ClubPhotoPickerLabel: View {
    let title: String

    var body: some View {
        Text(title)
            .bookclubText(.labelBold)
            .foregroundStyle(BookclubColor.primary)
            .frame(minHeight: BookclubSpace.tapTarget)
            .contentShape(Rectangle())
    }
}

private struct ClubRulesInfoSheet: View {
    let copy: BookclubCopy

    @Environment(\.dismiss) private var dismiss

    var body: some View {
        NavigationStack {
            BookclubPage(topPadding: BookclubSpace.s2, showsPattern: false) {
                BookclubCard(
                    padding: BookclubSpace.cardPaddingLg
                ) {
                    VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                        ClubColorMark(icon: "slider.horizontal.3")

                        Text(copy.clubRulesInfoTitle)
                            .bookclubText(.headlineMd)
                            .foregroundStyle(BookclubColor.onSurface)

                        Text(copy.clubRulesInfoIntro)
                            .bookclubText(.bodyMd)
                            .foregroundStyle(BookclubColor.onSurfaceVariant)
                            .fixedSize(horizontal: false, vertical: true)
                    }
                    .frame(maxWidth: .infinity, alignment: .leading)
                }

                ClubRulesInfoBlock(
                    icon: "arrow.down.to.line",
                    title: copy.clubRuleImportInfoTitle,
                    description: copy.clubRuleImportInfoBody,
                    details: [
                        copy.clubRuleImportForbiddenInfo,
                        copy.clubRuleImportAfterImportInfo,
                        copy.clubRuleImportFullRecordInfo
                    ]
                )

                ClubRulesInfoBlock(
                    icon: "sparkles",
                    title: copy.clubRulePointsInfoTitle,
                    description: copy.clubRulePointsInfoBody,
                    details: [
                        copy.clubRulePointsEligibleInfo,
                        copy.clubRulePointsNotEligibleInfo
                    ]
                )
            }
            .navigationTitle(copy.clubRulesInfoTitle)
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .topBarTrailing) {
                    Button(copy.cancelAction) { dismiss() }
                        .bookclubText(.labelBold)
                        .foregroundStyle(BookclubColor.primary)
                }
            }
        }
    }
}

private struct ClubRulesInfoBlock: View {
    let icon: String
    let title: String
    let description: String
    let details: [String]

    var bodyView: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackMd) {
            HStack(spacing: BookclubSpace.stackSm) {
                Image(systemName: icon)
                    .font(.system(size: 17, weight: .medium))
                    .foregroundStyle(BookclubColor.primary)
                    .frame(width: BookclubSpace.tapTarget, height: BookclubSpace.tapTarget)
                    .background(BookclubColor.primaryTint10)
                    .clipShape(RoundedRectangle(cornerRadius: BookclubRadius.sm, style: .continuous))

                Text(title)
                    .bookclubText(.headlineSm)
                    .foregroundStyle(BookclubColor.onSurface)
            }

            Text(description)
                .bookclubText(.bodyMd)
                .foregroundStyle(BookclubColor.onSurfaceVariant)
                .fixedSize(horizontal: false, vertical: true)

            VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                ForEach(details, id: \.self) { detail in
                    HStack(alignment: .top, spacing: BookclubSpace.stackSm) {
                        Image(systemName: "checkmark")
                            .font(.system(size: 12, weight: .bold))
                            .foregroundStyle(BookclubColor.primary)
                            .padding(.top, 3)

                        Text(detail)
                            .bookclubText(.bodyMd)
                            .foregroundStyle(BookclubColor.onSurface)
                            .fixedSize(horizontal: false, vertical: true)
                    }
                }
            }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }

    var body: some View {
        BookclubCard(padding: BookclubSpace.cardPaddingLg) {
            bodyView
        }
    }
}

// MARK: - Detail

struct ClubDetailView: View {
    let clubID: String
    let store: LibraryStore
    let service: ClubService
    let bookSearchService: BookSearchService

    @Environment(AppSettings.self) private var settings
    @Environment(\.dismiss) private var dismiss
    @State private var club: APIClub?
    @State private var memberships: [APIClubMembership] = []
    @State private var books: [APIClubBook] = []
    @State private var readings: [APIClubReading] = []
    @State private var isLoading = false
    @State private var errorMessage: String?
    @State private var isShowingBookPicker = false
    @State private var isShowingInvite = false
    @State private var isShowingSettings = false
    @State private var readingSetupBook: APIClubBook?
    @State private var selectedMembership: APIClubMembership?

    private var copy: BookclubCopy {
        BookclubCopy(language: settings.language)
    }

    private var canManage: Bool {
        ClubAccess.canManage(role: club?.viewerMembership?.role)
    }

    private var canViewReadingHistory: Bool {
        ClubAccess.canViewReadingHistory(role: club?.viewerMembership?.role)
    }

    var body: some View {
        BookclubPage(topPadding: 0, showsPattern: false) {
            if club == nil && errorMessage == nil {
                ClubDetailLoadingState(label: copy.clubLoading)
            } else if let club {
                detailContent(club)
            } else if let errorMessage {
                BookclubEmptyState(
                    title: copy.clubLoadFailedTitle,
                    message: errorMessage,
                    glyph: "person.2",
                    accent: .lagoon
                ) {
                    Button(copy.clubRetry) { Task { await load() } }
                        .buttonStyle(BookclubButtonStyle(variant: .solid, size: .md))
                }
            }
        }
        .navigationTitle(club?.name ?? copy.clubsTitle)
        .navigationBarTitleDisplayMode(.inline)
        .task(id: clubID) { await load() }
        .refreshable { await load() }
    }

    @ViewBuilder
    private func detailContent(_ club: APIClub) -> some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackMd) {
            ClubHeaderCard(
                club: club,
                copy: copy,
                memberCount: memberships.filter { $0.state == "active" }.count,
                onAddBook: { isShowingBookPicker = true },
                onInvite: { isShowingInvite = true },
                onSettings: { isShowingSettings = true }
            )

            ClubBooks(
                club: club,
                books: books,
                readings: readings,
                store: store,
                copy: copy,
                onStartReading: { readingSetupBook = $0 }
            )

            ClubSectionHeader(title: copy.clubCompetitionTitle)
            ClubCompetition(
                books: books,
                readings: readings,
                memberships: memberships,
                copy: copy
            )

            ClubSectionHeader(title: copy.clubMembersTitle)
            if memberships.isEmpty {
                ClubDetailEmptyRow(glyph: "person.2", text: copy.clubNoMembers)
            } else {
                BookclubCard(padding: 0) {
                    ForEach(Array(memberships.enumerated()), id: \.element.id) { index, membership in
                        ClubMemberRow(
                            membership: membership,
                            copy: copy,
                            isManageable: canManage,
                            onSelect: { selectedMembership = membership }
                        )
                        if index < memberships.count - 1 { BookclubRowDivider() }
                    }
                }
            }

            if canViewReadingHistory {
                ClubSectionHeader(title: copy.clubReadingsTitle)
                if readings.isEmpty {
                    ClubDetailEmptyRow(glyph: "book.pages", text: copy.clubNoReadings)
                } else {
                    VStack(spacing: BookclubSpace.s1) {
                        ForEach(readings) { reading in
                            ClubReadingRow(
                                reading: reading,
                                book: books.first { $0.id == reading.clubBookId },
                                memberName: memberships.first { $0.id == reading.clubMembershipId }?.user?.name,
                                copy: copy
                            )
                        }
                    }
                }
            }
        }
        .sheet(isPresented: $isShowingBookPicker) {
            ClubBookPickerView(
                clubID: clubID,
                service: service,
                searchService: bookSearchService,
                existingBookIDs: Set(books.map { $0.book.id })
            ) { book in
                books.insert(book, at: 0)
            }
        }
        .sheet(isPresented: $isShowingInvite) {
            ClubInviteSheet(clubID: clubID, clubName: club.name, service: service)
        }
        .sheet(isPresented: $isShowingSettings) {
            ClubSettingsView(club: club, service: service) { updated in
                self.club = updated
            } onDeleted: {
                store.removeClub(id: club.id)
                dismiss()
            }
        }
        .sheet(item: $readingSetupBook) { book in
            ClubReadingSetupSheet(
                clubID: clubID,
                book: book,
                service: service,
                bookSearchService: bookSearchService,
                store: store,
                copy: copy
            ) { reading in
                readings.removeAll { $0.id == reading.id }
                readings.insert(reading, at: 0)
            }
        }
        .sheet(item: $selectedMembership) { membership in
            ClubMemberActionsSheet(
                clubID: clubID,
                membership: membership,
                service: service,
                copy: copy
            ) { updatedMembership in
                if let updatedMembership {
                    if let index = self.memberships.firstIndex(where: { $0.id == updatedMembership.id }) {
                        self.memberships[index] = updatedMembership
                    }
                } else {
                    self.memberships.removeAll { $0.id == membership.id }
                }
            }
        }
    }

    private func load() async {
        isLoading = true
        errorMessage = nil
        defer { isLoading = false }

        do {
            async let club = service.club(id: clubID)
            async let memberships = service.memberships(clubID: clubID)
            async let books = service.books(clubID: clubID)
            async let readings = service.readings(clubID: clubID)
            self.club = try await club
            self.memberships = try await memberships
            self.books = try await books
            self.readings = try await readings
        } catch is CancellationError {
            return
        } catch {
            errorMessage = copy.clubLoadFailed
        }
    }
}

private struct ClubHeaderCard: View {
    let club: APIClub
    let copy: BookclubCopy
    let memberCount: Int
    let onAddBook: () -> Void
    let onInvite: () -> Void
    let onSettings: () -> Void

    private var canManage: Bool { ClubAccess.canManage(role: club.viewerMembership?.role) }

    private var localImage: UIImage? {
        ClubImageCache.shared.image(for: club.id) ?? club.image?.bookclubImage
    }
    private var remoteImageURL: URL? { club.image?.bookclubImageURL }

    var body: some View {
        VStack(spacing: 0) {
            artwork

            VStack(alignment: .leading, spacing: BookclubSpace.stackMd) {
                HStack(alignment: .top, spacing: BookclubSpace.gutter) {
                    HStack(alignment: .center, spacing: BookclubSpace.gutter) {
                        Image(systemName: "person.3.fill")
                            .bookclubText(.labelBold)
                            .foregroundStyle(BookclubColor.primary)
                            .frame(width: BookclubSpace.s6, height: BookclubSpace.s6)
                            .background(BookclubColor.primaryTint10)
                            .clipShape(RoundedRectangle(cornerRadius: BookclubRadius.sm, style: .continuous))

                        VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                            Text(club.name)
                                .bookclubText(.headlineLg)
                                .foregroundStyle(BookclubColor.onSurface)
                                .fixedSize(horizontal: false, vertical: true)

                            HStack(spacing: BookclubSpace.stackSm) {
                                stateBadge

                                Text(copy.clubMemberCount(memberCount))
                                    .bookclubText(.labelSm)
                                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                            }
                        }
                    }
                    .frame(maxWidth: .infinity, alignment: .leading)

                    HStack(spacing: BookclubSpace.s1) {
                        Button(action: onAddBook) {
                            Image(systemName: "plus")
                                .bookclubText(.labelBold)
                                .foregroundStyle(BookclubColor.primary)
                                .frame(width: BookclubSpace.tapTarget, height: BookclubSpace.tapTarget)
                                .background(BookclubColor.surface)
                                .clipShape(Circle())
                        }
                        .buttonStyle(BookclubPressStyle())
                        .accessibilityLabel(copy.clubAddBookAction)

                        if canManage {
                            Button(action: onSettings) {
                                Image(systemName: "gearshape")
                                    .bookclubText(.labelBold)
                                    .foregroundStyle(BookclubColor.primary)
                                    .frame(width: BookclubSpace.tapTarget, height: BookclubSpace.tapTarget)
                                    .background(BookclubColor.surface)
                                    .clipShape(Circle())
                            }
                            .buttonStyle(BookclubPressStyle())
                            .accessibilityLabel(copy.clubSettingsAction)

                            Button(action: onInvite) {
                                Image(systemName: "person.badge.plus")
                                    .bookclubText(.labelBold)
                                    .foregroundStyle(BookclubColor.primary)
                                    .frame(width: BookclubSpace.tapTarget, height: BookclubSpace.tapTarget)
                                    .background(BookclubColor.surface)
                                    .clipShape(Circle())
                            }
                            .buttonStyle(BookclubPressStyle())
                            .accessibilityLabel(copy.clubInviteAction)
                        }
                    }
                }

                if let description = club.description, !description.isEmpty {
                    Text(description)
                        .bookclubText(.bodyMd)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)
                        .fixedSize(horizontal: false, vertical: true)
                }
            }
            .padding(BookclubSpace.cardPaddingLg)
            .frame(maxWidth: .infinity, alignment: .leading)
            .background(BookclubColor.surfaceContainerLowest)
        }
        .background(BookclubColor.surfaceContainerLowest)
        .clipShape(RoundedRectangle(cornerRadius: BookclubRadius.card, style: .continuous))
        .bookclubShadow(.level1)
        .padding(.horizontal, -BookclubSpace.containerMargin)
        .frame(maxWidth: .infinity, alignment: .leading)
    }

    @ViewBuilder
    private var artwork: some View {
        if let localImage {
            Image(uiImage: localImage)
                .resizable()
                .scaledToFill()
                .frame(maxWidth: .infinity)
                .frame(height: BookclubSpace.s6 * 5)
                .clipped()
        } else if let remoteImageURL {
            BookclubCachedRemoteImage(url: remoteImageURL) { image in
                Image(uiImage: image)
                    .resizable()
                    .scaledToFill()
            } placeholder: {
                placeholderArtwork
            } failure: {
                placeholderArtwork
            }
            .frame(maxWidth: .infinity)
            .frame(height: BookclubSpace.s6 * 5)
            .clipped()
        } else {
            placeholderArtwork
                .frame(maxWidth: .infinity)
                .frame(height: BookclubSpace.s6 * 5)
        }
    }

    private var placeholderArtwork: some View {
        ZStack {
            BookclubColor.primaryTint10

            Image(systemName: "person.3.fill")
                .bookclubText(.displayLg)
                .foregroundStyle(BookclubColor.primary)
                .accessibilityHidden(true)
        }
    }

    private var stateBadge: some View {
        HStack(spacing: BookclubSpace.s1) {
            Image(systemName: club.state == .open ? "lock.open" : "lock")
            Text(club.state == .open ? copy.clubOpen : copy.clubClosed)
        }
        .bookclubText(.labelSm)
        .fontWeight(.bold)
        .foregroundStyle(BookclubColor.primary)
        .padding(.horizontal, BookclubSpace.stackSm)
        .padding(.vertical, BookclubSpace.s1)
        .background(BookclubColor.primaryTint10)
        .clipShape(Capsule())
    }
}

private struct ClubBooks: View {
    let club: APIClub
    let books: [APIClubBook]
    let readings: [APIClubReading]
    let store: LibraryStore
    let copy: BookclubCopy
    let onStartReading: (APIClubBook) -> Void

    private var orderedBooks: [APIClubBook] {
        books.sorted { left, right in
            bookRank(left) < bookRank(right)
        }
    }

    var body: some View {
        if books.isEmpty {
            ClubDetailEmptyRow(glyph: "book.closed", text: copy.clubNoBooks)
        } else {
            VStack(spacing: BookclubSpace.gutter) {
                ForEach(orderedBooks) { book in
                    ClubBookRow(
                        club: club,
                        book: book,
                        readings: readings,
                        store: store,
                        copy: copy,
                        activeReaderCount: activeReaderCounts[book.id] ?? 0,
                        isMostRead: leadingBookID == book.id,
                        onStartReading: onStartReading
                    )
                }
            }
        }
    }

    private func bookRank(_ book: APIClubBook) -> Int {
        switch book.state {
        case "available": return 0
        case "active": return 0
        case "archived": return 2
        default: return 1
        }
    }

    private var activeReaderCounts: [String: Int] {
        Dictionary(grouping: readings.filter { $0.outcome == nil }, by: \.clubBookId)
            .mapValues { $0.count }
    }

    private var leadingBookID: String? {
        activeReaderCounts.max {
            if $0.value == $1.value {
                return $0.key > $1.key
            }
            return $0.value < $1.value
        }?.key
    }
}

private struct ClubBookRow: View {
    let club: APIClub
    let book: APIClubBook
    let readings: [APIClubReading]
    let store: LibraryStore
    let copy: BookclubCopy
    let activeReaderCount: Int
    let isMostRead: Bool
    let onStartReading: (APIClubBook) -> Void

    private var ownReadings: [APIClubReading] {
        readings.filter {
            $0.clubMembershipId == club.viewerMembership?.id && $0.clubBookId == book.id
        }
        .sorted { ($0.startedAt ?? "") > ($1.startedAt ?? "") }
    }

    private var activeReading: APIClubReading? {
        ownReadings.first { $0.outcome == nil }
    }

    private var latestReading: APIClubReading? { ownReadings.first }

    private var localBook: LibraryBook? {
        store.books.first {
            $0.book.id == book.book.id ||
                ($0.book.externalId != nil && $0.book.externalId == book.book.externalId)
        }
    }

    private var statusLabel: String {
        if book.state == "archived" { return copy.clubArchivedBook }
        if activeReading != nil { return copy.clubReadingNow }
        if let latestReading, latestReading.outcome != nil { return copy.clubReadingFinished }
        return copy.clubBookNotStarted
    }

    private var startActionLabel: String {
        latestReading == nil ? copy.clubStartReading : copy.clubReadAgain
    }

    var body: some View {
        if let localBook, activeReading != nil {
            NavigationLink(value: AppRoute.book(localBook.id)) {
                cardContent
            }
            .buttonStyle(BookclubPressStyle())
            .accessibilityHint(copy.clubYouAreReading)
        } else {
            cardContent
        }
    }

    private var cardContent: some View {
        BookclubCard(padding: BookclubSpace.cardPadding) {
            VStack(alignment: .leading, spacing: BookclubSpace.stackMd) {
                HStack(alignment: .top, spacing: BookclubSpace.gutter) {
                    BookclubCover(title: book.book.title, url: book.book.coverURL, size: .md)

                    VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                        Text(book.book.title)
                            .bookclubText(.headlineSm)
                            .foregroundStyle(BookclubColor.onSurface)
                            .fixedSize(horizontal: false, vertical: true)

                        Text(book.book.authorLine)
                            .bookclubText(.labelSm)
                            .foregroundStyle(BookclubColor.onSurfaceVariant)
                            .lineLimit(2)

                        Text(statusLabel)
                            .bookclubText(.labelBold)
                            .foregroundStyle(BookclubColor.primary)
                            .padding(.top, BookclubSpace.s1)
                    }
                    .frame(maxWidth: .infinity, alignment: .leading)
                }

                if activeReaderCount > 0 || activeReading != nil || isMostRead {
                    ClubBookSignals(
                        copy: copy,
                        activeReaderCount: activeReaderCount,
                        isReading: activeReading != nil,
                        isMostRead: isMostRead
                    )
                }

                actionView
            }
            .frame(maxWidth: .infinity, alignment: .leading)
        }
    }

    @ViewBuilder
    private var actionView: some View {
        if activeReading == nil, book.state != "archived" {
            Button {
                onStartReading(book)
            } label: {
                Label(startActionLabel, systemImage: "book.closed")
            }
            .buttonStyle(BookclubButtonStyle(variant: .tonal, size: .sm, fullWidth: false))
        }
    }
}

private struct ClubBookSignals: View {
    let copy: BookclubCopy
    let activeReaderCount: Int
    let isReading: Bool
    let isMostRead: Bool

    var body: some View {
        ViewThatFits(in: .horizontal) {
            HStack(spacing: BookclubSpace.stackMd) {
                signals
            }

            VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                signals
            }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }

    @ViewBuilder
    private var signals: some View {
        if isReading {
            ClubBookSignal(
                text: copy.clubYouAreReading,
                systemImage: "book.pages",
                tint: BookclubColor.primary
            )
        }

        if activeReaderCount > 0 {
            ClubBookSignal(
                text: copy.clubReadingNowCount(activeReaderCount),
                systemImage: "person.2",
                tint: BookclubColor.onSurfaceVariant
            )
        }

        if isMostRead {
            ClubBookSignal(
                text: copy.clubMostReaders,
                systemImage: "flame.fill",
                tint: BookclubColor.primary
            )
        }
    }
}

private struct ClubBookSignal: View {
    let text: String
    let systemImage: String
    let tint: Color

    var body: some View {
        Label(text, systemImage: systemImage)
            .bookclubText(.labelSm)
            .foregroundStyle(tint)
            .lineLimit(1)
            .fixedSize(horizontal: true, vertical: false)
    }
}

private struct ClubCompetition: View {
    let books: [APIClubBook]
    let readings: [APIClubReading]
    let memberships: [APIClubMembership]
    let copy: BookclubCopy

    private var activeReadings: [APIClubReading] {
        readings
            .filter { $0.outcome == nil && $0.clubBookId == leadingBookID }
            .sorted { ($0.trackedPages ?? 0) > ($1.trackedPages ?? 0) }
    }

    private var leadingBookID: String? {
        Dictionary(grouping: readings.filter { $0.outcome == nil }, by: \.clubBookId)
            .max {
                if $0.value.count == $1.value.count {
                    return $0.key > $1.key
                }
                return $0.value.count < $1.value.count
            }?.key
    }

    var body: some View {
        if activeReadings.isEmpty {
            ClubDetailEmptyRow(glyph: "trophy", text: copy.clubCompetitionEmpty)
        } else {
            BookclubCard(padding: 0) {
                VStack(alignment: .leading, spacing: 0) {
                    HStack(alignment: .top, spacing: BookclubSpace.gutter) {
                        ClubColorMark(icon: "trophy.fill")

                        VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                            Text(leadingBookTitle)
                                .bookclubText(.headlineSm)
                                .foregroundStyle(BookclubColor.onSurface)

                            Text(copy.clubCompetitionSubtitle)
                                .bookclubText(.labelSm)
                                .foregroundStyle(BookclubColor.onSurfaceVariant)
                                .fixedSize(horizontal: false, vertical: true)
                        }
                        .frame(maxWidth: .infinity, alignment: .leading)
                    }
                    .padding(BookclubSpace.cardPaddingLg)

                    ForEach(Array(activeReadings.enumerated()), id: \.element.id) { index, reading in
                        ClubCompetitionRow(
                            rank: index + 1,
                            reading: reading,
                            membership: memberships.first { $0.id == reading.clubMembershipId },
                            copy: copy
                        )
                        if index < activeReadings.count - 1 {
                            BookclubRowDivider()
                        }
                    }
                }
            }
        }
    }

    private var leadingBookTitle: String {
        books.first { $0.id == leadingBookID }?.book.title ?? copy.clubCompetitionTitle
    }
}

private struct ClubCompetitionRow: View {
    let rank: Int
    let reading: APIClubReading
    let membership: APIClubMembership?
    let copy: BookclubCopy

    private var memberName: String {
        membership?.user?.name ?? copy.clubMemberFallback
    }

    var body: some View {
        HStack(spacing: BookclubSpace.gutter) {
            Text(rank.formatted())
                .bookclubText(.labelBold)
                .foregroundStyle(rank == 1 ? BookclubColor.primary : BookclubColor.onSurfaceVariant)
                .frame(width: BookclubSpace.stackMd, alignment: .leading)

            BookclubAvatar(
                image: nil,
                remoteImage: membership?.user?.image?.bookclubImage,
                remoteURL: membership?.user?.image?.bookclubImageURL,
                name: memberName,
                size: BookclubSpace.tapTarget
            )

            VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                Text(memberName)
                    .bookclubText(.bodyMd)
                    .foregroundStyle(BookclubColor.onSurface)
            }
            .frame(maxWidth: .infinity, alignment: .leading)

            Text(copy.clubPages(reading.trackedPages ?? 0))
                .bookclubText(.labelBold)
                .foregroundStyle(BookclubColor.onSurface)
                .monospacedDigit()
        }
        .padding(.horizontal, BookclubSpace.cardPaddingLg)
        .padding(.vertical, BookclubSpace.stackSm)
    }
}

private struct ClubReadingSetupSheet: View {
    let clubID: String
    let book: APIClubBook
    let service: ClubService
    let bookSearchService: BookSearchService
    let store: LibraryStore
    let copy: BookclubCopy
    let onStarted: (APIClubReading) -> Void

    @Environment(\.dismiss) private var dismiss
    @State private var isSaving = false
    @State private var errorMessage: String?

    private var currentBook: LibraryBook? {
        store.books.first {
            $0.book.id == book.book.id ||
                ($0.book.externalId != nil && $0.book.externalId == book.book.externalId)
        }
    }

    var body: some View {
        NavigationStack {
            BookclubPage(topPadding: BookclubSpace.s2, showsPattern: false) {
                HStack(alignment: .top, spacing: BookclubSpace.gutter) {
                    BookclubCover(title: book.book.title, url: book.book.coverURL, size: .lg)

                    VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                        Text(book.book.title)
                            .bookclubText(.headlineMd)
                            .foregroundStyle(BookclubColor.onSurface)

                        Text(book.book.authorLine)
                            .bookclubText(.bodyMd)
                            .foregroundStyle(BookclubColor.onSurfaceVariant)
                            .lineLimit(2)
                    }
                    .frame(maxWidth: .infinity, alignment: .leading)
                }

                Text(copy.clubReadingSetupSubtitle)
                    .bookclubText(.bodyLg)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                    .fixedSize(horizontal: false, vertical: true)

                if let errorMessage {
                    BookclubNotice(text: errorMessage, isError: true)
                }

                VStack(spacing: BookclubSpace.stackSm) {
                    Button {
                        Task { await start(selection: .startNew, readingRecordID: nil) }
                    } label: {
                        Label(copy.clubStartFresh, systemImage: "sparkles")
                    }
                    .buttonStyle(BookclubButtonStyle(variant: .solid, size: .lg))
                    .disabled(isSaving)

                    if let recordID = currentBook?.record?.id {
                        Button {
                            Task { await start(selection: .importExisting, readingRecordID: recordID) }
                        } label: {
                            Label(copy.clubUseCurrentReading, systemImage: "arrow.down.to.line")
                        }
                        .buttonStyle(BookclubButtonStyle(variant: .tonal, size: .lg))
                        .disabled(isSaving)
                    }
                }
            }
            .navigationTitle(copy.clubReadingSetupTitle)
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .topBarTrailing) {
                    Button(copy.cancelAction) { dismiss() }
                        .bookclubText(.labelBold)
                        .foregroundStyle(BookclubColor.primary)
                }
            }
        }
        .presentationDetents([.height(470)])
        .presentationDragIndicator(.visible)
    }

    private func start(selection: ClubReadingSelection, readingRecordID: String?) async {
        guard !isSaving else { return }
        isSaving = true
        errorMessage = nil
        defer { isSaving = false }

        do {
            if currentBook == nil,
               selection == .startNew,
               let externalID = book.book.externalId,
               !externalID.isEmpty {
                let userBook = try await bookSearchService.addToLibrary(
                    externalId: externalID,
                    mutationID: UUID().uuidString
                )
                store.insert(userBook)
            }

            let reading = try await service.createClubReading(
                clubID: clubID,
                clubBookID: book.id,
                selection: selection,
                readingRecordID: readingRecordID
            )
            onStarted(reading)
            dismiss()
        } catch is CancellationError {
            return
        } catch {
            errorMessage = copy.clubReadingSetupFailed
        }
    }
}

private struct ClubSettingsView: View {
    let club: APIClub
    let service: ClubService
    let onSaved: (APIClub) -> Void
    let onDeleted: () -> Void

    @Environment(\.dismiss) private var dismiss
    @Environment(AppSettings.self) private var settings
    @State private var pickedPhoto: PhotosPickerItem?
    @State private var clubImage: UIImage?
    @State private var clubImageReference: String?
    @State private var clubImageChanged = false
    @State private var clubImageErrorMessage: String?
    @State private var name: String
    @State private var description: String
    @State private var importCountingPolicy: ClubImportCountingPolicy?
    @State private var importedReadingPointPolicy: ClubImportedReadingPointPolicy?
    @State private var isSaving = false
    @State private var errorMessage: String?
    @State private var isShowingDelete = false
    @State private var isShowingRulesInfo = false

    private var copy: BookclubCopy { BookclubCopy(language: settings.language) }

    init(
        club: APIClub,
        service: ClubService,
        onSaved: @escaping (APIClub) -> Void,
        onDeleted: @escaping () -> Void
    ) {
        self.club = club
        self.service = service
        self.onSaved = onSaved
        self.onDeleted = onDeleted
        _clubImage = State(
            initialValue: ClubImageCache.shared.image(for: club.id) ?? club.image?.bookclubImage
        )
        _clubImageReference = State(initialValue: club.image)
        _name = State(initialValue: club.name)
        _description = State(initialValue: club.description ?? "")
        _importCountingPolicy = State(
            initialValue: club.importCountingPolicy.flatMap(ClubImportCountingPolicy.init(rawValue:))
        )
        _importedReadingPointPolicy = State(
            initialValue: club.importedReadingPointPolicy.flatMap(ClubImportedReadingPointPolicy.init(rawValue:))
        )
    }

    var body: some View {
        NavigationStack {
            BookclubPage(topPadding: BookclubSpace.s2, showsPattern: false) {
                Text(copy.clubSettingsSubtitle)
                    .bookclubText(.bodyLg)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                    .fixedSize(horizontal: false, vertical: true)

                ClubImagePicker(
                    copy: copy,
                    selectedItem: $pickedPhoto,
                    localImage: clubImage,
                    remoteImage: clubImageChanged ? nil : club.image,
                    errorMessage: clubImageErrorMessage,
                    onRemove: {
                        clubImage = nil
                        clubImageReference = nil
                        clubImageChanged = true
                        clubImageErrorMessage = nil
                    }
                )

                BookclubField(
                    label: copy.clubSettingsNameLabel,
                    placeholder: copy.clubNamePlaceholder,
                    text: $name,
                    isFocused: false,
                    errorMessage: name.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty
                        && errorMessage != nil ? copy.enterName : nil,
                    inputAutocapitalization: .sentences
                )

                VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                    Text(copy.clubSettingsDescriptionLabel)
                        .bookclubText(.labelBold)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)

                    TextField(
                        "",
                        text: $description,
                        prompt: Text(copy.clubSettingsDescriptionPlaceholder)
                            .foregroundStyle(BookclubColor.outline),
                        axis: .vertical
                    )
                    .bookclubText(.bodyMd)
                    .foregroundStyle(BookclubColor.onSurface)
                    .textInputAutocapitalization(.sentences)
                    .autocorrectionDisabled()
                    .lineLimit(4...6)
                    .padding(.horizontal, BookclubSpace.cardPadding)
                    .padding(.vertical, BookclubSpace.stackMd)
                    .frame(minHeight: BookclubSpace.controlHeight * 2, alignment: .topLeading)
                    .background(BookclubColor.surfaceContainerLowest)
                    .clipShape(RoundedRectangle(cornerRadius: BookclubRadius.input, style: .continuous))
                    .overlay {
                        RoundedRectangle(cornerRadius: BookclubRadius.input, style: .continuous)
                            .stroke(BookclubColor.outlineVariant, lineWidth: BookclubRadius.hairline)
                    }
                }

                policySection

                if let errorMessage {
                    BookclubNotice(text: errorMessage, isError: true)
                }

                Button {
                    Task { await save() }
                } label: {
                    ZStack {
                        Text(copy.clubSettingsSave).opacity(isSaving ? 0 : 1)
                        if isSaving {
                            ProgressView()
                                .tint(BookclubColor.onPrimary)
                                .accessibilityLabel(copy.clubSettingsSave)
                        }
                    }
                }
                .buttonStyle(BookclubButtonStyle(variant: .solid, size: .lg, isEnabled: !isSaving))
                .disabled(isSaving)

                if club.viewerMembership?.role == "owner" {
                    VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                        Button(copy.clubDeleteAction) {
                            isShowingDelete = true
                        }
                        .buttonStyle(
                            BookclubButtonStyle(
                                variant: .danger,
                                size: .md,
                                isEnabled: deletionIsAvailable
                            )
                        )
                        .disabled(!deletionIsAvailable || isSaving)

                        if !deletionIsAvailable {
                            Text(copy.clubDeleteUnavailable)
                                .bookclubText(.labelSm)
                                .foregroundStyle(BookclubColor.onSurfaceVariant)
                                .fixedSize(horizontal: false, vertical: true)
                        }
                    }
                }
            }
            .navigationTitle(copy.clubSettingsTitle)
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .topBarTrailing) {
                    Button(copy.cancelAction) { dismiss() }
                        .bookclubText(.labelBold)
                        .foregroundStyle(BookclubColor.primary)
                }
            }
        }
        .onChange(of: pickedPhoto) { _, item in
            guard item != nil else { return }
            Task { await loadClubImage(item) }
        }
        .sheet(isPresented: $isShowingDelete) {
            ClubDeleteSheet(
                clubID: club.id,
                clubName: club.name,
                service: service,
                copy: copy,
                onDeleted: onDeleted
            )
        }
        .sheet(isPresented: $isShowingRulesInfo) {
            ClubRulesInfoSheet(copy: copy)
        }
    }

    private var deletionIsAvailable: Bool {
        guard club.viewerMembership?.role == "owner" else { return false }
        guard let actions = club.availableActions else { return true }
        return actions.contains("delete") || actions.contains("delete_club")
    }

    private var policySection: some View {
        BookclubCard(padding: BookclubSpace.cardPadding) {
            VStack(alignment: .leading, spacing: BookclubSpace.stackMd) {
                HStack(spacing: BookclubSpace.stackSm) {
                    Text(copy.clubRulesTitle)
                        .bookclubText(.headlineSm)
                        .foregroundStyle(BookclubColor.onSurface)

                    Spacer(minLength: 0)

                    Button {
                        isShowingRulesInfo = true
                    } label: {
                        Image(systemName: "info.circle")
                            .font(.system(size: 19, weight: .medium))
                            .foregroundStyle(BookclubColor.primary)
                            .frame(width: BookclubSpace.tapTarget, height: BookclubSpace.tapTarget)
                    }
                    .buttonStyle(BookclubPressStyle())
                    .accessibilityLabel(copy.clubRulesInfoTitle)
                }

                policyPicker(
                    title: copy.clubRuleImportLabel,
                    options: ClubImportCountingPolicy.allCases.map {
                        PolicyOption(id: $0.rawValue, label: importLabel(for: $0))
                    },
                    selectedID: importCountingPolicy?.rawValue,
                    onSelect: { importCountingPolicy = ClubImportCountingPolicy(rawValue: $0) },
                    onDefault: { importCountingPolicy = nil }
                )

                policyPicker(
                    title: copy.clubRulePointsLabel,
                    options: ClubImportedReadingPointPolicy.allCases.map {
                        PolicyOption(id: $0.rawValue, label: pointsLabel(for: $0))
                    },
                    selectedID: importedReadingPointPolicy?.rawValue,
                    onSelect: { importedReadingPointPolicy = ClubImportedReadingPointPolicy(rawValue: $0) },
                    onDefault: { importedReadingPointPolicy = nil }
                )
            }
        }
    }

    private func policyPicker(
        title: String,
        options: [PolicyOption],
        selectedID: String?,
        onSelect: @escaping (String) -> Void,
        onDefault: @escaping () -> Void
    ) -> some View {
        VStack(alignment: .leading, spacing: BookclubSpace.s1) {
            Text(title)
                .bookclubText(.labelBold)
                .foregroundStyle(BookclubColor.onSurfaceVariant)

            ScrollView(.horizontal, showsIndicators: false) {
                HStack(spacing: BookclubSpace.s1) {
                    BookclubChip(
                        label: copy.clubRulesUseDefault,
                        isSelected: selectedID == nil,
                        action: onDefault
                    )
                    ForEach(options) { option in
                        BookclubChip(
                            label: option.label,
                            isSelected: selectedID == option.id,
                            action: { onSelect(option.id) }
                        )
                    }
                }
            }
            .scrollClipDisabled()
        }
    }

    private func importLabel(for policy: ClubImportCountingPolicy) -> String {
        switch policy {
        case .forbidden: return copy.clubRuleImportForbidden
        case .afterImport: return copy.clubRuleImportAfterImport
        case .fullRecord: return copy.clubRuleImportFullRecord
        }
    }

    private func pointsLabel(for policy: ClubImportedReadingPointPolicy) -> String {
        switch policy {
        case .eligible: return copy.clubRulePointsEligible
        case .notEligible: return copy.clubRulePointsNotEligible
        }
    }

    private func save() async {
        let trimmedName = name.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !trimmedName.isEmpty else {
            errorMessage = copy.enterName
            return
        }

        isSaving = true
        errorMessage = nil
        defer { isSaving = false }

        do {
            let imageUpdate: String?? = clubImageChanged ? .some(clubImageReference) : nil
            let updated = try await service.updateClub(
                id: club.id,
                name: trimmedName,
                description: .some(description.trimmingCharacters(in: .whitespacesAndNewlines).nilIfEmpty),
                image: imageUpdate,
                importCountingPolicy: importCountingPolicy,
                importedReadingPointPolicy: importedReadingPointPolicy
            )
            if let clubImage {
                ClubImageCache.shared.insert(clubImage, for: club.id)
            } else if clubImageChanged {
                ClubImageCache.shared.remove(for: club.id)
            }
            onSaved(updated)
            dismiss()
        } catch is CancellationError {
            return
        } catch {
            errorMessage = copy.clubSettingsFailed
        }
    }

    private func loadClubImage(_ item: PhotosPickerItem?) async {
        defer { pickedPhoto = nil }
        guard let item else { return }

        do {
            guard let data = try await item.loadTransferable(type: Data.self),
                  let image = UIImage(data: data) else {
                clubImageErrorMessage = copy.clubImageFailed
                return
            }
            clubImageReference = try settings.imageReference(data)
            clubImage = image
            clubImageChanged = true
            clubImageErrorMessage = nil
        } catch let error as ProfileImageError {
            switch error {
            case .tooLarge:
                clubImageErrorMessage = copy.clubImageTooLarge
            case .unreadable:
                clubImageErrorMessage = copy.clubImageFailed
            }
        } catch {
            clubImageErrorMessage = copy.clubImageFailed
        }
    }

    private struct PolicyOption: Identifiable {
        let id: String
        let label: String
    }
}

private struct ClubDeleteSheet: View {
    let clubID: String
    let clubName: String
    let service: ClubService
    let copy: BookclubCopy
    let onDeleted: () -> Void

    @Environment(\.dismiss) private var dismiss
    @State private var isDeleting = false
    @State private var errorMessage: String?

    var body: some View {
        BookclubPage(topPadding: BookclubSpace.s2, showsPattern: false) {
            VStack(alignment: .leading, spacing: BookclubSpace.stackMd) {
                Text(copy.clubDeleteTitle)
                    .bookclubText(.headlineMd)
                    .foregroundStyle(BookclubColor.onSurface)

                Text(clubName)
                    .bookclubText(.bodyLg)
                    .foregroundStyle(BookclubColor.onSurface)

                Text(copy.clubDeleteBody)
                    .bookclubText(.bodyMd)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)

                if let errorMessage {
                    BookclubNotice(text: errorMessage, isError: true)
                }

                Button {
                    Task { await deleteClub() }
                } label: {
                    ZStack {
                        Text(copy.clubDeleteAction).opacity(isDeleting ? 0 : 1)
                        if isDeleting {
                            ProgressView()
                                .tint(BookclubColor.onErrorContainer)
                                .accessibilityLabel(copy.clubDeleteAction)
                        }
                    }
                }
                .buttonStyle(BookclubButtonStyle(variant: .danger, size: .lg, isEnabled: !isDeleting))
                .disabled(isDeleting)

                Button(copy.cancelAction) { dismiss() }
                    .buttonStyle(BookclubButtonStyle(variant: .text, size: .md))
            }
            .frame(maxWidth: .infinity, alignment: .leading)
        }
        .presentationDetents([.height(360)])
        .presentationDragIndicator(.visible)
    }

    private func deleteClub() async {
        isDeleting = true
        errorMessage = nil
        defer { isDeleting = false }

        do {
            try await service.deleteClub(id: clubID)
            dismiss()
            onDeleted()
        } catch is CancellationError {
            return
        } catch {
            errorMessage = copy.clubDeleteFailed
        }
    }
}

private struct ClubPulseCard: View {
    let clubName: String
    let memberCount: Int
    let bookCount: Int
    let activeReadingCount: Int
    let trackedPages: Int
    let copy: BookclubCopy

    var body: some View {
        BookclubCard(padding: BookclubSpace.cardPaddingLg) {
            VStack(alignment: .leading, spacing: BookclubSpace.stackMd) {
                HStack(alignment: .top, spacing: BookclubSpace.gutter) {
                    VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                        Text(copy.clubPulseTitle)
                            .bookclubText(.headlineSm)
                            .foregroundStyle(BookclubColor.onSurface)

                        Text(copy.clubPulseSubtitle)
                            .bookclubText(.labelSm)
                            .foregroundStyle(BookclubColor.onSurfaceVariant)
                            .fixedSize(horizontal: false, vertical: true)
                    }

                    Spacer(minLength: 0)

                    ClubColorMark(icon: "chart.line.uptrend.xyaxis")
                }

                LazyVGrid(
                    columns: [GridItem(.flexible()), GridItem(.flexible())],
                    alignment: .leading,
                    spacing: BookclubSpace.stackMd
                ) {
                    ClubMetric(value: memberCount, label: copy.clubStatsMembers)
                    ClubMetric(value: bookCount, label: copy.clubStatsBooks)
                    ClubMetric(value: activeReadingCount, label: copy.clubStatsReading)
                    ClubMetric(value: trackedPages, label: copy.clubStatsPages)
                }

                if bookCount == 0 {
                    Text(copy.clubPulseEmpty)
                        .bookclubText(.labelSm)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)
                        .fixedSize(horizontal: false, vertical: true)
                }
            }
            .frame(maxWidth: .infinity, alignment: .leading)
        }
    }
}

private struct ClubMetric: View {
    let value: Int
    let label: String

    var body: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.s1) {
            Text(value.formatted())
                .bookclubText(.headlineMd)
                .foregroundStyle(BookclubColor.onSurface)
                .monospacedDigit()

            Text(label)
                .bookclubText(.labelSm)
                .foregroundStyle(BookclubColor.onSurfaceVariant)
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }
}

private struct ClubSectionHeader: View {
    let title: String
    var actionLabel: String?
    var actionIcon: String?
    var action: (() -> Void)?

    var body: some View {
        HStack(alignment: .firstTextBaseline, spacing: BookclubSpace.stackSm) {
            Text(title)
                .bookclubText(.labelBold)
                .foregroundStyle(BookclubColor.onSurfaceVariant)

            Spacer(minLength: 0)

            if let actionLabel, let action {
                Button(action: action) {
                    if let actionIcon {
                        Label(actionLabel, systemImage: actionIcon)
                    } else {
                        Text(actionLabel)
                    }
                }
                .buttonStyle(BookclubButtonStyle(variant: .text, size: .sm, fullWidth: false))
            }
        }
    }
}

private struct ClubColorMark: View {
    let icon: String

    var body: some View {
        Image(systemName: icon)
            .font(.system(size: 20, weight: .medium))
            .foregroundStyle(BookclubColor.primary)
            .frame(width: BookclubSpace.s6, height: BookclubSpace.s6)
            .background(BookclubColor.primaryTint10)
            .clipShape(RoundedRectangle(cornerRadius: BookclubRadius.sm, style: .continuous))
            .accessibilityHidden(true)
    }
}

private struct ClubBookPickerView: View {
    let clubID: String
    let service: ClubService
    let searchService: BookSearchService
    let existingBookIDs: Set<String>
    let onAdded: (APIClubBook) -> Void

    @Environment(AppSettings.self) private var settings
    @Environment(\.dismiss) private var dismiss
    @State private var term = ""
    @State private var results: [BookSearchItem] = []
    @State private var isSearching = false
    @State private var hasSearched = false
    @State private var addingID: String?
    @State private var errorMessage: String?

    private var copy: BookclubCopy {
        BookclubCopy(language: settings.language)
    }

    var body: some View {
        NavigationStack {
            BookclubPage(topPadding: BookclubSpace.s2, showsPattern: false) {
                Text(copy.clubAddBookTitle)
                    .bookclubText(.headlineLg)
                    .foregroundStyle(BookclubColor.onSurface)

                Text(copy.clubAddBookSubtitle)
                    .bookclubText(.bodyLg)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                    .fixedSize(horizontal: false, vertical: true)

                BookclubSearchField(
                    placeholder: copy.clubBookSearchPlaceholder,
                    text: $term,
                    clearLabel: copy.searchClear,
                    onSubmit: { Task { await search() } }
                )

                if let errorMessage {
                    BookclubNotice(text: errorMessage, isError: true)
                } else if isSearching {
                    ClubBookSearchLoading(label: copy.clubLoading)
                } else if !results.isEmpty {
                    VStack(spacing: BookclubSpace.gutter) {
                        ForEach(results) { item in
                            ClubBookSearchRow(
                                item: item,
                                copy: copy,
                                isAlreadyAdded: existingBookIDs.contains(item.bookID ?? ""),
                                isAdding: addingID == item.id
                            ) {
                                Task { await add(item) }
                            }
                        }
                    }
                } else if hasSearched {
                    Text(copy.clubBookSearchNoResults)
                        .bookclubText(.bodyMd)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)
                } else {
                    BookclubEmptyState(
                        title: copy.clubBooksTitle,
                        message: copy.clubBookSearchEmpty,
                        glyph: "book.closed",
                        accent: .amber
                    ) { EmptyView() }
                }
            }
            .navigationTitle(copy.clubAddBookTitle)
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .topBarTrailing) {
                    Button(copy.cancelAction) { dismiss() }
                        .bookclubText(.labelBold)
                        .foregroundStyle(BookclubColor.primary)
                }
            }
        }
    }

    private func search() async {
        let query = term.trimmingCharacters(in: .whitespacesAndNewlines)
        guard query.count >= 2 else { return }

        isSearching = true
        hasSearched = true
        errorMessage = nil

        do {
            results = try await searchService.search(query: query, page: 1).items
        } catch is CancellationError {
            return
        } catch {
            results = []
            errorMessage = copy.clubBookSearchFailed
        }

        isSearching = false
    }

    private func add(_ item: BookSearchItem) async {
        guard let externalId = item.externalId, item.isAddable else {
            errorMessage = copy.clubBookNotAddable
            return
        }

        addingID = item.id
        errorMessage = nil
        defer { addingID = nil }

        do {
            let clubBook = try await service.createClubBook(
                clubID: clubID,
                externalID: externalId
            )
            onAdded(clubBook)
            dismiss()
        } catch {
            errorMessage = copy.clubBookAddFailed
        }
    }
}

private struct ClubBookSearchRow: View {
    let item: BookSearchItem
    let copy: BookclubCopy
    let isAlreadyAdded: Bool
    let isAdding: Bool
    let onAdd: () -> Void

    var body: some View {
        BookclubCard(padding: BookclubSpace.cardPadding) {
            HStack(alignment: .top, spacing: BookclubSpace.gutter) {
                BookclubCover(title: item.title, url: item.coverURL, size: .sm)

                VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                    Text(item.title)
                        .bookclubText(.headlineSm)
                        .foregroundStyle(BookclubColor.onSurface)
                        .fixedSize(horizontal: false, vertical: true)

                    Text(item.authorLine)
                        .bookclubText(.labelSm)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)
                        .lineLimit(2)

                    if isAlreadyAdded {
                        HStack(spacing: BookclubSpace.s1) {
                            Image(systemName: "checkmark.circle.fill")
                                .font(.system(size: 13, weight: .semibold))
                            Text(copy.clubBookAlreadyAdded)
                                .bookclubText(.labelBold)
                        }
                        .foregroundStyle(BookclubColor.primary)
                        .padding(.top, BookclubSpace.s1)
                    } else if isAdding {
                        ProgressView()
                            .tint(BookclubColor.primary)
                            .padding(.top, BookclubSpace.s1)
                    } else if item.isAddable {
                        Button(copy.clubAddBookAction, action: onAdd)
                            .buttonStyle(BookclubButtonStyle(variant: .tonal, size: .sm, fullWidth: false))
                            .padding(.top, BookclubSpace.s1)
                    } else {
                        Text(copy.clubBookNotAddable)
                            .bookclubText(.labelSm)
                            .foregroundStyle(BookclubColor.onSurfaceVariant)
                            .padding(.top, BookclubSpace.s1)
                    }
                }
                .frame(maxWidth: .infinity, alignment: .leading)
            }
            .frame(maxWidth: .infinity, alignment: .leading)
        }
    }
}

private struct ClubBookSearchLoading: View {
    let label: String

    var body: some View {
        VStack(spacing: BookclubSpace.gutter) {
            ForEach(0..<3, id: \.self) { _ in
                HStack(spacing: BookclubSpace.gutter) {
                    RoundedRectangle(cornerRadius: BookclubRadius.cover, style: .continuous)
                        .fill(BookclubColor.surfaceContainerHigh)
                        .frame(width: BookclubCover.Size.sm.width, height: BookclubCover.Size.sm.width * 1.5)

                    VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                        RoundedRectangle(cornerRadius: BookclubRadius.sm, style: .continuous)
                            .fill(BookclubColor.surfaceContainerHigh)
                            .frame(width: BookclubSpace.s6 * 2, height: BookclubSpace.stackSm)
                        RoundedRectangle(cornerRadius: BookclubRadius.sm, style: .continuous)
                            .fill(BookclubColor.surfaceContainerHigh)
                            .frame(width: BookclubSpace.s6 * 3, height: BookclubSpace.s1)
                    }
                    .frame(maxWidth: .infinity, alignment: .leading)
                }
                .padding(BookclubSpace.cardPadding)
                .background(BookclubColor.surfaceContainerLowest)
                .clipShape(RoundedRectangle(cornerRadius: BookclubRadius.card, style: .continuous))
            }
        }
        .redacted(reason: .placeholder)
        .accessibilityLabel(label)
    }
}

private struct ClubInviteSheet: View {
    let clubID: String
    let clubName: String
    let service: ClubService

    @Environment(AppSettings.self) private var settings
    @Environment(\.dismiss) private var dismiss
    @State private var invitation: APIClubInvitation?
    @State private var isCreating = false
    @State private var errorMessage: String?
    @State private var isCopied = false

    private var copy: BookclubCopy {
        BookclubCopy(language: settings.language)
    }

    var body: some View {
        NavigationStack {
            BookclubPage(topPadding: BookclubSpace.s2, showsPattern: false) {
                Text(copy.clubInviteTitle)
                    .bookclubText(.headlineLg)
                    .foregroundStyle(BookclubColor.onSurface)

                Text(copy.clubInviteSubtitle)
                    .bookclubText(.bodyLg)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                    .fixedSize(horizontal: false, vertical: true)

                if let invitation {
                    inviteReady(invitation)
                } else {
                    BookclubCard(padding: BookclubSpace.cardPaddingLg) {
                        VStack(alignment: .leading, spacing: BookclubSpace.stackMd) {
                            ClubColorMark(icon: "person.badge.plus")

                            Text(copy.clubInviteReady)
                                .bookclubText(.headlineSm)
                                .foregroundStyle(BookclubColor.onSurface)

                            Button {
                                Task { await createInvite() }
                            } label: {
                                ZStack {
                                    Text(copy.clubInviteCreate)
                                        .opacity(isCreating ? 0 : 1)

                                    if isCreating {
                                        ProgressView()
                                            .tint(BookclubColor.onPrimary)
                                            .accessibilityLabel(copy.clubInviteCreating)
                                    }
                                }
                            }
                            .buttonStyle(BookclubButtonStyle(variant: .solid, size: .md))
                            .disabled(isCreating)
                        }
                        .frame(maxWidth: .infinity, alignment: .leading)
                    }
                }

                if let errorMessage {
                    BookclubNotice(text: errorMessage, isError: true)
                }
            }
            .navigationTitle(copy.clubInviteTitle)
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .topBarTrailing) {
                    Button(copy.cancelAction) { dismiss() }
                        .bookclubText(.labelBold)
                        .foregroundStyle(BookclubColor.primary)
                }
            }
        }
    }

    @ViewBuilder
    private func inviteReady(_ invitation: APIClubInvitation) -> some View {
        BookclubCard(padding: BookclubSpace.cardPaddingLg) {
            VStack(alignment: .leading, spacing: BookclubSpace.stackMd) {
                ClubColorMark(icon: "checkmark.circle.fill")

                Text(copy.clubInviteReady)
                    .bookclubText(.headlineSm)
                    .foregroundStyle(BookclubColor.onSurface)

                Text(copy.clubInviteTokenLabel)
                    .bookclubText(.labelBold)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)

                Text(invitation.token)
                    .bookclubText(.labelSm)
                    .foregroundStyle(BookclubColor.onSurface)
                    .textSelection(.enabled)
                    .fixedSize(horizontal: false, vertical: true)

                Text(copy.clubInviteTokenBody)
                    .bookclubText(.bodyMd)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                    .fixedSize(horizontal: false, vertical: true)

                HStack(spacing: BookclubSpace.stackSm) {
                    ShareLink(item: invitation.token) {
                        Label(copy.clubInviteShare, systemImage: "square.and.arrow.up")
                    }
                    .buttonStyle(BookclubButtonStyle(variant: .solid, size: .md, fullWidth: false))

                    Button {
                        UIPasteboard.general.string = invitation.token
                        isCopied = true
                    } label: {
                        Image(systemName: isCopied ? "checkmark" : "doc.on.doc")
                            .frame(width: BookclubSpace.tapTarget, height: BookclubSpace.tapTarget)
                    }
                    .buttonStyle(BookclubButtonStyle(variant: .tonal, size: .md, fullWidth: false))
                    .accessibilityLabel(isCopied ? copy.clubInviteCopied : copy.clubInviteCopy)
                }
            }
            .frame(maxWidth: .infinity, alignment: .leading)
        }
    }

    private func createInvite() async {
        isCreating = true
        errorMessage = nil
        defer { isCreating = false }

        do {
            invitation = try await service.createInvitation(clubID: clubID)
        } catch {
            errorMessage = copy.clubInviteFailed
        }
    }
}

private struct ClubDetailLoadingState: View {
    let label: String

    var body: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackLg) {
            VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                RoundedRectangle(cornerRadius: BookclubRadius.sm, style: .continuous)
                    .fill(BookclubColor.surfaceContainerHigh)
                    .frame(width: BookclubSpace.s6 * 2, height: BookclubSpace.stackSm)
                RoundedRectangle(cornerRadius: BookclubRadius.sm, style: .continuous)
                    .fill(BookclubColor.surfaceContainerHigh)
                    .frame(height: BookclubSpace.stackSm)
                RoundedRectangle(cornerRadius: BookclubRadius.sm, style: .continuous)
                    .fill(BookclubColor.surfaceContainerHigh)
                    .frame(width: BookclubSpace.s6 * 3, height: BookclubSpace.s1)
            }

            ForEach(0..<3, id: \.self) { _ in
                VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                    RoundedRectangle(cornerRadius: BookclubRadius.sm, style: .continuous)
                        .fill(BookclubColor.surfaceContainerHigh)
                        .frame(width: BookclubSpace.s6, height: BookclubSpace.s1)
                    RoundedRectangle(cornerRadius: BookclubRadius.card, style: .continuous)
                        .fill(BookclubColor.surfaceContainerLowest)
                        .frame(height: BookclubSpace.s6 * 2)
                }
            }
        }
        .redacted(reason: .placeholder)
        .accessibilityLabel(label)
    }
}

private struct ClubDetailEmptyRow: View {
    let glyph: String
    let text: String

    var body: some View {
        HStack(spacing: BookclubSpace.stackSm) {
            Image(systemName: glyph)
                .font(.system(size: 16, weight: .medium))
                .foregroundStyle(BookclubColor.primary)
                .frame(width: BookclubSpace.tapTarget, height: BookclubSpace.tapTarget)
                .background(BookclubColor.primaryTint10)
                .clipShape(RoundedRectangle(cornerRadius: BookclubRadius.sm, style: .continuous))

            Text(text)
                .bookclubText(.bodyMd)
                .foregroundStyle(BookclubColor.onSurfaceVariant)
                .fixedSize(horizontal: false, vertical: true)
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .padding(BookclubSpace.cardPadding)
        .background(BookclubColor.surfaceContainerLowest)
        .clipShape(RoundedRectangle(cornerRadius: BookclubRadius.card, style: .continuous))
        .bookclubShadow(.level1)
    }
}

private struct ClubMemberRow: View {
    let membership: APIClubMembership
    let copy: BookclubCopy
    let isManageable: Bool
    let onSelect: () -> Void

    private var name: String { membership.user?.name ?? copy.clubMemberFallback }
    private var stateLabel: String? {
        membership.state == "active" ? nil : copy.clubMemberBlocked
    }
    private var hasActions: Bool {
        guard isManageable else { return false }
        let actions = Set(membership.availableActions ?? [])
        return !actions.isDisjoint(with: ["promote", "demote", "remove"])
    }

    var body: some View {
        Group {
            if hasActions {
                Button(action: onSelect) {
                    rowContent
                }
                .buttonStyle(.plain)
            } else {
                rowContent
            }
        }
    }

    private var rowContent: some View {
        HStack(alignment: .center, spacing: BookclubSpace.gutter) {
            BookclubAvatar(
                image: nil,
                remoteImage: membership.user?.image?.bookclubImage,
                remoteURL: membership.user?.image?.bookclubImageURL,
                name: name,
                size: BookclubSpace.tapTarget
            )
            VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                Text(name)
                    .bookclubText(.bodyMd)
                    .fontWeight(.medium)
                    .foregroundStyle(BookclubColor.onSurface)
                if let stateLabel {
                    Text(stateLabel)
                        .bookclubText(.labelSm)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)
                }
            }
            .frame(maxWidth: .infinity, alignment: .leading)

            ClubRoleBadge(label: copy.clubMemberRole(membership.role))

            if hasActions {
                Image(systemName: "chevron.right")
                    .font(.system(size: 12, weight: .semibold))
                    .foregroundStyle(BookclubColor.outline)
            }
        }
        .padding(.horizontal, BookclubSpace.cardPaddingLg)
        .padding(.vertical, BookclubSpace.stackSm)
        .frame(minHeight: BookclubSpace.s6 + BookclubSpace.stackSm)
        .contentShape(Rectangle())
        .accessibilityHint(hasActions ? copy.clubMemberActions : "")
    }
}

private struct ClubMemberActionsSheet: View {
    let clubID: String
    let membership: APIClubMembership
    let service: ClubService
    let copy: BookclubCopy
    let onChanged: (APIClubMembership?) -> Void

    @Environment(\.dismiss) private var dismiss
    @State private var isSaving = false
    @State private var isShowingRemoveConfirmation = false
    @State private var errorMessage: String?

    private var memberName: String {
        membership.user?.name ?? copy.clubMemberFallback
    }

    var body: some View {
        BookclubPage(topPadding: BookclubSpace.s2, showsPattern: false) {
            VStack(alignment: .leading, spacing: BookclubSpace.stackMd) {
                Text(copy.clubMemberActions)
                    .bookclubText(.headlineMd)
                    .foregroundStyle(BookclubColor.onSurface)

                Text(memberName)
                    .bookclubText(.bodyLg)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)

                if let errorMessage {
                    BookclubNotice(text: errorMessage, isError: true)
                }

                if membership.availableActions?.contains("promote") == true {
                    actionButton(copy.clubPromoteMember, systemImage: "person.badge.plus") {
                        await promote()
                    }
                }

                if membership.availableActions?.contains("demote") == true {
                    actionButton(copy.clubDemoteMember, systemImage: "person.badge.minus") {
                        await demote()
                    }
                }

                if membership.availableActions?.contains("remove") == true {
                    Button(copy.clubRemoveMember) {
                        isShowingRemoveConfirmation = true
                    }
                    .buttonStyle(BookclubButtonStyle(variant: .danger, size: .md))
                    .disabled(isSaving)
                }

                Button(copy.cancelAction) { dismiss() }
                    .buttonStyle(BookclubButtonStyle(variant: .text, size: .md))
            }
            .frame(maxWidth: .infinity, alignment: .leading)
        }
        .presentationDetents([.height(390)])
        .presentationDragIndicator(.visible)
        .sheet(isPresented: $isShowingRemoveConfirmation) {
            ClubRemoveMemberSheet(
                memberName: memberName,
                service: service,
                clubID: clubID,
                membershipID: membership.id,
                copy: copy
            ) {
                onChanged(nil)
                dismiss()
            }
        }
    }

    @ViewBuilder
    private func actionButton(
        _ label: String,
        systemImage: String,
        action: @escaping () async -> Void
    ) -> some View {
        Button {
            Task { await action() }
        } label: {
            Label(label, systemImage: systemImage)
        }
        .buttonStyle(BookclubButtonStyle(variant: .tonal, size: .md))
        .disabled(isSaving)
    }

    private func promote() async {
        await saveRole { try await service.promoteMembership(clubID: clubID, membershipID: membership.id) }
    }

    private func demote() async {
        await saveRole { try await service.demoteMembership(clubID: clubID, membershipID: membership.id) }
    }

    private func saveRole(
        _ operation: @escaping () async throws -> APIClubMembership
    ) async {
        isSaving = true
        errorMessage = nil
        defer { isSaving = false }

        do {
            onChanged(try await operation())
            dismiss()
        } catch is CancellationError {
            return
        } catch {
            errorMessage = copy.clubMemberActionFailed
        }
    }
}

private struct ClubRemoveMemberSheet: View {
    let memberName: String
    let service: ClubService
    let clubID: String
    let membershipID: String
    let copy: BookclubCopy
    let onRemoved: () -> Void

    @Environment(\.dismiss) private var dismiss
    @State private var isRemoving = false
    @State private var errorMessage: String?

    var body: some View {
        BookclubPage(topPadding: BookclubSpace.s2, showsPattern: false) {
            VStack(alignment: .leading, spacing: BookclubSpace.stackMd) {
                Text(copy.clubRemoveMemberTitle)
                    .bookclubText(.headlineMd)
                    .foregroundStyle(BookclubColor.onSurface)

                Text(memberName)
                    .bookclubText(.bodyLg)
                    .foregroundStyle(BookclubColor.onSurface)

                Text(copy.clubRemoveMemberBody)
                    .bookclubText(.bodyMd)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)

                if let errorMessage {
                    BookclubNotice(text: errorMessage, isError: true)
                }

                Button {
                    Task { await remove() }
                } label: {
                    ZStack {
                        Text(copy.clubRemoveMember).opacity(isRemoving ? 0 : 1)
                        if isRemoving {
                            ProgressView()
                                .tint(BookclubColor.onErrorContainer)
                        }
                    }
                }
                .buttonStyle(BookclubButtonStyle(variant: .danger, size: .lg, isEnabled: !isRemoving))
                .disabled(isRemoving)

                Button(copy.cancelAction) { dismiss() }
                    .buttonStyle(BookclubButtonStyle(variant: .text, size: .md))
            }
            .frame(maxWidth: .infinity, alignment: .leading)
        }
        .presentationDetents([.height(360)])
        .presentationDragIndicator(.visible)
    }

    private func remove() async {
        isRemoving = true
        errorMessage = nil
        defer { isRemoving = false }

        do {
            try await service.removeMembership(clubID: clubID, membershipID: membershipID)
            dismiss()
            onRemoved()
        } catch is CancellationError {
            return
        } catch {
            errorMessage = copy.clubMemberActionFailed
        }
    }
}

private struct ClubRoleBadge: View {
    let label: String

    var body: some View {
        Text(label)
            .bookclubText(.labelSm)
            .foregroundStyle(BookclubColor.onPrimaryFixedVariant)
            .padding(.horizontal, BookclubSpace.stackSm)
            .frame(minHeight: BookclubSpace.controlHeightSm)
            .background(BookclubColor.primaryFixed)
            .clipShape(Capsule())
    }
}

private struct ClubReadingRow: View {
    let reading: APIClubReading
    let book: APIClubBook?
    let memberName: String?
    let copy: BookclubCopy

    var body: some View {
        HStack(spacing: BookclubSpace.stackSm) {
            Image(systemName: reading.outcome == nil ? "book.pages" : "checkmark.circle.fill")
                .foregroundStyle(
                    reading.outcome == nil ? BookclubColor.primary : BookclubColor.tertiary
                )
            VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                if let title = book?.book.title {
                    Text(title)
                        .bookclubText(.bodyMd)
                        .fontWeight(.medium)
                        .foregroundStyle(BookclubColor.onSurface)
                }

                Text(copy.clubReadingOutcome(reading.outcome))
                    .bookclubText(.labelSm)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)

                if let memberName, !memberName.isEmpty {
                    Text(memberName)
                        .bookclubText(.labelSm)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)
                }

                if let pages = reading.trackedPages {
                    Text(copy.clubPages(pages))
                        .bookclubText(.labelSm)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)
                }
            }
            .frame(maxWidth: .infinity, alignment: .leading)
        }
        .padding(BookclubSpace.cardPadding)
        .background(BookclubColor.surfaceContainerLowest)
        .clipShape(RoundedRectangle(cornerRadius: BookclubRadius.sm, style: .continuous))
    }
}

private extension String {
    var nilIfEmpty: String? { isEmpty ? nil : self }
}
