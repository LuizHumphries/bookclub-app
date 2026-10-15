import Foundation
import Observation
import PhotosUI
import SwiftUI
import UIKit

struct APIClubBook: Decodable, Hashable, Sendable, Identifiable {
    let id: String
    let clubId: String
    let state: String
    let registeredAt: String?
    let archivedAt: String?
    let pastReadAt: String?
    let readOn: String?
    let pastReadMembers: [APIPastReadMember]
    let shelfGraceEndsAt: String?
    let createdAt: String?
    let updatedAt: String?
    let book: APIBook

    init(
        id: String,
        clubId: String,
        state: String,
        registeredAt: String? = nil,
        archivedAt: String? = nil,
        pastReadAt: String? = nil,
        readOn: String? = nil,
        pastReadMembers: [APIPastReadMember] = [],
        shelfGraceEndsAt: String? = nil,
        createdAt: String? = nil,
        updatedAt: String? = nil,
        book: APIBook
    ) {
        self.id = id
        self.clubId = clubId
        self.state = state
        self.registeredAt = registeredAt
        self.archivedAt = archivedAt
        self.pastReadAt = pastReadAt
        self.readOn = readOn
        self.pastReadMembers = pastReadMembers
        self.shelfGraceEndsAt = shelfGraceEndsAt
        self.createdAt = createdAt
        self.updatedAt = updatedAt
        self.book = book
    }

    private enum CodingKeys: String, CodingKey {
        case id, clubId, state, registeredAt, archivedAt, pastReadAt, readOn, pastReadMembers, shelfGraceEndsAt
        case createdAt, updatedAt, book
    }

    init(from decoder: Decoder) throws {
        let c = try decoder.container(keyedBy: CodingKeys.self)
        id = try c.decode(String.self, forKey: .id)
        clubId = try c.decode(String.self, forKey: .clubId)
        state = try c.decode(String.self, forKey: .state)
        registeredAt = try c.decodeIfPresent(String.self, forKey: .registeredAt)
        archivedAt = try c.decodeIfPresent(String.self, forKey: .archivedAt)
        pastReadAt = try c.decodeIfPresent(String.self, forKey: .pastReadAt)
        readOn = try c.decodeIfPresent(String.self, forKey: .readOn)
        pastReadMembers = try c.decodeIfPresent([APIPastReadMember].self, forKey: .pastReadMembers) ?? []
        shelfGraceEndsAt = try c.decodeIfPresent(String.self, forKey: .shelfGraceEndsAt)
        createdAt = try c.decodeIfPresent(String.self, forKey: .createdAt)
        updatedAt = try c.decodeIfPresent(String.self, forKey: .updatedAt)
        book = try c.decode(APIBook.self, forKey: .book)
    }
}
