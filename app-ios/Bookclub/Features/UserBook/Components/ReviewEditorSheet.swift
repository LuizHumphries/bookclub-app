import SwiftUI

/// The Review editor: a text area for the whole book with its live counter, and one switch
/// that adds an anonymous copy on the book's page. A migrated Review keeps the length limit
/// it arrived with when that is above the standard 2,000 characters.
struct ReviewEditorSheet: View {
    let copy: BookclubCopy
    let bookTitle: String
    let editing: APIUserBookAnnotation?
    let onSave: (String, Bool) async -> ReviewSaveResult
    let onEditExistingReview: () -> Void

    @Environment(\.dismiss) private var dismiss
    @State private var text: String
    @State private var sharesAnonymously: Bool
    @State private var isSaving = false
    @State private var reviewExists = false
    @FocusState private var isFocused: Bool

    init(
        copy: BookclubCopy,
        bookTitle: String,
        editing: APIUserBookAnnotation?,
        onSave: @escaping (String, Bool) async -> ReviewSaveResult,
        onEditExistingReview: @escaping () -> Void
    ) {
        self.copy = copy
        self.bookTitle = bookTitle
        self.editing = editing
        self.onSave = onSave
        self.onEditExistingReview = onEditExistingReview
        _text = State(initialValue: editing?.text ?? "")
        _sharesAnonymously = State(initialValue: editing?.sharedWithCommunity ?? false)
    }

    private var limit: Int { editing?.characterLimit ?? UserBookAnnotationKind.reviewLimit }
    private var trimmed: String { text.trimmingCharacters(in: .whitespacesAndNewlines) }
    private var count: Int { trimmed.unicodeScalars.count }
    private var isOverLimit: Bool { count > limit }
    private var title: String { editing == nil ? copy.bookNewReviewTitle : copy.bookReviewEdit }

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

                VStack(alignment: .trailing, spacing: BookclubSpace.micro) {
                    BookclubField(
                        label: copy.bookReviewLabel,
                        placeholder: copy.bookReviewPlaceholder,
                        text: $text,
                        inputAccessibilityIdentifier: "review.composer.text",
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

                    Text(copy.bookTextCounter(count: count, max: limit))
                        .bookclubText(.labelSm)
                        .foregroundStyle(isOverLimit ? BookclubColor.error : BookclubColor.onSurfaceVariant)
                        .monospacedDigit()
                        .accessibilityLabel(copy.reviewCounterAccessibility(count: count, max: limit))
                        .accessibilityIdentifier("review.composer.counter")
                }

                VStack(alignment: .leading, spacing: BookclubSpace.micro) {
                    Toggle(copy.reviewShareAnonymouslyLabel, isOn: $sharesAnonymously)
                        .bookclubText(.labelBold)
                        .tint(BookclubColor.primary)
                        .disabled(isSaving)
                        .accessibilityIdentifier("review.composer.share-anonymously")
                    Text(copy.reviewShareAnonymouslyHelp)
                        .bookclubText(.labelSm)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)
                        .fixedSize(horizontal: false, vertical: true)
                }

                if reviewExists {
                    BookclubNotice(text: copy.bookReviewExists, isError: true)
                    Button(copy.bookReviewEdit, action: onEditExistingReview)
                        .buttonStyle(BookclubButtonStyle(variant: .ghost, size: .md, fullWidth: true))
                        .accessibilityIdentifier("review.composer.edit-existing")
                }

                Button(copy.bookReviewSave) {
                    guard !isSaving else { return }
                    isSaving = true
                    reviewExists = false
                    Task {
                        let result = await onSave(trimmed, sharesAnonymously)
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
                .accessibilityIdentifier("review.composer.save")
            }
            .padding(BookclubSpace.containerMargin)
            .frame(maxWidth: .infinity, alignment: .topLeading)
        }
        .scrollBounceBehavior(.basedOnSize)
        .background { BookclubNookArtBackground() }
        .interactiveDismissDisabled(isSaving)
        .onAppear { isFocused = true }
    }
}
