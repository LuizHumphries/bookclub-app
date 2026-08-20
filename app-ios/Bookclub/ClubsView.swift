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

/// One club, fully loaded. Built once by `ClubService.listClubSummaries` and reused by the
/// detail screen so entering a club costs no requests the list has already made.
struct ClubSnapshot: Sendable {
    let club: APIClub
    let memberships: [APIClubMembership]
    let books: [APIClubBook]
    let readings: [APIClubReading]

    var activeMemberCount: Int {
        memberships.lazy.filter { $0.state == "active" }.count
    }

    /// The club book the viewer is reading right now, if any.
    var viewerReading: APIClubReading? {
        readings.first { $0.clubMembershipId == club.viewerMembership?.id && $0.outcome == nil }
    }

    var summary: ClubSummary {
        let reading = viewerReading
        let book = reading.flatMap { reading in books.first { $0.id == reading.clubBookId } }

        return ClubSummary(
            apiClub: club,
            memberCount: activeMemberCount,
            reading: book.map {
                ClubReading(
                    book: BookSummary($0.book),
                    targetPage: $0.book.pageCount,
                    readerPage: reading?.trackedPages ?? 0
                )
            }
        )
    }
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
    /// Keyed by club id. Written by `listClubSummaries`, read by the detail screen.
    private var snapshots: [String: ClubSnapshot] = [:]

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

    /// The list endpoint identifies the clubs but carries neither the member count nor the
    /// active book, so every club still needs its own three GETs. They go out **together**:
    /// this used to `await` all three inside a `for` loop, which meant the second club's
    /// requests did not start until the first club's had landed — 1 + 3N requests spread over
    /// N sequential round trips, on the critical path of the first screen after sign-in.
    /// One round trip now, whatever N is.
    func listClubSummaries() async throws -> [ClubSummary] {
        let clubs = try await listClubs()

        let fetched = await withTaskGroup(of: ClubSnapshot.self) { group in
            for club in clubs {
                group.addTask { await self.snapshot(of: club) }
            }

            var collected: [String: ClubSnapshot] = [:]
            collected.reserveCapacity(clubs.count)
            for await snapshot in group {
                collected[snapshot.club.id] = snapshot
            }
            return collected
        }

        snapshots = fetched
        return clubs.compactMap { fetched[$0.id]?.summary }
    }

    /// Everything one club's detail screen shows, in one concurrent fetch.
    private func snapshot(of club: APIClub) async -> ClubSnapshot {
        async let membershipRequest = memberships(clubID: club.id)
        async let booksRequest = books(clubID: club.id)
        async let readingsRequest = readings(clubID: club.id)

        return ClubSnapshot(
            club: club,
            memberships: (try? await membershipRequest) ?? [],
            books: (try? await booksRequest) ?? [],
            readings: (try? await readingsRequest) ?? []
        )
    }

    /// What the club list already paid for. The detail screen seeds from this and refreshes
    /// behind it, rather than opening on a skeleton over data the app is holding already.
    func snapshot(for clubID: String) -> ClubSnapshot? { snapshots[clubID] }

    func store(_ snapshot: ClubSnapshot) { snapshots[snapshot.club.id] = snapshot }

    func forgetSnapshot(for clubID: String) { snapshots[clubID] = nil }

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

            if store.clubs.isEmpty && (store.isInitialLoad || store.isLoading) {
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
                    .bookclubIcon(BookclubIcon.sm)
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
                            .bookclubIcon(BookclubIcon.sm)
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
                        .bookclubIcon(BookclubIcon.md)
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
            .bookclubIcon(BookclubIcon.md)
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
                    .bookclubIcon(BookclubIcon.md)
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
                            .bookclubIcon(BookclubIcon.xs)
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
        // The club's name is the screen title and it is set in the content, at
        // `headline-lg`, where `foundations.md` puts a screen title. Repeating it in the
        // navigation bar was the same words twice, 60pt apart. The back button still
        // carries the way out.
        .navigationTitle("")
        .navigationBarTitleDisplayMode(.inline)
        .toolbar { clubToolbar }
        .task(id: clubID) { await load() }
        .refreshable { await load() }
    }

