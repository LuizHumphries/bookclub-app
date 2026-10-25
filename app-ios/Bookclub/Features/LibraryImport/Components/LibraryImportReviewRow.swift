import SwiftUI
struct LibraryImportReviewRow: View {
    let row: LibraryImportRow
    let isWorking: Bool
    let copy: BookclubCopy
    let onResolve: () -> Void
    let onSkip: () -> Void
    var body: some View {
        BookclubCard(padding: BookclubSpace.s2) {
            VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                Text(row.title).bookclubText(.labelBold).accessibilityIdentifier("library-import.row.\(row.id)")
                if let author = row.author, !author.isEmpty { Text(author).bookclubText(.bodyMd) }
                if let isbn = row.isbn13 ?? row.isbn10 { Text(isbn).bookclubText(.labelSm) }
                Text(reason).bookclubText(.labelSm).foregroundStyle(BookclubColor.onSurfaceVariant)
                BookclubActionGroup {
                    Button(copy.libraryImportResolve, action: onResolve)
                        .buttonStyle(BookclubButtonStyle(variant: .tonal, size: .md)).accessibilityIdentifier("library-import.row.\(row.id).resolve")
                    Button(copy.libraryImportSkip, action: onSkip)
                        .buttonStyle(BookclubButtonStyle(variant: .text, size: .md)).accessibilityIdentifier("library-import.row.\(row.id).skip")
                }.disabled(isWorking)
            }
        }
    }
    private var reason: String {
        switch row.reason { case "provider_unavailable": copy.libraryImportProviderUnavailable
        case "library_full": copy.libraryImportLibraryFull
        default: copy.libraryImportNoMatch }
    }
}
