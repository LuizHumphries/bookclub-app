import Foundation

@MainActor protocol LibraryImportServing {
    func upload(data: Data) async throws -> LibraryImportSnapshot
    func getImport(id: String) async throws -> LibraryImportSnapshot
    func rows(id: String, page: Int) async throws -> LibraryImportRowsPage
    func updateRow(importID: String, rowID: String, action: LibraryImportRowAction) async throws -> LibraryImportSnapshot
}
@MainActor struct LibraryImportService: LibraryImportServing {
    let client: APIClient
    func upload(data: Data) async throws -> LibraryImportSnapshot {
        try await client.uploadLibraryImport(data: data, response: LibraryImportSnapshot.self).value
    }
    func getImport(id: String) async throws -> LibraryImportSnapshot {
        try await client.get(path: "v1/imports/\(pathID(id))", cachePolicy: .reloadIgnoringLocalCacheData,
            response: LibraryImportSnapshot.self, authenticated: true).value
    }
    func rows(id: String, page: Int) async throws -> LibraryImportRowsPage {
        try await client.get(path: "v1/imports/\(pathID(id))/rows",
            query: [.init(name: "page", value: String(page)), .init(name: "limit", value: "20")],
            cachePolicy: .reloadIgnoringLocalCacheData, response: LibraryImportRowsPage.self, authenticated: true).value
    }
    func updateRow(importID: String, rowID: String, action: LibraryImportRowAction) async throws -> LibraryImportSnapshot {
        try await client.patch(path: "v1/imports/\(pathID(importID))/rows/\(pathID(rowID))", body: action,
            response: LibraryImportSnapshot.self, authenticated: true).value
    }
    private func pathID(_ id: String) -> String {
        id.addingPercentEncoding(withAllowedCharacters: .urlPathAllowed.subtracting(CharacterSet(charactersIn: "/?#"))) ?? id
    }
}
