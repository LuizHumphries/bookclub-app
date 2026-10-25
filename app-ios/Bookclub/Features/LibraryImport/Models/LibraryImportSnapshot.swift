import Foundation

struct LibraryImportSnapshot: Decodable, Equatable, Sendable {
    let id: String; let source: String; let status: String
    let totalRows: Int; let processedRows: Int; let importedRows: Int; let skippedRows: Int; let unmatchedRows: Int
    let failureCode: String?; let createdAt: String; let completedAt: String?
    var isProcessing: Bool { status == "queued" || status == "processing" }
}
struct LibraryImportRow: Decodable, Equatable, Sendable, Identifiable {
    let id: String; let rowNumber: Int; let title: String; let author: String?
    let isbn13: String?; let isbn10: String?; let rating: Double?; let shelf: String; let reason: String
}
struct LibraryImportRowsPage: Decodable, Sendable {
    let items: [LibraryImportRow]; let page: Int; let limit: Int; let hasNextPage: Bool
}
struct LibraryImportRowAction: Encodable, Sendable {
    let action: String; let source: String?; let externalId: String?
    static let skip = Self(action: "skip", source: nil, externalId: nil)
    static func resolve(_ item: BookSearchItem) -> Self {
        .init(action: "resolve", source: item.source.rawValue, externalId: item.externalId)
    }
}
