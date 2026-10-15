import Foundation
import Observation
import PhotosUI
import SwiftUI
import UIKit

enum ClubBookCollectionPresentation: Equatable, Sendable {
    case empty
    case single
    case deck

    static func resolve(bookCount: Int) -> Self {
        switch bookCount {
        case ..<1: return .empty
        case 1: return .single
        default: return .deck
        }
    }
}
