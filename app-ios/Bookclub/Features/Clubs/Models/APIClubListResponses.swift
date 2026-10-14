import Foundation
import Observation
import PhotosUI
import SwiftUI
import UIKit

/// Authenticated Club artwork transport. The response carries the original data URL
/// so the caller can decode the exact bytes selected on another device.
struct APIClubImageResponse: Decodable, Hashable, Sendable {
    let image: String
}

/// The list endpoint has the same Club identity as a detail response plus a bounded,
/// server-computed summary. Keeping this as a separate transport projection prevents a
/// list summary from being mistaken for a complete ClubSnapshot.
struct APIClubListSummaryResponse: Decodable, Sendable {
    struct BookConnection: Decodable, Sendable {
        let bookId: String
        let externalId: String?
        let hasViewerReading: Bool
    }

    struct ViewerReading: Decodable, Sendable {
        let clubBookId: String
        let book: APIBook
        let trackedPages: Int
        let readerCount: Int
    }

    let memberCount: Int
    let bookCount: Int
    let bookConnections: [BookConnection]
    let viewerReading: ViewerReading?
}

struct APIClubListItemResponse: Decodable, Sendable {
    let club: APIClubSuccessResponse
    let summary: APIClubListSummaryResponse

    init(from decoder: Decoder) throws {
        club = try APIClubSuccessResponse(from: decoder)
        let container = try decoder.container(keyedBy: CodingKeys.self)
        summary = try container.decode(APIClubListSummaryResponse.self, forKey: .summary)
    }

    private enum CodingKeys: String, CodingKey {
        case summary
    }

    func asSummary() -> ClubSummary {
        let apiClub = club.asAPIClub()
        let reading = summary.viewerReading.map { value in
            ClubReading(
                book: BookSummary(value.book),
                targetPage: max(0, value.book.pageCount),
                readerPage: max(0, value.trackedPages),
                readerCount: max(1, value.readerCount)
            )
        }
        return ClubSummary(
            apiClub: apiClub,
            memberCount: summary.memberCount,
            reading: reading,
            bookCount: summary.bookCount,
            bookConnections: summary.bookConnections.map {
                ClubBookConnection(
                    bookID: $0.bookId,
                    externalID: $0.externalId,
                    hasViewerReading: $0.hasViewerReading
                )
            }
        )
    }
}
