import SwiftUI

struct ClubVaultNoteSheet: View {
    private enum AudienceMode: Hashable {
        case allClubs
        case privateNotes
        case perClub
    }

    let context: ClubVaultNoteContext
    let store: LibraryStore
    let copy: BookclubCopy
    /// Nil when an existing review's text was edited (no audience was chosen).
    let onSaved: (UserBookAnnotationAudience?) -> Void

    @Environment(\.dismiss) private var dismiss
    @State private var draft: String
    @State private var rating: Double?
    @State private var audienceMode: AudienceMode
    @State private var selectedClubBookIDs: Set<String>
    @State private var sharesWithCommunity = false
    @State private var isSaving = false
    @State private var errorMessage: String?
    @State private var isConfirmingDiscard = false

    init(
        context: ClubVaultNoteContext,
        store: LibraryStore,
        copy: BookclubCopy,
        onSaved: @escaping (UserBookAnnotationAudience?) -> Void
    ) {
        self.context = context
        _draft = State(initialValue: context.editing?.text ?? "")
        _rating = State(initialValue: context.initialRating)
        self.store = store
        self.copy = copy
        self.onSaved = onSaved

        switch context.initialAudience.visibility {
        case .allClubs:
            _audienceMode = State(initialValue: .allClubs)
        case .private:
            _audienceMode = State(initialValue: .privateNotes)
        case .club, .unknown:
            _audienceMode = State(initialValue: .perClub)
        }
        _selectedClubBookIDs = State(initialValue: Set(context.initialAudience.clubBookIDs))
    }

    private var trimmedDraft: String {
        draft.trimmingCharacters(in: .whitespacesAndNewlines)
    }

    private var audience: UserBookAnnotationAudience? {
        switch audienceMode {
        case .allClubs:
            return .allClubs
        case .privateNotes:
            return .private
        case .perClub:
            let selection = UserBookAnnotationAudience.selectedClubs(Array(selectedClubBookIDs))
            return selection.isValid ? selection : nil
        }
    }

    private var isEditing: Bool { context.editing != nil }
    private var isReview: Bool { context.kind == .review }

    private var sheetTitle: String {
        switch (isEditing, context.kind) {
        case (true, _): copy.bookReviewEdit
        case (false, .review): copy.bookNewReviewTitle
        case (false, .note): copy.bookNewNoteTitle
        }
    }

