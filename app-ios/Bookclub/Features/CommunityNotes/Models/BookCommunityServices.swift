import SwiftUI

/// What the book screens need to show anonymous community notes and let a reader report
/// one. Injected through the environment so the search detail and the personal book
/// screen share one wiring point; absent in previews and fixtures that do not need it.
struct BookCommunityServices {
    let notes: BookSearchService
    let safety: ClubContractService
}

struct BookCommunityServicesKey: EnvironmentKey {
    static let defaultValue: BookCommunityServices? = nil
}

extension EnvironmentValues {
    var bookCommunityServices: BookCommunityServices? {
        get { self[BookCommunityServicesKey.self] }
        set { self[BookCommunityServicesKey.self] = newValue }
    }
}

// MARK: - Share switch rules
