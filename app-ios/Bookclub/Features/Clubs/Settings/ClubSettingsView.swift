import Foundation
import Observation
import SwiftUI
import UIKit

/// Edits a club's profile, rules and, for the owner, reaches invitations and deletion.
/// State, init and the save action live here.
/// Android counterpart: `ClubSettingsSheet`.
struct ClubSettingsView: View {
    let club: APIClub
    let service: ClubService
    let onSaved: (APIClub) -> Void
    let onInvitationsClubUpdated: @MainActor (APIClub) -> Void
    let onDeleted: () -> Void

    @Environment(\.dismiss) var dismiss
    @Environment(AppSettings.self) var settings
    @Environment(\.dynamicTypeSize) var dynamicTypeSize
    @Environment(\.accessibilityReduceMotion) var reduceMotion
    @State var avatarPreset: String?
    @State var avatarPresetChanged = false
    @State var name: String
    @State var nameWasEdited = false
    @State var description: String
    @State var descriptionWasEdited = false
    @State var allowsReadingImport: Bool
    @State var readingMode: ClubReadingMode
    @State var sharedReadingDurationDays: Int
    @State var lateJoinPolicy: ClubLateJoinPolicy
    @State var isSaving = false
    @State var errorMessage: String?
    @State var isShowingDelete = false
    @State var isShowingRulesInfo = false
    @FocusState var focusedField: ClubSettingsField?

    var copy: BookclubCopy { BookclubCopy(language: settings.language) }

    var surfaceCapabilities: ClubDetailSurfaceCapabilities {
        ClubDetailSurfaceCapabilities.resolve(club: club)
    }

    var canEditSettings: Bool {
        surfaceCapabilities.canEditSettings
    }

    var avatarPresetBinding: Binding<String?> {
        Binding(
            get: { avatarPreset },
            set: {
                avatarPresetChanged = true
                avatarPreset = $0
            }
        )
    }

    var nameBinding: Binding<String> {
        Binding(
            get: { name },
            set: {
                nameWasEdited = true
                name = $0
            }
        )
    }

    var descriptionBinding: Binding<String> {
        Binding(
            get: { description },
            set: {
                descriptionWasEdited = true
                description = $0
            }
        )
    }

    init(
        club: APIClub,
        service: ClubService,
        onSaved: @escaping (APIClub) -> Void,
        onInvitationsClubUpdated: @escaping @MainActor (APIClub) -> Void,
        onDeleted: @escaping () -> Void
    ) {
        self.club = club
        self.service = service
        self.onSaved = onSaved
        self.onInvitationsClubUpdated = onInvitationsClubUpdated
        self.onDeleted = onDeleted
        _avatarPreset = State(initialValue: club.isRestricted ? nil : club.avatarPreset)
        _name = State(initialValue: club.isRestricted ? "" : club.name)
        _description = State(initialValue: club.isRestricted ? "" : (club.description ?? ""))
        _allowsReadingImport = State(initialValue: club.allowsReadingImport ?? true)
        _readingMode = State(initialValue: ClubReadingMode(rawValue: club.readingMode ?? "free_choice") ?? .freeChoice)
        _sharedReadingDurationDays = State(initialValue: club.sharedReadingDurationDays ?? 30)
        _lateJoinPolicy = State(initialValue: ClubLateJoinPolicy(rawValue: club.lateJoinPolicy ?? "wait_for_next") ?? .waitForNext)
    }

    var deletionIsAvailable: Bool {
        surfaceCapabilities.canDeleteClub
    }

    var nameError: String? {
        name.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty && errorMessage != nil ? copy.enterName : nil
    }