    private var canSave: Bool {
        !trimmedDraft.isEmpty &&
            trimmedDraft.unicodeScalars.count <= context.kind.characterLimit &&
            (isEditing || audience != nil) &&
            !isSaving
    }

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: BookclubSpace.stackLg) {
                    contextCard

                    if isReview {
                        VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                            Text(copy.bookRatingTitle)
                                .bookclubText(.labelBold)
                                .foregroundStyle(BookclubColor.onSurface)
                            BookclubRatingStars(
                                rating: rating,
                                onChange: isSaving ? nil : { rating = $0 },
                                accessibilityLabel: copy.bookRatingTitle
                            )
                        }
                    }

                    if !isEditing {
                    VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                        Text(copy.bookNoteAudienceTitle)
                            .bookclubText(.labelBold)
                            .foregroundStyle(BookclubColor.onSurface)

                        Picker(copy.bookNoteAudienceTitle, selection: $audienceMode) {
                            Text(copy.bookNoteAudienceAllClubs).tag(AudienceMode.allClubs)
                            Text(copy.bookNoteAudiencePrivate).tag(AudienceMode.privateNotes)
                            Text(copy.bookNoteAudiencePerClub).tag(AudienceMode.perClub)
                        }
                        .pickerStyle(.menu)
                        .accessibilityLabel(copy.bookNoteAudienceTitle)
                        .accessibilityValue(audienceDescription)

                        if audienceMode == .perClub {
                            VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                                if context.audienceOptions.isEmpty {
                                    Text(copy.bookNoteAudienceNoClubs)
                                        .bookclubText(.bodyMd)
                                        .foregroundStyle(BookclubColor.onSurfaceVariant)
                                } else {
                                    ForEach(context.audienceOptions) { option in
                                        Toggle(
                                            option.clubName,
                                            isOn: Binding(
                                                get: { selectedClubBookIDs.contains(option.clubBookID) },
                                                set: { isSelected in
                                                    if isSelected {
                                                        selectedClubBookIDs.insert(option.clubBookID)
                                                    } else {
                                                        selectedClubBookIDs.remove(option.clubBookID)
                                                    }
                                                }
                                            )
                                        )
                                    }
                                }
                            }
                        }

                        if audienceMode != .privateNotes {
                            VStack(alignment: .leading, spacing: BookclubSpace.micro) {
                                Toggle(copy.shareWithCommunityLabel, isOn: $sharesWithCommunity)
                                    .bookclubText(.labelBold)
                                    .tint(BookclubColor.primary)
                                    .disabled(isSaving)
                                    .accessibilityIdentifier("note.share-community.draft")
                                Text(copy.shareWithCommunityHelp)
                                    .bookclubText(.labelSm)
                                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                                    .fixedSize(horizontal: false, vertical: true)
                            }
                        }
                    }
                    }

                    VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                        Text(isReview ? copy.bookReviewLabel : copy.bookNotePlaceholder)
                            .bookclubText(.labelBold)
                            .foregroundStyle(BookclubColor.onSurface)

                        TextEditor(text: $draft)
                            .bookclubText(.bodyMd)
                            .foregroundStyle(BookclubColor.onSurface)
                            .frame(minHeight: 132)
                            .padding(BookclubSpace.s1)
                            .background(BookclubColor.surfaceContainerHigh)
                            .clipShape(RoundedRectangle(cornerRadius: BookclubRadius.sm, style: .continuous))
                            .accessibilityLabel(isReview ? copy.bookReviewPlaceholder : copy.bookNotePlaceholder)
                            .accessibilityIdentifier("club.note.composer.text")

                        Text(copy.bookTextCounter(count: trimmedDraft.unicodeScalars.count, max: context.kind.characterLimit))
                            .bookclubText(.labelSm)
                            .foregroundStyle(
                                trimmedDraft.unicodeScalars.count > context.kind.characterLimit
                                    ? BookclubColor.error : BookclubColor.onSurfaceVariant
                            )
                            .monospacedDigit()
                            .frame(maxWidth: .infinity, alignment: .trailing)
                    }

                    if let errorMessage {
                        BookclubNotice(text: errorMessage, isError: true)
                    }
                }
                .padding(.horizontal, BookclubSpace.gutter)
                .padding(.vertical, BookclubSpace.stackMd)
            }
            .scrollDismissesKeyboard(.interactively)
            .background { BookclubNookArtBackground() }
            .navigationTitle(sheetTitle)
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button(copy.bookCancel) { requestDismissal() }
                        .disabled(isSaving)
                }
                ToolbarItem(placement: .confirmationAction) {
                    Button(copy.bookNoteSave) { Task { await save() } }
                        .disabled(!canSave)
                }
            }
            .interactiveDismissDisabled(isSaving || !trimmedDraft.isEmpty)
            .confirmationDialog(
                copy.bookNoteDiscardTitle,
                isPresented: $isConfirmingDiscard,
                titleVisibility: .visible
            ) {
                Button(copy.bookNoteDiscard, role: .destructive) { dismiss() }
                Button(copy.bookCancel, role: .cancel) {}
            } message: {
                Text(copy.bookNoteDiscardBody)
            }
        }
    }

    private var contextCard: some View {
        BookclubCard(padding: BookclubSpace.cardPadding) {
            HStack(alignment: .top, spacing: BookclubSpace.stackMd) {
                BookclubCover(title: context.book.book.title, url: context.book.book.coverURL, size: .sm)
                VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                    Text(context.book.book.title)
                        .bookclubText(.headlineSm)
                        .foregroundStyle(BookclubColor.onSurface)
                        .fixedSize(horizontal: false, vertical: true)
                    Text(context.book.book.authorLine)
                        .bookclubText(.bodyMd)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)
                        .fixedSize(horizontal: false, vertical: true)
                    if let clubName = context.clubName {
                        Text(clubName)
                            .bookclubText(.labelSm)
                            .foregroundStyle(BookclubColor.onSurfaceVariant)
                    }
                }
                .frame(maxWidth: .infinity, alignment: .leading)
            }
        }
        .accessibilityElement(children: .combine)
    }

    private var audienceDescription: String {
        switch audienceMode {
        case .allClubs:
            return copy.bookNoteAudienceAllClubs
        case .privateNotes:
            return copy.bookNoteAudiencePrivate
        case .perClub:
            let names = context.audienceOptions
                .filter { selectedClubBookIDs.contains($0.clubBookID) }
                .map(\.clubName)
            if names.count == 1, let name = names.first { return name }
            return copy.bookNoteAudiencePerClub + " (\(selectedClubBookIDs.count))"
        }
    }

    private func requestDismissal() {
        if trimmedDraft.isEmpty {
            dismiss()
        } else {
            isConfirmingDiscard = true
        }
    }

    private func save() async {
        guard canSave else { return }
        isSaving = true
        errorMessage = nil
        do {
            guard store.book(id: context.userBookID)?.userBook.annotations != nil else {
                throw BookNoteDeletionError.unavailable
            }
            if isReview, rating != context.initialRating {
                _ = try await store.setRating(rating, for: context.userBookID)
            }
            if let editing = context.editing {
                _ = try await store.updateAnnotationText(
                    trimmedDraft,
                    annotationID: editing.annotationId,
                    for: context.userBookID
                )
                onSaved(nil)
            } else if let audience {
                _ = try await store.addNote(
                    trimmedDraft,
                    kind: context.kind,
                    for: context.userBookID,
                    audience: audience,
                    sharedWithCommunity: sharesWithCommunity
                )
                onSaved(audience)
            }
            dismiss()
        } catch is CancellationError {
            isSaving = false
            return
        } catch {
            errorMessage = localizedAPIErrorMessage(
                for: error,
                copy: copy,
                fallback: copy.bookUpdateFailed
            )
            isSaving = false
        }
    }
}
