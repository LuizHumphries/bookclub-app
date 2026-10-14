import Foundation
import Observation
import PhotosUI
import SwiftUI
import UIKit

struct CreateClubView: View {
    let store: LibraryStore
    var onCreated: ((String) -> Void)?

    @Environment(AppSettings.self) private var settings
    @Environment(\.dismiss) private var dismiss
    @Environment(\.dynamicTypeSize) private var dynamicTypeSize
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @FocusState private var focusedField: Field?
    @State private var name = ""
    @State private var description = ""
    @State private var pickedPhoto: PhotosPickerItem?
    @State private var clubImage: UIImage?
    @State private var clubImageReference: String?
    @State private var clubImageErrorMessage: String?
    @State private var isShowingRulesInfo = false
    @State private var allowsReadingImport = true
    @State private var readingMode = ClubReadingMode.sharedReading
    @State private var sharedReadingDurationDays = 30
    @State private var lateJoinPolicy = ClubLateJoinPolicy.joinCurrent
    @State private var isSaving = false
    @State private var errorMessage: String?

    private enum Field { case name, description }
    private typealias PolicyOption = ClubRuleChoiceOption

    private var copy: BookclubCopy {
        BookclubCopy(language: settings.language)
    }

    var body: some View {
        BookclubPage(flow: .form, backdrop: .none) {
            VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                Text(copy.clubCreateTitle)
                    .bookclubText(.headlineLg)
                    .foregroundStyle(BookclubColor.onSurface)

                Text(copy.clubCreateSubtitle)
                    .bookclubText(.bodyLg)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                    .fixedSize(horizontal: false, vertical: true)
            }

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

            VStack(alignment: .leading, spacing: BookclubSpace.stackMd) {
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
                .accessibilityIdentifier("club.create.name")

                BookclubField(
                    label: copy.clubDescriptionLabel,
                    placeholder: copy.clubDescriptionPlaceholder,
                    text: $description,
                    isFocused: focusedField == .description,
                    submitLabel: .return,
                    inputAutocapitalization: .sentences,
                    axis: .vertical,
                    lineLimit: 4...6,
                    minHeight: BookclubSpace.controlHeight * 2,
                    fieldAlignment: .topLeading
                )
                .focused($focusedField, equals: .description)
            }

            clubRules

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

    private var clubRules: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.sectionContent) {
            VStack(alignment: .leading, spacing: BookclubSpace.tightGap) {
                HStack(alignment: .center, spacing: BookclubSpace.stackSm) {
                    Text(copy.clubRulesTitle)
                        .bookclubText(.headlineSm)
                        .foregroundStyle(BookclubColor.onSurface)
                        .frame(maxWidth: .infinity, alignment: .leading)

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

                Text(copy.clubRulesSubtitle)
                    .bookclubText(.bodyMd)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                    .fixedSize(horizontal: false, vertical: true)
            }

            VStack(alignment: .leading, spacing: BookclubSpace.relatedSiblings) {
                policyPicker(
                    title: copy.sharedReadingModeLabel,
                    options: ClubReadingMode.allCases.map {
                        PolicyOption(
                            id: $0.rawValue,
                            label: $0 == .sharedReading ? copy.sharedReadingModeShared : copy.sharedReadingModeFree
                        )
                    },
                    selectedID: readingMode.rawValue
                ) { id in
                    if let value = ClubReadingMode(rawValue: id) { readingMode = value }
                }

                if readingMode == .sharedReading {
                    VStack(alignment: .leading, spacing: BookclubSpace.relatedSiblings) {
                        ClubDurationField(days: $sharedReadingDurationDays, copy: copy)
                        policyPicker(
                            title: copy.sharedReadingLateJoinLabel,
                            options: ClubLateJoinPolicy.allCases.map {
                                PolicyOption(
                                    id: $0.rawValue,
                                    label: $0 == .joinCurrent ? copy.sharedReadingLateJoinCurrent : copy.sharedReadingLateJoinNext
                                )
                            },
                            selectedID: lateJoinPolicy.rawValue
                        ) { id in
                            if let value = ClubLateJoinPolicy(rawValue: id) { lateJoinPolicy = value }
                        }
                    }
                    .transition(.opacity.combined(with: .move(edge: .top)))
                }

                policyPicker(
                    title: copy.clubRuleImportLabel,
                    options: [
                        PolicyOption(id: "yes", label: copy.clubRuleImportAllowed),
                        PolicyOption(id: "no", label: copy.clubRuleImportNotAllowed)
                    ],
                    selectedID: allowsReadingImport ? "yes" : "no"
                ) { id in
                    allowsReadingImport = id == "yes"
                }
            }
            .animation(
                reduceMotion ? nil : BookclubMotion.standard,
                value: readingMode
            )
        }
    }

    private func policyPicker(
        title: String,
        options: [PolicyOption],
        selectedID: String,
        onSelect: @escaping (String) -> Void
    ) -> some View {
        VStack(alignment: .leading, spacing: BookclubSpace.s1) {
            Text(title)
                .bookclubText(.labelBold)
                .foregroundStyle(BookclubColor.onSurfaceVariant)

            ClubRuleChoiceGrid(
                options: options,
                selectedID: selectedID,
                copy: copy,
                onSelect: onSelect
            )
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