    /// The header used to carry three 44pt circles in its top-trailing corner, filled
    /// with `surface` on a `surface-container-lowest` card — depth pointing the wrong
    /// way — competing with the club's name for the same corner. Screen-level actions
    /// belong in the navigation bar.
    @ToolbarContentBuilder
    private var clubToolbar: some ToolbarContent {
        ToolbarItem(placement: .topBarTrailing) {
            if club != nil {
                Menu {
                    Button(copy.clubAddBookAction, systemImage: "plus") {
                        isShowingBookPicker = true
                    }

                    if canManage {
                        Button(copy.clubInviteAction, systemImage: "person.badge.plus") {
                            isShowingInvite = true
                        }
                        Button(copy.clubSettingsAction, systemImage: "gearshape") {
                            isShowingSettings = true
                        }
                    }
                } label: {
                    Image(systemName: "ellipsis")
                        .bookclubIcon(BookclubIcon.md)
                        .foregroundStyle(BookclubColor.primary)
                        .frame(width: BookclubSpace.tapTarget, height: BookclubSpace.tapTarget)
                }
                .accessibilityLabel(copy.clubsTitle)
            }
        }
    }

    @ViewBuilder
    private func detailContent(_ club: APIClub) -> some View {
        let activeMembers = memberships.lazy.filter { $0.state == "active" }.count
        // Distinct *people*, not open reading rows. Counting rows reported "10 reading
        // now" in a four-member club, because one member reading three books counted
        // three times — a number the label ("Reading now") cannot mean.
        let readingNow = Set(
            readings.lazy.filter { $0.outcome == nil }.map(\.clubMembershipId)
        ).count

        VStack(alignment: .leading, spacing: BookclubSpace.stackLg) {
            VStack(alignment: .leading, spacing: BookclubSpace.stackMd) {
                ClubIdentityHeader(club: club, copy: copy, memberCount: activeMembers)

                ClubStatsStrip(
                    memberCount: activeMembers,
                    bookCount: books.count,
                    activeReadingCount: readingNow,
                    copy: copy
                )
            }

            // Each section is its header plus its content, and the blocks breathe at
            // `stack-lg`. They used to be flat siblings at `stack-md`, which spaced a
            // header the same distance from its own rows as from the section above it —
            // `foundations.md`: cramming blocks at gutter is what makes a layout look
            // like a form. Books had no header at all while Leaderboard and Members did.
            VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                ClubSectionHeader(
                    title: copy.clubBooksTitle,
                    actionLabel: copy.clubAddBookAction,
                    actionIcon: "plus",
                    action: { isShowingBookPicker = true }
                )

                ClubBooks(
                    club: club,
                    books: books,
                    readings: readings,
                    store: store,
                    copy: copy,
                    onStartReading: { readingSetupBook = $0 }
                )
            }

            VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                ClubSectionHeader(title: copy.clubCompetitionTitle)

                ClubCompetition(
                    books: books,
                    readings: readings,
                    memberships: memberships,
                    copy: copy
                )
            }

            VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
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
            }

            if canViewReadingHistory {
                VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                    ClubSectionHeader(title: copy.clubReadingsTitle)

                    if readings.isEmpty {
                        ClubDetailEmptyRow(glyph: "book.pages", text: copy.clubNoReadings)
                    } else {
                        // One pass over the roster and the shelf, rather than a linear
                        // scan of each per row.
                        let booksByID = Dictionary(
                            books.map { ($0.id, $0) },
                            uniquingKeysWith: { first, _ in first }
                        )
                        let membersByID = Dictionary(
                            memberships.map { ($0.id, $0) },
                            uniquingKeysWith: { first, _ in first }
                        )

                        // One card with dividers, the same idiom as Members above. This
                        // was a `spacing: s1` stack of individually-backgrounded rows —
                        // near-touching mini-cards that read as neither a list nor cards.
                        BookclubCard(padding: 0) {
                            ForEach(Array(readings.enumerated()), id: \.element.id) { index, reading in
                                ClubReadingRow(
                                    reading: reading,
                                    book: booksByID[reading.clubBookId],
                                    memberName: membersByID[reading.clubMembershipId]?.user?.name,
                                    copy: copy
                                )
                                if index < readings.count - 1 { BookclubRowDivider() }
                            }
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
                service.forgetSnapshot(for: club.id)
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

        // The clubs list already paid for all four of these to draw its rows. Painting
        // them first turns "skeleton, then content" into "content, then quietly fresher
        // content" for the common case of tapping a club you were just looking at.
        // Never trusted as the answer — the refresh below still runs.
        if club == nil, let cached = service.snapshot(for: clubID) {
            club = cached.club
            memberships = cached.memberships
            books = cached.books
            readings = cached.readings
        }

        do {
            async let club = service.club(id: clubID)
            async let memberships = service.memberships(clubID: clubID)
            async let books = service.books(clubID: clubID)
            async let readings = service.readings(clubID: clubID)

            let loaded = ClubSnapshot(
                club: try await club,
                memberships: try await memberships,
                books: try await books,
                readings: try await readings
            )

            self.club = loaded.club
            self.memberships = loaded.memberships
            self.books = loaded.books
            self.readings = loaded.readings
            service.store(loaded)
        } catch is CancellationError {
            return
        } catch {
            // A stale-but-real club on screen beats replacing it with an error card.
            guard club == nil else { return }
            errorMessage = copy.clubLoadFailed
        }
    }
}

/// A club's identity, typeset.
///
/// This replaced a 240pt photo hero. The photo could never be sharp: the API carries a
/// club image as a string field capped near 2KB, so `AppSettings.imageReference` has to
/// squeeze it to a 64×64 JPEG at quality 0.2 before it will fit. Blowing that up to
/// 240pt is the pixelation — the source image was always fine. There is no image host,
/// so nothing here can fix it; see `PROVENANCE.md`. The picked image is still kept, at
/// the one size it is honestly capable of: the mark below.
///
/// It is also **not a card**. The old version was a card that cancelled the page margin
/// with negative padding while keeping `radius-card` and `level-1`, so its corners were
/// rounded off the edge of the screen and its shadow fell sideways into nothing. A
/// screen's title block is page content, left-aligned, with no chrome at all.
private struct ClubIdentityHeader: View {
    let club: APIClub
    let copy: BookclubCopy
    let memberCount: Int

    var body: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
            ClubMark(name: club.name, image: markImage, url: markImageURL, size: .lg)

            Text(club.name)
                .bookclubText(.headlineLg)
                .foregroundStyle(BookclubColor.onSurface)
                .fixedSize(horizontal: false, vertical: true)

            // State and member count are one fact about the club, so they are one line
            // of secondary text. The state used to be a cobalt pill, which read as a
            // tappable control and put a third cobalt fill in the same 200pt.
            HStack(spacing: BookclubSpace.s1) {
                Image(systemName: club.state == .open ? "lock.open" : "lock")
                    .bookclubIcon(BookclubIcon.xs)

                Text(club.state == .open ? copy.clubOpen : copy.clubClosed)

                Text(verbatim: "·")

                Text(copy.clubMemberCount(memberCount))
            }
            .bookclubText(.labelSm)
            .foregroundStyle(BookclubColor.onSurfaceVariant)

            if let description = club.description, !description.isEmpty {
                Text(description)
                    .bookclubText(.bodyMd)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                    .fixedSize(horizontal: false, vertical: true)
                    .padding(.top, BookclubSpace.s1)
            }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }

    private var markImage: UIImage? {
        ClubImageCache.shared.image(for: club.id) ?? club.image?.bookclubImage
    }

    private var markImageURL: URL? { club.image?.bookclubImageURL }
}

/// The club's mark: its picked image if there is one, otherwise its initials on an
/// accent pair hashed from the name — so the same club is the same colour on every
/// screen and after every relaunch, and no two clubs in a list look alike.
///
/// Deliberately small. At 40–72pt the 64px image the API can carry is at or above
/// native resolution, which is the only size at which it is not a defect.
struct ClubMark: View {
    enum Size {
        /// A club's own screen.
        case lg
        /// A row or a card about one club.
        case md

