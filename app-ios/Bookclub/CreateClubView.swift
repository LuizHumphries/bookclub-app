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

struct ClubImagePicker: View {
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
                        .foregroundStyle(BookclubColor.onSurfaceVariant)

                    HStack(spacing: BookclubSpace.stackSm) {
                        PhotosPicker(
                            selection: $selectedItem,
                            matching: .images,
                            preferredItemEncoding: .current,
                            photoLibrary: .shared()
                        ) {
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

struct ClubDurationField: View {
    @Binding var days: Int
    let copy: BookclubCopy

    var body: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.s1) {
            Text(copy.sharedReadingDurationLabel)
                .bookclubText(.labelBold)
                .foregroundStyle(BookclubColor.onSurfaceVariant)

            Stepper(value: $days, in: 1...365) {
                Text(copy.sharedReadingDays(days))
                    .bookclubText(.bodyMd)
                    .foregroundStyle(BookclubColor.onSurface)
                    .monospacedDigit()
            }
        }
    }
}

struct ClubPhotoPickerLabel: View {
    let title: String

    var body: some View {
        Text(title)
            .bookclubText(.labelBold)
            .foregroundStyle(BookclubColor.primary)
            .frame(minHeight: BookclubSpace.tapTarget)
            .contentShape(Rectangle())
    }
}

struct ClubRuleChoiceOption: Identifiable, Hashable {
    let id: String
    let label: String
}

struct ClubRuleInfoDetail: Identifiable {
    let id: String
    let label: String
    let explanation: String
}

/// Shared rule controls for Create and Settings. Choices stack one per row at full width, so a
/// label reads on a single line at any type size instead of wrapping inside a half-width cell,
/// and the two options of a rule are compared down a column the way a list is read. The mark
/// sits at the trailing edge on the row's centre line — where a list confirms the chosen row —
/// rather than beside the first line of a label that may wrap. The selected choice reads in
/// cobalt: `primary-fixed` behind `on-primary-fixed-variant`, the same pair the view-mode
/// toggle uses, because cobalt carries every active state.
struct ClubRuleChoiceGrid: View {
    let options: [ClubRuleChoiceOption]
    let selectedID: String?
    let copy: BookclubCopy
    let onSelect: (String) -> Void

    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    var body: some View {
        VStack(spacing: BookclubSpace.s1) {
            ForEach(options) { option in
                optionCell(option)
            }
        }
    }

    private func optionCell(_ option: ClubRuleChoiceOption) -> some View {
        let isSelected = selectedID == option.id

        return Button {
            guard !isSelected else { return }
            withAnimation(reduceMotion ? nil : BookclubMotion.standard) {
                onSelect(option.id)
            }
        } label: {
            HStack(spacing: BookclubSpace.stackSm) {
                Text(option.label)
                    .bookclubText(.labelBold)
                    .foregroundStyle(
                        isSelected
                            ? BookclubColor.onPrimaryFixedVariant
                            : BookclubColor.onSurface
                    )
                    .multilineTextAlignment(.leading)
                    .fixedSize(horizontal: false, vertical: true)
                    .frame(maxWidth: .infinity, alignment: .leading)

                Image(systemName: isSelected ? "checkmark.circle.fill" : "circle")
                    .bookclubIcon(BookclubIcon.md)
                    .foregroundStyle(
                        isSelected
                            ? BookclubColor.onPrimaryFixedVariant
                            : BookclubColor.outline
                    )
            }
            .padding(.horizontal, BookclubSpace.stackSm)
            .padding(.vertical, BookclubSpace.stackSm)
            .frame(maxWidth: .infinity, minHeight: BookclubSpace.controlHeight)
            .background(
                isSelected
                    ? BookclubColor.primaryFixed
                    : BookclubColor.surfaceContainerLowest
            )
            .overlay {
                RoundedRectangle(cornerRadius: BookclubRadius.sm, style: .continuous)
                    .stroke(
                        isSelected ? BookclubColor.primary : BookclubColor.outlineVariant,
                        lineWidth: isSelected ? BookclubRadius.avatarRing : BookclubRadius.hairline
                    )
            }
            .clipShape(RoundedRectangle(cornerRadius: BookclubRadius.sm, style: .continuous))
            .contentShape(RoundedRectangle(cornerRadius: BookclubRadius.sm, style: .continuous))
        }
        .buttonStyle(BookclubPressStyle())
        .accessibilityLabel(option.label)
        .accessibilityValue(isSelected ? copy.selectedOption : copy.unselectedOption)
        .accessibilityAddTraits(isSelected ? .isSelected : [])
    }
}

struct ClubRulesInfoSheet: View {
    let copy: BookclubCopy

