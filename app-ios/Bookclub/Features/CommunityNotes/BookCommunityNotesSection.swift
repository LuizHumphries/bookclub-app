import SwiftUI

/// Reads the services from the environment; draws nothing when there are none.
struct BookCommunityNotesSection: View {
    let bookID: String

    @Environment(\.bookCommunityServices) private var services

    var body: some View {
        if let services {
            CommunityNotesSection(bookID: bookID, services: services)
                .id(bookID)
        }
    }
}
