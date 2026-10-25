import Foundation
import Observation
import SwiftUI
import UIKit

/// Form for creating a club: artwork, name, description and rules.
/// State and the save action live here.
/// Android counterpart: `CreateClubScreen`.
struct CreateClubView: View {
    @Environment(\.accountCapacityLimits) private var accountLimits
    let store: LibraryStore
    var onCreated: ((String) -> Void)?

    @Environment(AppSettings.self) var settings
    @Environment(\.dismiss) var dismiss
    @FocusState var focusedField: ClubCreateField?
    @State var name = ""
    @State var description = ""
    @State var avatarPreset: String?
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
                avatarPreset: avatarPreset,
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
            if (error as? APIClientError)?.errorCode?.rawValue == "USER_CLUB_LIMIT_REACHED", let accountLimits {
                errorMessage = copy.clubLimitSheetBody(maxOpenOwnedClubs: accountLimits.maxOpenOwnedClubs,
                    maxTotalMemberships: accountLimits.maxTotalMemberships)
            } else {
                errorMessage = clubCreateErrorMessage(for: error, copy: copy)
            }
        }
    }

    var body: some View {
        BookclubPage(flow: .form, backdrop: .none) {
            ClubCreateHeader(copy: copy)

            ClubAvatarPicker(
                copy: copy,
                clubName: name,
                clubID: "",
                preset: $avatarPreset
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
    }
}
