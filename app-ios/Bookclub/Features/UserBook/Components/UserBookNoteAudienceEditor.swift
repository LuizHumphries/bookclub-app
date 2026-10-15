import SwiftUI

/// Audience editor for one saved note: Only me / All clubs / Pick clubs, plus the dependent
/// anonymous book-page toggle (hidden for Only me, where the server would clear it anyway).
/// Draft state is local so dismissing the sheet never mutates a saved note.
struct UserBookNoteAudienceEditor: View {
    private enum Mode: Hashable { case onlyMe, allClubs, pickClubs }

    let copy: BookclubCopy
    let initialSelection: UserBookAnnotationAudience
    let initialShared: Bool
    let options: [ClubBookAudienceOption]
    let isLoading: Bool
    let isApplying: Bool
    let onApply: (UserBookAnnotationAudience, Bool) -> Void

    @State private var mode: Mode
    @State private var draftClubBookIDs: Set<String>
    @State private var draftShared: Bool

    init(
        copy: BookclubCopy,
        initialSelection: UserBookAnnotationAudience,
        initialShared: Bool,
        options: [ClubBookAudienceOption],
        isLoading: Bool,
        isApplying: Bool,
        onApply: @escaping (UserBookAnnotationAudience, Bool) -> Void
    ) {
        self.copy = copy
        self.initialSelection = initialSelection
        self.initialShared = initialShared
        self.options = options
        self.isLoading = isLoading
        self.isApplying = isApplying
        self.onApply = onApply
        _mode = State(initialValue: Self.mode(for: initialSelection))
        _draftClubBookIDs = State(initialValue: Set(initialSelection.clubBookIDs))
        _draftShared = State(initialValue: initialShared)
    }

    private static func mode(for audience: UserBookAnnotationAudience) -> Mode {
        switch audience.visibility {
        case .allClubs: .allClubs
        case .private, .unknown: .onlyMe
        case .club: .pickClubs
        }
    }

    private var selection: UserBookAnnotationAudience {
        switch mode {
        case .onlyMe: .private
        case .allClubs: .allClubs
        case .pickClubs: .selectedClubs(Array(draftClubBookIDs))
        }
    }

    private var canApply: Bool {
        !isApplying && selection.isValid && !(mode == .pickClubs && draftClubBookIDs.isEmpty)
    }

    var body: some View {
        NavigationStack {
            List {
                Section {
                    Picker(copy.bookNoteAudienceTitle, selection: $mode) {
                        Text(copy.bookNoteAudienceOnlyMe).tag(Mode.onlyMe)
                        Text(copy.bookNoteAudienceAllClubs).tag(Mode.allClubs)
                        Text(copy.bookNoteAudienceMyClubs).tag(Mode.pickClubs)
                    }
                    .pickerStyle(.inline)
                    .labelsHidden()
                    .accessibilityIdentifier("note.audience.mode")
                }

                if mode == .pickClubs {
                    Section(copy.bookNoteAudiencePerClub) {
                        clubChecklist
                    }
                }

                if mode != .onlyMe {
                    Section {
                        Toggle(copy.shareWithCommunityLabel, isOn: $draftShared)
                            .tint(BookclubColor.primary)
                            .accessibilityIdentifier("note.share-community.editor")
                    } footer: {
                        Text(copy.shareWithCommunityHelp)
                    }
                }
            }
            .disabled(isApplying)
            .navigationTitle(copy.bookNoteAudienceTitle)
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .confirmationAction) {
                    Button(copy.bookNoteAudienceDone) {
                        guard canApply else { return }
                        onApply(selection, mode == .onlyMe ? false : draftShared)
                    }
                    .disabled(!canApply)
                }
            }
            .onChange(of: initialSelection) { _, new in
                mode = Self.mode(for: new)
                draftClubBookIDs = Set(new.clubBookIDs)
            }
            .onChange(of: initialShared) { _, new in draftShared = new }
            .interactiveDismissDisabled(isApplying)
        }
    }

    @ViewBuilder
    private var clubChecklist: some View {
        if isLoading {
            HStack(spacing: BookclubSpace.s1) {
                ProgressView()
                Text(copy.bookNoteAudienceLoading)
                    .bookclubText(.bodyMd)
            }
        } else if options.isEmpty {
            Text(copy.bookNoteAudienceNoClubs)
                .bookclubText(.bodyMd)
                .foregroundStyle(BookclubColor.onSurfaceVariant)
        } else {
            Button(copy.bookNoteAudienceSelectAll) {
                draftClubBookIDs = Set(options.map(\.clubBookID))
            }
            .disabled(isApplying || draftClubBookIDs.count == options.count)

            ForEach(options) { option in
                Toggle(
                    option.clubName,
                    isOn: Binding(
                        get: { draftClubBookIDs.contains(option.clubBookID) },
                        set: { checked in
                            if checked {
                                draftClubBookIDs.insert(option.clubBookID)
                            } else {
                                draftClubBookIDs.remove(option.clubBookID)
                            }
                        }
                    )
                )
            }
        }
    }
}

extension UserBookNoteAudienceEditor {
    /// The editor as the book screen drives it: seeded from, and applying through, the model.
    init(copy: BookclubCopy, model: UserBookModel) {
        self.init(
            copy: copy,
            initialSelection: model.audiencePickerInitialSelection,
            initialShared: model.audiencePickerInitialShared,
            options: model.audienceOptions,
            isLoading: model.isLoadingAudienceOptions,
            isApplying: model.isWorking,
            onApply: { selection, shared in model.applyAudience(selection: selection, shared: shared) }
        )
    }
}
