import Foundation
import SwiftUI

struct ReactionsJumpPageSheet: View {
    let copy: BookclubCopy
    let totalPages: Int
    let initialPage: Int?
    let onJump: (Int) -> Void
    let onShowAll: () -> Void
    @Environment(\.dismiss) private var dismiss
    @State private var value = ""

    var body: some View {
        BookclubPage(flow: .form, backdrop: .none, topPadding: BookclubSpace.stackMd) {
            Text(copy.reactionsJumpToPage)
                .bookclubText(.headlineMd)
                .foregroundStyle(BookclubColor.onSurface)
            Text(copy.reactionsJumpBody(totalPages))
                .bookclubText(.bodyMd)
                .foregroundStyle(BookclubColor.onSurfaceVariant)
            TextField("", text: $value)
                .keyboardType(.numberPad)
                .textFieldStyle(.roundedBorder)
                .accessibilityLabel(copy.reactionsPagePlaceholder)
            HStack(spacing: BookclubSpace.stackSm) {
                Button(copy.bookCancel) { dismiss() }
                    .buttonStyle(BookclubButtonStyle(variant: .ghost, size: .md))
                Button(copy.reactionsJump) {
                    guard let page = Int(value), page >= 0, page <= totalPages else { return }
                    onJump(page)
                }
                .buttonStyle(BookclubButtonStyle(variant: .solid, size: .md))
                .disabled(Int(value) == nil || Int(value)! < 0 || Int(value)! > totalPages)
            }
            if initialPage != nil {
                ReactionsShowAllAction(copy: copy) {
                    onShowAll()
                    dismiss()
                }
            }
        }
        .onAppear { value = initialPage.map(String.init) ?? "" }
    }
}

struct ReactionsClubPicker: View {
    let copy: BookclubCopy
    let options: [ClubBookAudienceOption]
    let onSelect: (ClubBookAudienceOption) -> Void
    @Environment(\.dismiss) private var dismiss

    var body: some View {
        BookclubPage(flow: .form, backdrop: .none, topPadding: BookclubSpace.stackMd) {
            Text(copy.reactionsChooseClub)
                .bookclubText(.headlineMd)
                .foregroundStyle(BookclubColor.onSurface)
            ForEach(options) { option in
                Button { onSelect(option) } label: {
                    HStack {
                        Text(option.clubName).bookclubText(.bodyMd)
                        Spacer()
                        Image(systemName: "chevron.right").bookclubIcon(BookclubIcon.sm)
                    }
                    .foregroundStyle(BookclubColor.onSurface)
                    .frame(minHeight: BookclubSpace.controlHeight)
                }
                .buttonStyle(BookclubPressStyle())
            }
            Button(copy.bookCancel) { dismiss() }
                .buttonStyle(BookclubButtonStyle(variant: .ghost, size: .md))
        }
    }
}

struct ReactionsAudiencePicker: View {
    let copy: BookclubCopy
    let options: [ClubBookAudienceOption]
    let isLoading: Bool
    let isApplying: Bool
    let onApply: (UserBookAnnotationAudience) -> Void
    @Environment(\.dismiss) private var dismiss
    @State private var selection: UserBookAnnotationAudience

    init(
        copy: BookclubCopy,
        initialSelection: UserBookAnnotationAudience,
        options: [ClubBookAudienceOption],
        isLoading: Bool,
        isApplying: Bool,
        onApply: @escaping (UserBookAnnotationAudience) -> Void
    ) {
        self.copy = copy
        self.options = options
        self.isLoading = isLoading
        self.isApplying = isApplying
        self.onApply = onApply
        _selection = State(initialValue: initialSelection)
    }

    var body: some View {
        BookclubPage(flow: .form, backdrop: .none, topPadding: BookclubSpace.stackMd) {
            Text(copy.bookNoteAudienceTitle)
                .bookclubText(.headlineMd)
                .foregroundStyle(BookclubColor.onSurface)
            audienceButton(.allClubs, label: copy.bookNoteAudienceAllClubs, icon: "globe")
            audienceButton(.private, label: copy.bookNoteAudiencePrivate, icon: "lock.fill")
            audienceButton(.club, label: copy.bookNoteAudiencePerClub, icon: "person.2.fill")

            if case .club = selection.visibility {
                if isLoading {
                    BookclubNotice(text: copy.bookNoteAudienceLoading, leading: .progress)
                } else if options.isEmpty {
                    BookclubNotice(text: copy.bookNoteAudienceNoClubs, isError: true)
                } else {
                    VStack(spacing: BookclubSpace.zero) {
                        ForEach(options) { option in
                            Toggle(isOn: Binding(
                                get: { selection.clubBookIDs.contains(option.clubBookID) },
                                set: { isOn in toggle(option, isOn: isOn) }
                            )) {
                                Text(option.clubName).bookclubText(.bodyMd)
                            }
                            .frame(minHeight: BookclubSpace.controlHeight)
                        }
                    }
                }
            }

            HStack(spacing: BookclubSpace.stackSm) {
                Button(copy.bookCancel) { dismiss() }
                    .buttonStyle(BookclubButtonStyle(variant: .ghost, size: .md))
                Button(copy.bookNoteAudienceDone) {
                    guard selection.isValid else { return }
                    onApply(selection)
                }
                .buttonStyle(BookclubButtonStyle(variant: .solid, size: .md, isLoading: isApplying))
                .disabled(isApplying || !selection.isValid || isLoading)
            }
        }
    }

    private func audienceButton(_ kind: UserBookAnnotationVisibility, label: String, icon: String) -> some View {
        Button {
            switch kind {
            case .allClubs: selection = .allClubs
            case .private: selection = .private
            case .club: selection = UserBookAnnotationAudience.perClubDraft(from: selection)
            case .unknown: break
            }
        } label: {
            HStack(spacing: BookclubSpace.stackSm) {
                Image(systemName: icon).bookclubIcon(BookclubIcon.md)
                Text(label).bookclubText(.bodyMd)
                Spacer()
                if selection.visibility == kind { Image(systemName: "checkmark").bookclubIcon(BookclubIcon.sm) }
            }
            .foregroundStyle(BookclubColor.onSurface)
            .frame(minHeight: BookclubSpace.controlHeight)
        }
        .buttonStyle(BookclubPressStyle())
    }

    private func toggle(_ option: ClubBookAudienceOption, isOn: Bool) {
        var IDs = Set(selection.clubBookIDs)
        if isOn { IDs.insert(option.clubBookID) } else { IDs.remove(option.clubBookID) }
        selection = .selectedClubs(Array(IDs))
    }

    private var perClub: UserBookAnnotationVisibility { .club }
}
