import SwiftUI
import UniformTypeIdentifiers
struct LibraryImportView: View {
    let store: LibraryImportStore
    @Environment(AppSettings.self) private var settings
    @Environment(\.scenePhase) private var scenePhase
    @State private var isPickerPresented = false
    @State private var pickerAttempt: UUID?
    @State private var resolvingRow: LibraryImportRow?
    private var copy: BookclubCopy { .init(language: settings.language) }
    var body: some View {
        BookclubPage(flow: .page, backdrop: .none) {
            Text(copy.libraryImportGuidance).bookclubText(.bodyMd).foregroundStyle(BookclubColor.onSurfaceVariant)
            Button(copy.libraryImportSelectFile) {
                guard let attempt = store.beginFileSelection() else { return }
                pickerAttempt = attempt; isPickerPresented = true
            }.buttonStyle(BookclubButtonStyle(variant: .solid, size: .md, isLoading: store.isUploading))
                .disabled(store.isUploading || store.isRefreshing || store.workingRowID != nil).accessibilityIdentifier("library-import.choose-file")
            if store.isUploading { ProgressView().accessibilityLabel(copy.libraryImportUploading) }
            if let snapshot = store.snapshot {
                LibraryImportProgressCard(snapshot: snapshot, isRefreshing: store.isRefreshing || store.isUploading || store.workingRowID != nil, errorMessage: errorMessage,
                    copy: copy, onRefresh: { Task { await store.refresh() } })
            } else if let errorMessage { BookclubNotice(text: errorMessage, isError: true) }
            if store.canRetryUpload {
                Button(copy.libraryImportRetryUpload) { Task { await store.retryUpload() } }
                    .buttonStyle(BookclubButtonStyle(variant: .tonal, size: .md)).disabled(store.isUploading)
                    .accessibilityIdentifier("library-import.retry-upload")
            }
            if !store.rows.isEmpty {
                Text(copy.libraryImportReviewTitle).bookclubText(.headlineSm)
                ForEach(store.rows) { row in
                    LibraryImportReviewRow(row: row, isWorking: store.workingRowID != nil || store.isUploading || store.isRefreshing, copy: copy,
                        onResolve: { store.clearSearch(); resolvingRow = row },
                        onSkip: { Task { await store.updateRow(row) } })
                }
            }
            if store.rowsFailed {
                BookclubNotice(text: copy.libraryImportRowsFailed, isError: true)
                Button(copy.retryAction) { Task { await store.loadRows(reset: true) } }
                    .accessibilityIdentifier("library-import.rows.retry")
            }
            if store.hasNextPage {
                Button(copy.libraryImportShowMore) { Task { await store.loadRows(reset: false) } }
                    .buttonStyle(BookclubButtonStyle(variant: .tonal, size: .md)).disabled(store.isLoadingRows)
                    .accessibilityIdentifier("library-import.rows.more")
            }
        }
        .accessibilityIdentifier("library-import.content")
        .navigationTitle(copy.libraryImportTitle).navigationBarTitleDisplayMode(.inline).toolbar(.visible, for: .navigationBar)
        .fileImporter(isPresented: $isPickerPresented, allowedContentTypes: [.commaSeparatedText, .plainText], allowsMultipleSelection: false) { result in
            guard let attempt = pickerAttempt else { return }
            pickerAttempt = nil
            switch result {
            case .success(let urls):
                guard let url = urls.first else { store.cancelFileSelection(attempt: attempt); return }
                Task { await store.readSelectedFile(url, attempt: attempt) }
            case .failure: store.cancelFileSelection(attempt: attempt)
            }
        }
        .sheet(item: $resolvingRow, onDismiss: store.clearSearch) { row in
            LibraryImportBookResolver(row: row, results: store.results, isSearching: store.isSearching,
                searchFailed: store.searchFailed, isResolving: store.workingRowID != nil, copy: copy,
                onSearch: { query in Task { await store.searchEditions(query) } },
                onSelect: { item in Task { await store.updateRow(row, item: item); resolvingRow = nil } },
                onCancel: { resolvingRow = nil })
        }
        .task { store.setVisible(scenePhase == .active); await store.restore() }
        .onChange(of: scenePhase) { _, phase in
            store.setVisible(phase == .active)
            if phase == .active { Task { await store.refresh() } }
        }
        .onDisappear { store.setVisible(false); store.cancelFileSelection(attempt: pickerAttempt); pickerAttempt = nil }
    }
    private var errorMessage: String? {
        switch store.error {
        case "file_size": copy.libraryImportFileTooLarge
        case "file_invalid": copy.libraryImportFileInvalid
        case "file_read": copy.libraryImportFileReadFailed
        case "upload": copy.libraryImportUploadFailed
        case "status": copy.libraryImportStatusFailed
        case "reconcile": copy.libraryImportReconcileFailed
        case "resolve": copy.libraryImportResolveFailed
        default: nil
        }
    }
}
