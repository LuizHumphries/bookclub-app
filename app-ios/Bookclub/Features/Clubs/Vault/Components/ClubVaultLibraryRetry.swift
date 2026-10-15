import SwiftUI

/// "Your library could not be loaded" with a retry, for the moments the reader's own
/// copy of the book cannot be proven absent or present. Android counterpart:
/// `ClubVaultLibraryRetry`.
struct ClubVaultLibraryRetry: View {
    let copy: BookclubCopy
    let isReloading: Bool
    let onRetry: () -> Void

    var body: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
            BookclubNotice(text: copy.libraryLoadFailed, isError: true)
            Button(copy.libraryRetry) {
                onRetry()
            }
            .buttonStyle(BookclubButtonStyle(variant: .tonal, size: .md))
            .disabled(isReloading)
        }
    }
}
