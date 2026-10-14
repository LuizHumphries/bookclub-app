import Foundation
import Observation
import PhotosUI
import SwiftUI
import UIKit

/// Edits a club's profile, rules and, for the owner, reaches invitations and deletion.
/// State, init and the save/image actions live here.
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
    @State var pickedPhoto: PhotosPickerItem?
    @State var clubImage: UIImage?
    @State var clubImageReference: String?
    @State var clubImageChanged = false
    @State var clubImageErrorMessage: String?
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
        _clubImage = State(
            initialValue: club.isRestricted
                ? nil
                : (ClubImageCache.shared.image(for: club.id, version: club.updatedAt)
                    ?? club.image?.bookclubImage)
        )
        _clubImageReference = State(initialValue: club.isRestricted ? nil : club.image)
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
            let imageUpdate: String?? = clubImageChanged ? .some(clubImageReference) : nil
            let updated = try await service.updateClub(
                id: club.id,
                name: submittedName,
                description: submittedDescription,
                image: imageUpdate,
                allowsReadingImport: allowsReadingImport,
                readingMode: readingMode,
                sharedReadingDurationDays: readingMode == .sharedReading ? sharedReadingDurationDays : nil,
                lateJoinPolicy: readingMode == .sharedReading ? lateJoinPolicy : nil
            )
            if clubImageChanged, let clubImage {
                ClubImageCache.shared.insert(clubImage, for: club.id, version: updated.updatedAt)
            } else if clubImageChanged {
                ClubImageCache.shared.remove(for: club.id)
            }
            onSaved(updated)
            dismiss()
        } catch is CancellationError {
            return
        } catch {
            errorMessage = localizedAPIErrorMessage(for: error, copy: copy, fallback: copy.clubSettingsFailed)
        }
    }

    func loadClubImage(_ item: PhotosPickerItem?) async {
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

    /// A refresh can replace the projection while this sheet is presented.
    /// Retire every field that belonged to the formerly visible profile so a
    /// stale name, description, or locally cached artwork cannot be submitted
    /// or remain on screen after access is masked.
    func retireRestrictedFields() {
        clubImage = nil
        clubImageReference = nil
        clubImageChanged = false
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
                        remoteImage: club.isRestricted || clubImageChanged ? nil : club.image,
                        localImage: clubImage,
                        imageErrorMessage: clubImageErrorMessage,
                        pickedPhoto: $pickedPhoto,
                        name: nameBinding,
                        description: descriptionBinding,
                        nameWasEdited: nameWasEdited,
                        descriptionWasEdited: descriptionWasEdited,
                        nameError: nameError,
                        focus: $focusedField,
                        onRemoveImage: {
                            clubImage = nil
                            clubImageReference = nil
                            clubImageChanged = true
                            clubImageErrorMessage = nil
                        }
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
        .onChange(of: pickedPhoto) { _, item in
            guard item != nil else { return }
            Task { await loadClubImage(item) }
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
