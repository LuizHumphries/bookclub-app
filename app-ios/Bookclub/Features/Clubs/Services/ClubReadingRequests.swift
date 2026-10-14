import Foundation
import Observation
import PhotosUI
import SwiftUI
import UIKit

enum ClubReadingSelection: String, Hashable, Sendable {
    case startNew = "start_new"
    case importExisting = "import_existing"
}

struct ClubReadingRequest: Encodable {
    let selection: String
    let clubBookId: String
    let readingRecordId: String?
    let clientMutationId: String

    private enum CodingKeys: String, CodingKey {
        case selection, clubBookId, readingRecordId, clientMutationId
    }

    func encode(to encoder: Encoder) throws {
        var container = encoder.container(keyedBy: CodingKeys.self)
        try container.encode(selection, forKey: .selection)
        try container.encode(clubBookId, forKey: .clubBookId)
        try container.encodeIfPresent(readingRecordId, forKey: .readingRecordId)
        try container.encode(clientMutationId, forKey: .clientMutationId)
    }
}

// MARK: - Club list
