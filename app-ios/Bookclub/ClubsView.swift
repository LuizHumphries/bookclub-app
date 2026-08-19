import Foundation
import SwiftUI
import UIKit

// MARK: - Club transport

enum ClubState: String, Hashable, Sendable {
    case open
    case closed
    case unknown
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

struct APIClubMembership: Decodable, Hashable, Sendable {
    let id: String
    let role: String
    let state: String
    let joinedAt: String?
    let blockedAt: String?
    let createdAt: String
    let updatedAt: String
    let user: APIClubUser?
}

struct APIClub: Decodable, Hashable, Sendable, Identifiable {
    let id: String
    let name: String
    let description: String?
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

struct APIClubInvitation: Decodable, Hashable, Sendable {
    let id: String?
    let token: String
    let expiresAt: String?
}

private struct ClubUpdateRequest: Encodable {
    let name: String?
    let description: String?
    let importCountingPolicy: ClubImportCountingPolicy?
    let importedReadingPointPolicy: ClubImportedReadingPointPolicy?
    let clientMutationId: String

    private enum CodingKeys: String, CodingKey {
        case name
        case description
        case importCountingPolicy
        case importedReadingPointPolicy
        case clientMutationId
    }

    func encode(to encoder: Encoder) throws {
        var container = encoder.container(keyedBy: CodingKeys.self)
        try container.encodeIfPresent(name, forKey: .name)
        try container.encodeIfPresent(description, forKey: .description)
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

    func createClub(name: String, description: String?) async throws -> APIClub {
        try await client.post(
            path: "v1/clubs",
            body: ClubMutationRequest(
                name: name,
                description: description,
                clientMutationId: UUID().uuidString
            ),
            response: APIClub.self,
            authenticated: true
        ).value
    }

    func updateClub(
        id: String,
        importCountingPolicy: ClubImportCountingPolicy?,
        importedReadingPointPolicy: ClubImportedReadingPointPolicy?
    ) async throws -> APIClub {
        try await client.patch(
            path: "v1/clubs/\(id)",
            body: ClubUpdateRequest(
                name: nil,
                description: nil,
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
        BookclubPage(showsPattern: false) {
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
                importCountingPolicy: importCountingPolicy,
                importedReadingPointPolicy: importedReadingPointPolicy
            )
            guard let summary else {
                errorMessage = copy.clubCreateFailed
                return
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
                        ClubColorMark(key: copy.clubRulesInfoTitle, icon: "slider.horizontal.3")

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
    let service: ClubService
    let bookSearchService: BookSearchService

    @Environment(AppSettings.self) private var settings
    @State private var club: APIClub?
    @State private var memberships: [APIClubMembership] = []
    @State private var books: [APIClubBook] = []
    @State private var readings: [APIClubReading] = []
    @State private var isLoading = false
    @State private var errorMessage: String?
    @State private var isShowingBookPicker = false
    @State private var isShowingInvite = false

    private var copy: BookclubCopy {
        BookclubCopy(language: settings.language)
    }

    var body: some View {
        BookclubPage(showsPattern: false) {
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
                onInvite: { isShowingInvite = true }
            )

            ClubPulseCard(
                clubName: club.name,
                memberCount: memberships.count,
                bookCount: books.filter { $0.state != "archived" }.count,
                activeReadingCount: readings.filter { $0.outcome == nil }.count,
                trackedPages: readings.compactMap(\.trackedPages).reduce(0, +),
                copy: copy
            )

            ClubSectionHeader(title: copy.clubMembersTitle)
            if memberships.isEmpty {
                ClubDetailEmptyRow(glyph: "person.2", text: copy.clubNoMembers)
            } else {
                BookclubCard(padding: 0) {
                    ForEach(Array(memberships.enumerated()), id: \.element.id) { index, membership in
                        ClubMemberRow(membership: membership, copy: copy)
                        if index < memberships.count - 1 { BookclubRowDivider() }
                    }
                }
            }

            ClubSectionHeader(
                title: copy.clubBooksTitle,
                actionLabel: copy.clubAddBookAction,
                actionIcon: "plus",
                action: { isShowingBookPicker = true }
            )
            if books.isEmpty {
                VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                    ClubDetailEmptyRow(glyph: "book.closed", text: copy.clubNoBooks)

                    Button {
                        isShowingBookPicker = true
                    } label: {
                        Label(copy.clubAddBookAction, systemImage: "plus")
                    }
                    .buttonStyle(BookclubButtonStyle(variant: .tonal, size: .md, fullWidth: false))
                }
            } else {
                VStack(spacing: BookclubSpace.gutter) {
                    ForEach(books) { clubBook in
                        BookclubCard(padding: BookclubSpace.cardPadding) {
                            HStack(spacing: BookclubSpace.gutter) {
                                BookclubCover(
                                    title: clubBook.book.title,
                                    url: clubBook.book.coverURL,
                                    size: .sm
                                )
                                VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                                    Text(clubBook.book.title)
                                        .bookclubText(.headlineSm)
                                        .foregroundStyle(BookclubColor.onSurface)
                                    Text(clubBook.book.authorLine)
                                        .bookclubText(.bodyMd)
                                        .foregroundStyle(BookclubColor.onSurfaceVariant)
                                        .lineLimit(2)
                                }
                                .frame(maxWidth: .infinity, alignment: .leading)
                            }
                        }
                    }
                }
            }

            ClubSectionHeader(title: copy.clubReadingsTitle)
            if readings.isEmpty {
                ClubDetailEmptyRow(glyph: "book.pages", text: copy.clubNoReadings)
            } else {
                VStack(spacing: BookclubSpace.s1) {
                    ForEach(readings) { reading in
                        ClubReadingRow(reading: reading, copy: copy)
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
    let onInvite: () -> Void

    private var isOwner: Bool { club.viewerMembership?.role == "owner" }

    var body: some View {
        BookclubCard(padding: BookclubSpace.cardPaddingLg) {
            VStack(alignment: .leading, spacing: BookclubSpace.stackMd) {
                HStack(alignment: .top, spacing: BookclubSpace.gutter) {
                    HStack(alignment: .top, spacing: BookclubSpace.gutter) {
                        ClubColorMark(key: club.name, icon: "person.3.fill")

                        Text(club.name)
                            .bookclubText(.headlineLg)
                            .foregroundStyle(BookclubColor.onSurface)
                            .fixedSize(horizontal: false, vertical: true)
                    }
                    .frame(maxWidth: .infinity, alignment: .leading)

                    Spacer(minLength: BookclubSpace.s1)

                    if isOwner {
                        Button(action: onInvite) {
                            Image(systemName: "person.badge.plus")
                                .font(.system(size: 18, weight: .medium))
                                .foregroundStyle(BookclubColor.primary)
                                .frame(width: BookclubSpace.tapTarget, height: BookclubSpace.tapTarget)
                                .background(BookclubColor.primaryTint10)
                                .clipShape(Circle())
                        }
                        .buttonStyle(BookclubPressStyle())
                        .accessibilityLabel(copy.clubInviteAction)
                    }
                }

                HStack(spacing: BookclubSpace.s1) {
                    Image(systemName: club.state == .open ? "circle.fill" : "lock.fill")
                        .font(.system(size: 10, weight: .bold))

                    Text(club.state == .open ? copy.clubOpen : copy.clubClosed)
                        .bookclubText(.labelBold)
                }
                .foregroundStyle(BookclubColor.primary)
                .padding(.horizontal, BookclubSpace.stackSm)
                .frame(minHeight: BookclubSpace.controlHeightSm)
                .background(BookclubColor.primaryTint10)
                .clipShape(Capsule())

                if let description = club.description, !description.isEmpty {
                    Text(description)
                        .bookclubText(.bodyMd)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)
                        .fixedSize(horizontal: false, vertical: true)
                }
            }
            .frame(maxWidth: .infinity, alignment: .leading)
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

                    ClubColorMark(key: clubName, icon: "chart.line.uptrend.xyaxis")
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
    let key: String
    let icon: String

    private var accent: BookclubAccent { BookclubAccent.forKey(key) }

    var body: some View {
        Image(systemName: icon)
            .font(.system(size: 20, weight: .medium))
            .foregroundStyle(accent.ink)
            .frame(width: BookclubSpace.s6, height: BookclubSpace.s6)
            .background(accent.fill)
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
                            ClubColorMark(key: clubName, icon: "person.badge.plus")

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
                ClubColorMark(key: clubName, icon: "checkmark.circle.fill")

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

    private var name: String { membership.user?.name ?? copy.clubMemberFallback }
    private var stateLabel: String? {
        membership.state == "active" ? nil : copy.clubMemberBlocked
    }

    var body: some View {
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
        }
        .padding(.horizontal, BookclubSpace.cardPaddingLg)
        .padding(.vertical, BookclubSpace.stackSm)
        .frame(minHeight: BookclubSpace.s6 + BookclubSpace.stackSm)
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
    let copy: BookclubCopy

    var body: some View {
        HStack(spacing: BookclubSpace.stackSm) {
            Image(systemName: reading.pointEligible == true ? "checkmark.circle.fill" : "book.closed")
                .foregroundStyle(
                    reading.pointEligible == true ? BookclubColor.tertiary : BookclubColor.outline
                )
            VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                Text(copy.clubReadingOutcome(reading.outcome))
                    .bookclubText(.bodyMd)
                    .fontWeight(.medium)
                    .foregroundStyle(BookclubColor.onSurface)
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
