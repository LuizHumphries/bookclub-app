import SwiftUI

/// The prompt that puts a club book on the reader's own shelf. It leads with a solid
/// action unless a shared-reading choice already holds that role.
struct ClubVaultAddToLibrary: View {
    let book: APIClubBook
    let copy: BookclubCopy
    let errorMessage: String?
    let isAdding: Bool
    let isSecondaryAction: Bool
    let onAdd: () -> Void

    var body: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
            if let errorMessage {
                BookclubNotice(text: errorMessage, isError: true)
            }

            Text(copy.clubVaultPersonalEditBody)
                .bookclubText(.bodyMd)
                .foregroundStyle(BookclubColor.onSurfaceVariant)
                .fixedSize(horizontal: false, vertical: true)

            Button {
                onAdd()
            } label: {
                Text(isAdding ? copy.clubVaultAddingToLibrary : copy.clubVaultAddToLibrary)
                    .frame(maxWidth: .infinity)
            }
            .buttonStyle(
                BookclubButtonStyle(
                    variant: isSecondaryAction ? .tonal : .solid,
                    size: isSecondaryAction ? .md : .lg,
                    isLoading: isAdding
                )
            )
            .disabled(
                isAdding ||
                    !BookSearchItem.Source.isProvider(wireValue: book.book.source) ||
                    book.book.externalId?.isEmpty != false
            )
        }
    }
}
