import SwiftUI
struct LibraryImportProgressCard: View {
    let snapshot: LibraryImportSnapshot
    let isRefreshing: Bool
    let errorMessage: String?
    let copy: BookclubCopy
    let onRefresh: () -> Void
    var body: some View {
        BookclubCard(padding: BookclubSpace.s2) {
            VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                Text(status).bookclubText(.headlineSm).accessibilityIdentifier("library-import.status")
                ProgressView(value: Double(snapshot.processedRows), total: Double(max(1, snapshot.totalRows)))
                Text(copy.libraryImportProgress(processed: snapshot.processedRows, total: snapshot.totalRows)).bookclubText(.bodyMd)
                Text(copy.libraryImportCounts(imported: snapshot.importedRows, skipped: snapshot.skippedRows, unmatched: snapshot.unmatchedRows)).bookclubText(.labelSm)
                    .accessibilityIdentifier("library-import.counts")
                if let errorMessage { BookclubNotice(text: errorMessage, isError: true) }
                Button(copy.libraryImportRefresh, action: onRefresh)
                    .buttonStyle(BookclubButtonStyle(variant: .tonal, size: .md, isLoading: isRefreshing))
                    .disabled(isRefreshing).accessibilityIdentifier("library-import.refresh")
            }
        }
    }
    private var status: String {
        switch snapshot.status {
        case "queued": copy.libraryImportQueued
        case "processing": copy.libraryImportProcessing
        case "needs_review": copy.libraryImportNeedsReview
        case "completed": copy.libraryImportCompleted
        case "failed": snapshot.failureCode == "expired" ? copy.libraryImportExpired : copy.libraryImportFailed
        default: copy.libraryImportUnknownStatus
        }
    }
}
