import Foundation

struct APIUserBook: Decodable, Hashable, Sendable, Identifiable {
    let id: String
    let origin: String
    let rating: Double?
    /// List summaries omit notes. Only detail and mutation responses can establish
    /// an empty list; missing notes must never authorize replacing the saved array.
    var notes: [String]?
    /// Compatibility projection for older local fixtures. The wire API no longer
    /// includes this field; annotations are loaded through their dedicated endpoint.
    var annotations: [APIUserBookAnnotation]? = nil
    let createdAt: String
    let updatedAt: String
    let book: APIBook
    /// Calendar year a Want-to-read book is planned for. Absent for every other state.
    var plannedYear: Int? = nil
}