        var side: CGFloat {
            switch self {
            case .lg: return 72
            case .md: return BookclubSpace.s6
            }
        }

        var initialsStyle: BookclubTextStyle {
            switch self {
            case .lg: return .headlineMd
            case .md: return .headlineSm
            }
        }
    }

    let name: String
    var image: UIImage?
    var url: URL?
    var size: Size = .md

    private var accent: BookclubAccent { BookclubAccent.forKey(name) }

    /// Up to two initials, from the first and last meaningful word. Portuguese club
    /// names are full of "do"/"da"/"de", which are not initials.
    private var initials: String {
        let skipped: Set<String> = ["do", "da", "de", "dos", "das", "e", "of", "the", "and"]
        let words = name
            .split(whereSeparator: { !$0.isLetter && !$0.isNumber })
            .filter { !skipped.contains($0.lowercased()) }

        guard let first = words.first else { return "?" }
        guard let last = words.last, words.count > 1 else {
            return String(first.prefix(2)).uppercased()
        }
        return (String(first.prefix(1)) + String(last.prefix(1))).uppercased()
    }

    var body: some View {
        art
            .frame(width: size.side, height: size.side)
            .background(accent.fill)
            .clipShape(RoundedRectangle(cornerRadius: BookclubRadius.sm, style: .continuous))
            .accessibilityHidden(true)
    }

    @ViewBuilder
    private var art: some View {
        if let image {
            Image(uiImage: image)
                .resizable()
                .scaledToFill()
        } else if let url {
            BookclubCachedRemoteImage(url: url) { image in
                Image(uiImage: image)
                    .resizable()
                    .scaledToFill()
            } placeholder: {
                typeset
            } failure: {
                typeset
            }
        } else {
            typeset
        }
    }

    private var typeset: some View {
        Text(initials)
            .bookclubText(size.initialsStyle)
            .foregroundStyle(accent.ink)
            .frame(maxWidth: .infinity, maxHeight: .infinity)
    }
}

/// Three numbers about the club, in the same shape Home uses for the reader's own
/// three. The club's data had no home before this: it was written as `ClubPulseCard`
/// and never rendered, so member and book counts were scattered through the header and
/// the section rows instead.
private struct ClubStatsStrip: View {
    let memberCount: Int
    let bookCount: Int
    let activeReadingCount: Int
    let copy: BookclubCopy

