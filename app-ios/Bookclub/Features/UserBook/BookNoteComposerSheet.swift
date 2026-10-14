import SwiftUI

/// Which annotation the composer sheet works on: nil creates, otherwise edits its text.
struct NoteComposerTarget: Identifiable {
    let id = UUID()
    let annotation: APIUserBookAnnotation?
    var initialKind: UserBookAnnotationKind = .note
}

enum NoteSaveResult {
    case saved
    case failed
    case reviewExists
}

/// "Create your note": a Note | Review choice, a text area with its live counter, and one
/// switch. The note itself always stays with the reader's clubs; the switch only adds an
/// anonymous copy on the book's page. Editing keeps the annotation's kind, so no choice.
struct BookNoteComposerSheet: View {
    let copy: BookclubCopy
    let bookTitle: String
    let editing: APIUserBookAnnotation?
    let canWriteReview: Bool
    let onSave: (String, UserBookAnnotationKind, Bool) async -> NoteSaveResult
    let onEditExistingReview: () -> Void

    @Environment(\.dismiss) private var dismiss
    @State private var text: String
    @State private var kind: UserBookAnnotationKind
    @State private var sharesWithCommunity = false
    @State private var isSaving = false
    @State private var reviewExists = false
    @FocusState private var isFocused: Bool

    init(
        copy: BookclubCopy,
        bookTitle: String,
        editing: APIUserBookAnnotation?,
        canWriteReview: Bool,
        initialKind: UserBookAnnotationKind = .note,
        onSave: @escaping (String, UserBookAnnotationKind, Bool) async -> NoteSaveResult,
        onEditExistingReview: @escaping () -> Void
    ) {
        self.copy = copy
        self.bookTitle = bookTitle
        self.editing = editing
        self.canWriteReview = canWriteReview
        self.onSave = onSave
        self.onEditExistingReview = onEditExistingReview
        _text = State(initialValue: editing?.text ?? "")
        _kind = State(initialValue: editing?.kind ?? (canWriteReview ? initialKind : .note))
    }

    private var trimmed: String { text.trimmingCharacters(in: .whitespacesAndNewlines) }
    private var count: Int { trimmed.unicodeScalars.count }
    private var isOverLimit: Bool { count > kind.characterLimit }

    private var title: String {
        switch (editing != nil, kind) {
        case (true, .review): copy.bookReviewEdit
        case (true, .note): copy.bookEditNoteTitle
        case (false, .review): copy.bookNewReviewTitle
        case (false, .note): copy.bookNewNoteTitle
        }
    }

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: BookclubSpace.stackMd) {
                VStack(alignment: .leading, spacing: BookclubSpace.metadataOptical) {
                    Text(title)
                        .bookclubText(.headlineSm)
                        .foregroundStyle(BookclubColor.onSurface)
                    Text(bookTitle)
                        .bookclubText(.labelSm)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)
                        .lineLimit(1)
                }

                if editing == nil, canWriteReview {
                    Picker(copy.bookNoteKindPicker, selection: $kind) {
                        Text(copy.bookKindNote).tag(UserBookAnnotationKind.note)
                        Text(copy.bookKindReview).tag(UserBookAnnotationKind.review)
                    }
                    .pickerStyle(.segmented)
                    .disabled(isSaving)
                    .accessibilityIdentifier("note.composer.kind")
                }

                VStack(alignment: .trailing, spacing: BookclubSpace.micro) {
                    BookclubField(
                        label: kind == .review ? copy.bookReviewLabel : copy.bookKindNote,
                        placeholder: kind == .review ? copy.bookReviewPlaceholder : copy.bookNotePlaceholder,
                        text: $text,
                        inputAccessibilityIdentifier: "note.composer.text",
                        isFocused: isFocused,
                        submitLabel: .return,
                        inputAutocapitalization: .sentences,
                        axis: .vertical,
                        lineLimit: 4...8,
                        minHeight: BookclubSpace.controlHeight * 2,
                        fieldAlignment: .topLeading
                    )
                    .focused($isFocused)
                    .disabled(isSaving)

                    Text(copy.bookTextCounter(count: count, max: kind.characterLimit))
                        .bookclubText(.labelSm)
                        .foregroundStyle(isOverLimit ? BookclubColor.error : BookclubColor.onSurfaceVariant)
                        .monospacedDigit()
                        .accessibilityIdentifier("note.composer.counter")
                }

                if editing == nil {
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

                if reviewExists {
                    BookclubNotice(text: copy.bookReviewExists, isError: true)
                    Button(copy.bookReviewEdit, action: onEditExistingReview)
                        .buttonStyle(BookclubButtonStyle(variant: .ghost, size: .md, fullWidth: true))
                        .accessibilityIdentifier("note.composer.edit-review")
                }

                Button(copy.bookNoteSave) {
                    guard !isSaving else { return }
                    isSaving = true
                    reviewExists = false
                    Task {
                        let result = await onSave(trimmed, kind, sharesWithCommunity)
                        isSaving = false
                        switch result {
                        case .saved: dismiss()
                        case .reviewExists: reviewExists = true
                        case .failed: break
                        }
                    }
                }
                .buttonStyle(BookclubButtonStyle(variant: .solid, size: .lg, fullWidth: true, isLoading: isSaving))
                .disabled(trimmed.isEmpty || isOverLimit || isSaving)
                .accessibilityIdentifier("note.composer.save")
            }
            .padding(BookclubSpace.containerMargin)
            .frame(maxWidth: .infinity, alignment: .topLeading)
        }
        .scrollBounceBehavior(.basedOnSize)
        .background { BookclubNookArtBackground() }
        .animation(.easeInOut(duration: 0.2), value: kind)
        .interactiveDismissDisabled(isSaving)
        .onAppear { isFocused = true }
    }
}