    @Environment(\.dismiss) private var dismiss

    var body: some View {
        NavigationStack {
            BookclubPage(flow: .form, backdrop: .none, topPadding: BookclubSpace.s2) {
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
                    icon: "book.closed",
                    title: copy.sharedReadingModeLabel,
                    description: copy.clubRuleModeInfoBody,
                    details: [
                        ClubRuleInfoDetail(
                            id: "free-choice",
                            label: copy.clubRuleModeFreeInfoLabel,
                            explanation: copy.clubRuleModeFreeInfoExplanation
                        ),
                        ClubRuleInfoDetail(
                            id: "shared-reading",
                            label: copy.clubRuleModeSharedInfoLabel,
                            explanation: copy.clubRuleModeSharedInfoExplanation
                        )
                    ]
                )

                ClubRulesInfoBlock(
                    icon: "calendar",
                    title: copy.sharedReadingDurationLabel,
                    description: copy.clubRuleDurationInfoBody,
                    details: [ClubRuleInfoDetail(id: "duration", label: copy.sharedReadingDurationLabel, explanation: copy.clubRuleDurationInfoDetail)]
                )

                ClubRulesInfoBlock(
                    icon: "person.2",
                    title: copy.sharedReadingLateJoinLabel,
                    description: copy.clubRuleLateJoinInfoBody,
                    details: [
                        ClubRuleInfoDetail(id: "join-current", label: copy.clubRuleLateJoinCurrentInfoLabel, explanation: copy.clubRuleLateJoinCurrentInfoExplanation),
                        ClubRuleInfoDetail(id: "wait-next", label: copy.clubRuleLateJoinNextInfoLabel, explanation: copy.clubRuleLateJoinNextInfoExplanation)
                    ]
                )

                ClubRulesInfoBlock(
                    icon: "arrow.down.to.line",
                    title: copy.clubRuleImportInfoTitle,
                    description: copy.clubRuleImportInfoBody,
                    details: [
                        ClubRuleInfoDetail(id: "imports-allowed", label: copy.clubRuleImportAllowedInfoLabel, explanation: copy.clubRuleImportAllowedInfoExplanation),
                        ClubRuleInfoDetail(id: "imports-not-allowed", label: copy.clubRuleImportNotAllowedInfoLabel, explanation: copy.clubRuleImportNotAllowedInfoExplanation)
                    ]
                )
            }
            .navigationTitle(copy.clubRulesInfoTitle)
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .topBarTrailing) {
                    Button { dismiss() } label: {
                        Image(systemName: "xmark")
                            .bookclubIcon(BookclubIcon.sm)
                            .foregroundStyle(BookclubColor.onSurface)
                            .frame(width: BookclubSpace.tapTarget, height: BookclubSpace.tapTarget)
                            .contentShape(Rectangle())
                    }
                    .accessibilityLabel(copy.closeAction)
                }
            }
        }
        .bookclubSheet([.medium, .large])
    }
}

struct ClubRulesInfoBlock: View {
    let icon: String
    let title: String
    let description: String
    let details: [ClubRuleInfoDetail]

    @Environment(\.dynamicTypeSize) private var dynamicTypeSize

    var bodyView: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackMd) {
            HStack(spacing: BookclubSpace.stackSm) {
                Image(systemName: icon)
                    .bookclubIcon(BookclubIcon.md)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                    .frame(width: BookclubSpace.tapTarget, height: BookclubSpace.tapTarget)
                    .background(BookclubColor.surfaceContainerHigh)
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
                ForEach(details) { detail in
                    let strongStyle = BookclubTextStyle.bodyMdStrong
                    let detailText = Text(detail.label)
                        .font(Font(strongStyle.resolved(for: dynamicTypeSize)))
                        .foregroundColor(BookclubColor.onSurface)
                        + Text(": ")
                        .foregroundColor(BookclubColor.onSurface)
                        + Text(detail.explanation)
                        .foregroundColor(BookclubColor.onSurfaceVariant)

                    detailText
                        .bookclubText(.bodyMd)
                        .fixedSize(horizontal: false, vertical: true)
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
