import SwiftUI

/// The Notes tab: loading, failed, empty or the (capped) rows, then the write action and,
/// when there is more, "view more". The rows are a slot.
struct PersonalBookNotesCard<Rows: View>: View {
    let isLoaded: Bool
    let loadFailed: Bool
    let hasNotes: Bool
    let hasMoreNotes: Bool
    let isWorking: Bool
    let loadingText: String
    let failedText: String
    let retryLabel: String
    let emptyText: String
    let createLabel: String
    let writeLabel: String
    let viewMoreLabel: String
    let onRetry: () -> Void
    let onCreate: () -> Void
    let onViewMore: () -> Void
    @ViewBuilder let rows: () -> Rows

    var body: some View {
        BookclubCard(padding: BookclubSpace.cardPadding) {
            VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                if !isLoaded {
                    if loadFailed {
                        BookclubNotice(text: failedText, isError: true)
                        Button(retryLabel, action: onRetry)
                            .buttonStyle(BookclubButtonStyle(variant: .text, size: .md))
                    } else {
                        BookclubNotice(text: loadingText, leading: .progress)
                    }
                } else if !hasNotes {
                    Text(emptyText)
                        .bookclubText(.bodyMd)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)
                        .fixedSize(horizontal: false, vertical: true)
                } else {
                    rows()
                }

                if !hasNotes {
                    Button(createLabel, action: onCreate)
                        .buttonStyle(BookclubButtonStyle(variant: .ghost, size: .md, fullWidth: true))
                        .disabled(!isLoaded || isWorking)
                        .accessibilityIdentifier("note.create")
                } else {
                    PersonalBookAnnotationFooter(
                        writeLabel: writeLabel,
                        writeID: "note.create",
                        viewMoreLabel: viewMoreLabel,
                        viewMoreID: "notes.see-all",
                        isEnabled: isLoaded && !isWorking,
                        onWrite: onCreate,
                        onViewMore: hasMoreNotes ? onViewMore : nil
                    )
                }
            }
            .frame(maxWidth: .infinity, alignment: .leading)
            .disabled(isWorking)
        }
    }
}
