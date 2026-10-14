import Foundation
import SwiftUI

struct PageReactionPersonalizedClubPicker: View {
    let copy: BookclubCopy
    let options: [ClubBookAudienceOption]
    let isLoading: Bool
    let loaded: Bool
    let errorMessage: String?
    let onRetry: () -> Void
    let onDone: (Set<String>) -> Void
    @Environment(\.dismiss) private var dismiss
    @State private var selection: Set<String>

    init(
        copy: BookclubCopy,
        options: [ClubBookAudienceOption],
        initialSelection: Set<String>,
        isLoading: Bool,
        loaded: Bool,
        errorMessage: String?,
        onRetry: @escaping () -> Void,
        onDone: @escaping (Set<String>) -> Void
    ) {
        self.copy = copy
        self.options = options
        self.isLoading = isLoading
        self.loaded = loaded
        self.errorMessage = errorMessage
        self.onRetry = onRetry
        self.onDone = onDone
        _selection = State(initialValue: initialSelection.intersection(Set(options.map(\.clubBookID))))
    }

    private var validSelection: Set<String> {
        selection.intersection(Set(options.map(\.clubBookID)))
    }

    private var canApply: Bool {
        loaded && !isLoading && errorMessage == nil && !validSelection.isEmpty
    }

    var body: some View {
        BookclubPage(
            flow: .form,
            backdrop: .none,
            topPadding: BookclubSpace.stackMd,
            showsTopScrim: false
        ) {
            Text(copy.reactionsAudiencePersonalized)
                .bookclubText(.headlineMd)
                .foregroundStyle(BookclubColor.onSurface)
            Text(copy.reactionsAudiencePersonalizedBody)
                .bookclubText(.bodyMd)
                .foregroundStyle(BookclubColor.onSurfaceVariant)

            if isLoading {
                BookclubNotice(text: copy.bookNoteAudienceLoading, leading: .progress)
            } else if let errorMessage {
                BookclubNotice(text: errorMessage, isError: true)
                Button(copy.reactionsAudienceRetry, action: onRetry)
                    .buttonStyle(BookclubButtonStyle(variant: .text, size: .md))
            } else if loaded && options.isEmpty {
                BookclubNotice(text: copy.reactionsAudienceNoEligibleClubs)
            } else {
                ForEach(options.sorted { $0.clubName.localizedCaseInsensitiveCompare($1.clubName) == .orderedAscending }) { option in
                    clubOption(option)
                }
            }
        }
        .safeAreaInset(edge: .bottom, spacing: BookclubSpace.zero) {
            HStack(spacing: BookclubSpace.stackSm) {
                Button(copy.bookCancel) { dismiss() }
                    .buttonStyle(BookclubButtonStyle(variant: .ghost, size: .md))
                Button(copy.bookNoteAudienceDone) {
                    guard canApply else { return }
                    onDone(validSelection)
                    dismiss()
                }
                .buttonStyle(BookclubButtonStyle(variant: .solid, size: .md))
                .disabled(!canApply)
            }
            .padding(.horizontal, BookclubSpace.pageHorizontalInset)
            .padding(.top, BookclubSpace.s1)
            .padding(.bottom, BookclubSpace.s2)
            .background(BookclubColor.surface)
            .overlay(alignment: .top) {
                Rectangle().fill(BookclubColor.outlineVariant).frame(height: BookclubRadius.hairline)
            }
        }
        .onChange(of: options) { _, currentOptions in
            selection.formIntersection(Set(currentOptions.map(\.clubBookID)))
        }
    }

    private func clubOption(_ option: ClubBookAudienceOption) -> some View {
        let isSelected = selection.contains(option.clubBookID)
        return Button {
            if isSelected {
                selection.remove(option.clubBookID)
            } else {
                selection.insert(option.clubBookID)
            }
        } label: {
            HStack(alignment: .center, spacing: BookclubSpace.stackSm) {
                Image(systemName: "person.2.fill")
                    .bookclubIcon(BookclubIcon.md)
                    .frame(width: BookclubIcon.md, height: BookclubIcon.md)
                Text(option.clubName)
                    .bookclubText(.bodyMd)
                    .foregroundStyle(BookclubColor.onSurface)
                    .frame(maxWidth: .infinity, alignment: .leading)
                Image(systemName: isSelected ? "checkmark.circle.fill" : "circle")
                    .bookclubIcon(BookclubIcon.md)
                    .foregroundStyle(isSelected ? BookclubAccent.amber.ink : BookclubColor.outline)
                    .frame(width: BookclubIcon.md, height: BookclubIcon.md)
            }
            .padding(BookclubSpace.s2)
            .background(isSelected ? BookclubAccent.amber.fill : BookclubColor.surfaceContainerLowest)
            .clipShape(RoundedRectangle(cornerRadius: BookclubRadius.sm, style: .continuous))
            .overlay {
                RoundedRectangle(cornerRadius: BookclubRadius.sm, style: .continuous)
                    .stroke(isSelected ? BookclubAccent.amber.ink : BookclubColor.outlineVariant, lineWidth: BookclubRadius.hairline)
            }
        }
        .buttonStyle(BookclubPressStyle())
        .accessibilityLabel(option.clubName)
        .accessibilityAddTraits(isSelected ? .isSelected : [])
    }
}
