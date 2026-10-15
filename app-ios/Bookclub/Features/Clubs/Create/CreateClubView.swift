import Foundation
import Observation
import PhotosUI
import SwiftUI
import UIKit

/// Form for creating a club: artwork, name, description and rules.
/// State and the save/image actions live here.
/// Android counterpart: `CreateClubScreen`.
struct CreateClubView: View {
    let store: LibraryStore
    var onCreated: ((String) -> Void)?

    @Environment(AppSettings.self) var settings
    @Environment(\.dismiss) var dismiss
    @FocusState var focusedField: ClubCreateField?
    @State var name = ""
    @State var description = ""
    @State var pickedPhoto: PhotosPickerItem?
    @State var clubImage: UIImage?
    @State var clubImageReference: String?
    @State var clubImageErrorMessage: String?
    @State var isShowingRulesInfo = false
    @State var allowsReadingImport = true
    @State var readingMode = ClubReadingMode.sharedReading
    @State var sharedReadingDurationDays = 30
    @State var lateJoinPolicy = ClubLateJoinPolicy.joinCurrent
    @State var isSaving = false
    @State var errorMessage: String?

    var copy: BookclubCopy {
        BookclubCopy(language: settings.language)
    }

    var nameError: String? {
        name.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty && errorMessage != nil ? copy.enterName : nil
    }

    func save() async {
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
                readingMode: readingMode,
                sharedReadingDurationDays: readingMode == .sharedReading ? sharedReadingDurationDays : nil,
                lateJoinPolicy: readingMode == .sharedReading ? lateJoinPolicy : nil,
                allowsReadingImport: allowsReadingImport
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
            errorMessage = clubCreateErrorMessage(for: error, copy: copy)
        }
    }

    func loadClubImage(_ item: PhotosPickerItem?) async {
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

    var body: some View {
        BookclubPage(flow: .form, backdrop: .none) {
            ClubCreateHeader(copy: copy)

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

            ClubCreateFields(
                copy: copy,
                name: $name,
                description: $description,
                nameError: nameError,
                focus: $focusedField
            )

            ClubCreateRulesSection(
                copy: copy,
                readingMode: $readingMode,
                sharedReadingDurationDays: $sharedReadingDurationDays,
                lateJoinPolicy: $lateJoinPolicy,
                allowsReadingImport: $allowsReadingImport,
                onShowInfo: { isShowingRulesInfo = true }
            )

            if let errorMessage {
                BookclubNotice(text: errorMessage, isError: true)
            }

            Button {
                Task { await save() }
            } label: {
                Text(copy.clubCreateSubmit)
            }
            .buttonStyle(BookclubButtonStyle(variant: .solid, size: .lg, isLoading: isSaving))
            .accessibilityIdentifier("club.create.submit")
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
}