    var body: some View {
        BookclubCard(padding: BookclubSpace.cardPadding) {
            HStack(alignment: .top, spacing: BookclubSpace.stackSm) {
                ClubMetric(value: memberCount, label: copy.clubStatsMembers)
                ClubMetric(value: bookCount, label: copy.clubStatsBooks)
                ClubMetric(
                    value: activeReadingCount,
                    label: copy.clubStatsReading,
                    ink: BookclubColor.tertiary
                )
            }
            .frame(maxWidth: .infinity)
        }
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
            // Counted once per render. `activeReaderCounts` used to be a computed
            // property read once per row *and* once by `leadingBookID`, and each read
            // built a fresh grouping dictionary over every reading in the club — so a
            // ten-book club built twenty dictionaries per pass.
            let counts = activeReaderCounts
            let leader = leadingBookID(in: counts)

            VStack(spacing: BookclubSpace.gutter) {
                ForEach(orderedBooks) { book in
                    ClubBookRow(
                        club: club,
                        book: book,
                        readings: readings,
                        store: store,
                        copy: copy,
                        activeReaderCount: counts[book.id] ?? 0,
                        isMostRead: leader == book.id,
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
        var counts: [String: Int] = [:]
        for reading in readings where reading.outcome == nil {
            counts[reading.clubBookId, default: 0] += 1
        }
        return counts
    }

    /// Ties break on the book id so the fire mark does not hop between two books
    /// between launches.
    private func leadingBookID(in counts: [String: Int]) -> String? {
        counts.max {
            $0.value == $1.value ? $0.key > $1.key : $0.value < $1.value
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

    /// What this reader has done with this book. Resolved once and passed down.
    ///
    /// It used to be two computed properties over a third — `activeReading` and
    /// `latestReading` both read `ownReadings`, which filtered *and sorted* every
    /// reading in the club. `body`, `statusLabel`, `cardContent` and `actionView`
    /// between them read those seven times per render, so one row re-sorted the club's
    /// readings seven times and a ten-book club seventy.
    private struct ViewerReadings {
        var active: APIClubReading?
        var latest: APIClubReading?
    }

    /// One pass, no sort, no allocation: "latest" only needs the maximum `startedAt`,
    /// and a reader has at most one open reading of a given book.
    private var viewerReadings: ViewerReadings {
        guard let membershipID = club.viewerMembership?.id else { return ViewerReadings() }

        var result = ViewerReadings()
        for reading in readings
        where reading.clubMembershipId == membershipID && reading.clubBookId == book.id {
            if reading.outcome == nil { result.active = reading }
            if result.latest == nil || (reading.startedAt ?? "") > (result.latest?.startedAt ?? "") {
                result.latest = reading
            }
        }
        return result
    }

    private var localBook: LibraryBook? {
        store.books.first {
            $0.book.id == book.book.id ||
                ($0.book.externalId != nil && $0.book.externalId == book.book.externalId)
        }
    }

    private func statusLabel(_ viewer: ViewerReadings) -> String {
        if book.state == "archived" { return copy.clubArchivedBook }
        if viewer.active != nil { return copy.clubReadingNow }
        if let latest = viewer.latest, latest.outcome != nil { return copy.clubReadingFinished }
        return copy.clubBookNotStarted
    }

    var body: some View {
        let viewer = viewerReadings

        if let localBook, viewer.active != nil {
            NavigationLink(value: AppRoute.book(localBook.id)) {
                cardContent(viewer)
            }
            .buttonStyle(BookclubPressStyle())
            .accessibilityHint(copy.clubYouAreReading)
        } else {
            cardContent(viewer)
        }
    }

    private func cardContent(_ viewer: ViewerReadings) -> some View {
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

                        Text(statusLabel(viewer))
                            .bookclubText(.labelBold)
                            .foregroundStyle(BookclubColor.primary)
                            .padding(.top, BookclubSpace.s1)
                    }
                    .frame(maxWidth: .infinity, alignment: .leading)
                }

                if activeReaderCount > 0 || viewer.active != nil || isMostRead {
                    ClubBookSignals(
                        copy: copy,
                        activeReaderCount: activeReaderCount,
                        isReading: viewer.active != nil,
                        isMostRead: isMostRead
                    )
                }

                if viewer.active == nil, book.state != "archived" {
                    Button {
                        onStartReading(book)
                    } label: {
                        Label(
                            viewer.latest == nil ? copy.clubStartReading : copy.clubReadAgain,
                            systemImage: "book.closed"
                        )
                    }
                    .buttonStyle(BookclubButtonStyle(variant: .tonal, size: .sm, fullWidth: false))
                }
            }
            .frame(maxWidth: .infinity, alignment: .leading)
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

/// The leaderboard on the club's most-read book.
///
/// Everything it needs is derived **once**, in `standings`. The previous version had
/// `activeReadings` call `leadingBookID`, and `leadingBookID` build a grouping
/// dictionary over every reading in the club; `body` then read `activeReadings` four
/// times and `leadingBookTitle` once, so a single render rebuilt that dictionary five
/// times and re-sorted the rows four. SwiftUI does not memoise computed properties —
/// each access is a fresh evaluation.
private struct ClubCompetition: View {
    let books: [APIClubBook]
    let readings: [APIClubReading]
    let memberships: [APIClubMembership]
    let copy: BookclubCopy

    private struct Standings {
        var leadingBookID: String?
        var rows: [APIClubReading] = []
        /// Name lookup for the rows, so a leaderboard of *n* members is one pass over
        /// the roster instead of a linear scan per row.
        var membersByID: [String: APIClubMembership] = [:]
    }

    private var standings: Standings {
        var byBook: [String: [APIClubReading]] = [:]
        for reading in readings where reading.outcome == nil {
            byBook[reading.clubBookId, default: []].append(reading)
        }

        // Most active readers wins; the book id breaks a tie so the order is stable
        // across launches rather than dependent on dictionary iteration.
        let leader = byBook.max {
            $0.value.count == $1.value.count ? $0.key > $1.key : $0.value.count < $1.value.count
        }

        guard let leader else { return Standings(leadingBookID: nil) }

        return Standings(
            leadingBookID: leader.key,
            rows: leader.value.sorted { ($0.trackedPages ?? 0) > ($1.trackedPages ?? 0) },
            membersByID: Dictionary(memberships.map { ($0.id, $0) }, uniquingKeysWith: { first, _ in first })
        )
    }

    var body: some View {
        let standings = standings

        if standings.rows.isEmpty {
            ClubDetailEmptyRow(glyph: "trophy", text: copy.clubCompetitionEmpty)
        } else {
            BookclubCard(padding: 0) {
                VStack(alignment: .leading, spacing: 0) {
                    Text(title(for: standings))
                        .bookclubText(.headlineSm)
                        .foregroundStyle(BookclubColor.onSurface)
                        .fixedSize(horizontal: false, vertical: true)
                        .frame(maxWidth: .infinity, alignment: .leading)
                        .padding(BookclubSpace.cardPaddingLg)

                    ForEach(Array(standings.rows.enumerated()), id: \.element.id) { index, reading in
                        ClubCompetitionRow(
                            rank: index + 1,
                            reading: reading,
                            membership: standings.membersByID[reading.clubMembershipId],
                            copy: copy
                        )
                        if index < standings.rows.count - 1 {
                            BookclubRowDivider()
                        }
                    }
                }
            }
        }
    }

    private func title(for standings: Standings) -> String {
        books.first { $0.id == standings.leadingBookID }?.book.title ?? copy.clubCompetitionTitle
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
                            .bookclubIcon(BookclubIcon.md)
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

private struct ClubMetric: View {
    let value: Int
    let label: String
    var ink: Color = BookclubColor.onSurface

    var body: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.s1) {
            Text(value.formatted())
                .bookclubText(.headlineMd)
                .foregroundStyle(ink)
                .monospacedDigit()

            Text(label)
                .bookclubText(.labelSm)
                .foregroundStyle(BookclubColor.onSurfaceVariant)
                .fixedSize(horizontal: false, vertical: true)
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .accessibilityElement(children: .combine)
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
                                .bookclubIcon(BookclubIcon.sm)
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
                .bookclubIcon(BookclubIcon.md)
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
                    .bookclubIcon(BookclubIcon.xs)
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

    /// Reader and page count on one line rather than stacked. Four lines of which
    /// three were `label-sm` in the same colour is a form, not a row, and the status
    /// word repeated "Reading" down the whole list — it now lives in the trailing
    /// glyph, which is absent for an open reading. A cobalt icon on every single row
    /// is what `CLAUDE.md` means by an all-cobalt screen being a bank.
    private var detail: String {
        var parts: [String] = []
        if let memberName, !memberName.isEmpty { parts.append(memberName) }
        if let pages = reading.trackedPages { parts.append(copy.clubPages(pages)) }
        return parts.joined(separator: " · ")
    }

    var body: some View {
        HStack(spacing: BookclubSpace.stackSm) {
            VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                if let title = book?.book.title {
                    Text(title)
                        .bookclubText(.bodyMd)
                        .fontWeight(.medium)
                        .foregroundStyle(BookclubColor.onSurface)
                }

                if !detail.isEmpty {
                    Text(detail)
                        .bookclubText(.labelSm)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)
                }
            }
            .frame(maxWidth: .infinity, alignment: .leading)

            if reading.outcome != nil {
                Image(systemName: "checkmark.circle.fill")
                    .bookclubIcon(BookclubIcon.sm)
                    .foregroundStyle(BookclubColor.tertiary)
                    .accessibilityLabel(copy.clubReadingOutcome(reading.outcome))
            }
        }
        .padding(BookclubSpace.cardPadding)
    }
}

private extension String {
    var nilIfEmpty: String? { isEmpty ? nil : self }
}
