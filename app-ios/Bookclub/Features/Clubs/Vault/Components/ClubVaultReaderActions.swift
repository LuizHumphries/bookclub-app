import SwiftUI

/// Everything the reader can do with this book is one group, so it stacks on the
/// component rhythm rather than the page-section rhythm that separates the header,
/// the verdict, and the vault. Hierarchy stays in the variants: at most one solid
/// action leads and its alternative sits directly beneath it, close enough to read
/// as the same decision.
///
/// Stateless: the screen resolves which situation the reader is in and passes it as
/// values. Android counterpart: `ClubVaultReaderActions`.
struct ClubVaultReaderActions: View {
    let clubID: String
    let book: APIClubBook
    let localBook: LibraryBook?
    let copy: BookclubCopy
    let needsSharedReadingSelection: Bool
    let libraryProjectionUnavailable: Bool
    let isLibraryLoading: Bool
    let isLibraryReloading: Bool
    let needsLibraryHydration: Bool
    let isAddingToLibrary: Bool
    let addToLibraryError: String?
    let pageError: String?
    let focus: AccessibilityFocusState<ClubVaultAccessibilityFocus?>.Binding
    let onRetryLibrary: () -> Void
    let onEditPage: () -> Void
    let onAddToLibrary: () -> Void

    var body: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
            if needsSharedReadingSelection {
                NavigationLink(value: AppRoute.sharedReading(clubID)) {
                    Label(copy.sharedReadingLinkProgress, systemImage: "link")
                        .frame(maxWidth: .infinity)
                }
                .buttonStyle(BookclubButtonStyle(variant: .solid, size: .lg))
                .accessibilityHint(copy.sharedReadingPending)
            }

            if libraryProjectionUnavailable {
                projectionRecovery
            } else if let localBook {
                if needsLibraryHydration {
                    hydrationRecovery
                } else if !needsSharedReadingSelection {
                    if localBook.status == .completed || localBook.status == .abandoned {
                        NavigationLink(value: AppRoute.book(localBook.id)) {
                            Label(copy.bookStartAgain, systemImage: "book.closed")
                                .frame(maxWidth: .infinity)
                        }
                        .buttonStyle(BookclubButtonStyle(variant: .tonal, size: .md))
                    } else {
                        ClubVaultProgress(entry: localBook, copy: copy, action: onEditPage)
                            .accessibilityFocused(focus, equals: .personalProgress)
                    }
                }
            } else if needsLibraryHydration {
                // A confirmed Club reading means the server already owns the
                // corresponding personal record. If the library refresh missed it,
                // never offer Add or a page editor that could create a second record.
                hydrationRecovery
            } else {
                ClubVaultAddToLibrary(
                    book: book,
                    copy: copy,
                    errorMessage: addToLibraryError,
                    isAdding: isAddingToLibrary,
                    isSecondaryAction: needsSharedReadingSelection,
                    onAdd: onAddToLibrary
                )
            }

            // The page editor lives in the progress card above, so its failure belongs
            // inside the same group instead of a page-section away from what failed.
            if let pageError {
                BookclubNotice(text: pageError, isError: true)
            }
        }
    }

    @ViewBuilder
    private var projectionRecovery: some View {
        if isLibraryLoading {
            Text(copy.libraryLoading)
                .bookclubText(.bodyMd)
                .foregroundStyle(BookclubColor.onSurfaceVariant)
                .frame(maxWidth: .infinity, alignment: .leading)
        } else {
            ClubVaultLibraryRetry(copy: copy, isReloading: false, onRetry: onRetryLibrary)
        }
    }

    /// Stale-projection recovery, shared by the two branches that can reach it.
    private var hydrationRecovery: some View {
        ClubVaultLibraryRetry(copy: copy, isReloading: isLibraryReloading, onRetry: onRetryLibrary)
    }
}
