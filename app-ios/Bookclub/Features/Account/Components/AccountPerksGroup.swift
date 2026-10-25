import SwiftUI
struct AccountPerksGroup: View {
    let canOpenRetrospectiva: Bool
    let canImportLibrary: Bool
    let copy: BookclubCopy
    let onOpenRetrospectiva: () -> Void
    let onOpenLibraryImport: () -> Void
    var body: some View {
        if canOpenRetrospectiva || canImportLibrary {
            BookclubSettingsGroup(title: copy.accountPerksSectionTitle) {
                if canOpenRetrospectiva {
                    BookclubSettingsRow(title: copy.retrospectivaTitle, role: .action, action: onOpenRetrospectiva)
                        .accessibilityIdentifier("account.retrospectiva.open")
                }
                if canOpenRetrospectiva && canImportLibrary { BookclubRowDivider() }
                if canImportLibrary {
                    BookclubSettingsRow(title: copy.libraryImportTitle, role: .action, action: onOpenLibraryImport)
                        .accessibilityIdentifier("account.import-goodreads.open")
                }
            }
        }
    }
}