    func save() async {
        guard canEditSettings else {
            errorMessage = club.state == .closed
                ? copy.clubClosedNotice
                : copy.clubUnknownStateNotice
            return
        }
        let trimmedName = name.trimmingCharacters(in: .whitespacesAndNewlines)
        guard club.isRestricted && !nameWasEdited || !trimmedName.isEmpty else {
            errorMessage = copy.enterName
            return
        }

        let submittedName: String? = nameWasEdited || !club.isRestricted ? trimmedName : nil
        let submittedDescription: String?? = if descriptionWasEdited || !club.isRestricted {
            .some(description.trimmingCharacters(in: .whitespacesAndNewlines).nilIfEmpty)
        } else {
            nil
        }

        isSaving = true
        errorMessage = nil
        defer { isSaving = false }

        do {
            let avatarUpdate: String?? = avatarPresetChanged ? .some(avatarPreset) : nil
            let updated = try await service.updateClub(
                id: club.id,
                name: submittedName,
                description: submittedDescription,
                avatarPreset: avatarUpdate,
                allowsReadingImport: allowsReadingImport,
                readingMode: readingMode,
                sharedReadingDurationDays: readingMode == .sharedReading ? sharedReadingDurationDays : nil,
                lateJoinPolicy: readingMode == .sharedReading ? lateJoinPolicy : nil
            )
            onSaved(updated)
            dismiss()
        } catch is CancellationError {
            return
        } catch {
            errorMessage = localizedAPIErrorMessage(for: error, copy: copy, fallback: copy.clubSettingsFailed)
        }
    }

    /// A refresh can replace the projection while this sheet is presented.
    /// Retire every field that belonged to the formerly visible profile so a
    /// stale name, description, or locally cached artwork cannot be submitted
    /// or remain on screen after access is masked.
    func retireRestrictedFields() {
        avatarPreset = nil
        avatarPresetChanged = false
        name = ""
        nameWasEdited = false
        description = ""
        descriptionWasEdited = false
    }

    var body: some View {
        NavigationStack {
            BookclubPage(flow: .form, backdrop: .none, topPadding: BookclubSpace.s2) {
                VStack(alignment: .leading, spacing: BookclubSpace.stackMd) {
                    ClubSettingsNotices(club: club, copy: copy)

                    ClubSettingsFields(
                        copy: copy,
                        isRestricted: club.isRestricted,
                        clubID: club.id,
                        avatarPreset: avatarPresetBinding,
                        name: nameBinding,
                        description: descriptionBinding,
                        nameWasEdited: nameWasEdited,
                        descriptionWasEdited: descriptionWasEdited,
                        nameError: nameError,
                        focus: $focusedField
                    )

                    ClubSettingsRulesSection(
                        copy: copy,
                        readingMode: $readingMode,
                        sharedReadingDurationDays: $sharedReadingDurationDays,
                        lateJoinPolicy: $lateJoinPolicy,
                        allowsReadingImport: $allowsReadingImport,
                        onShowInfo: { isShowingRulesInfo = true }
                    )

                    if surfaceCapabilities.canManageInvitations {
                        ClubSettingsInvitationsLink(
                            clubID: club.id,
                            service: service,
                            copy: copy,
                            onClubUpdated: onInvitationsClubUpdated
                        )
                    }

                    if let errorMessage {
                        BookclubNotice(text: errorMessage, isError: true)
                    }

                    Button {
                        Task { await save() }
                    } label: {
                        Text(copy.clubSettingsSave)
                    }
                    .buttonStyle(BookclubButtonStyle(variant: .solid, size: .lg, isLoading: isSaving))
                    .disabled(isSaving || !canEditSettings)

                    if surfaceCapabilities.canDeleteClub {
                        ClubSettingsDeleteAction(
                            copy: copy,
                            isEnabled: deletionIsAvailable && !isSaving,
                            onDelete: { isShowingDelete = true }
                        )
                    }
                }
            }
            .navigationTitle(copy.clubSettingsTitle)
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ClubSettingsToolbar(copy: copy, onCancel: { dismiss() })
            }
        }
        .onChange(of: club.isRestricted) { _, isRestricted in
            guard isRestricted else { return }
            retireRestrictedFields()
        }
        .modifier(ClubSettingsSheets(
            club: club,
            service: service,
            copy: copy,
            canDelete: deletionIsAvailable,
            isShowingDelete: $isShowingDelete,
            isShowingRulesInfo: $isShowingRulesInfo,
            onDeleted: onDeleted
        ))
        .bookclubSheet([.medium, .large])
    }
}
