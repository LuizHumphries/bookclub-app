import Foundation
import Observation
import PhotosUI
import SwiftUI
import UIKit

/// Keeps a selected Club image available through the current server revision while
/// leaving the API projection compact. A revisioned key retires stale artwork after
/// another device changes the image.
@MainActor
final class ClubImageCache {
    static let shared = ClubImageCache()

    private let storage = NSCache<NSString, UIImage>()
    private var keyByClubID: [String: NSString] = [:]

    private init() {
        storage.countLimit = 12
        storage.totalCostLimit = 12_000_000
    }

    func image(for clubID: String, version: String? = nil) -> UIImage? {
        let key = version.map { "\(clubID):\($0)" } ?? clubID
        return storage.object(forKey: key as NSString)
    }

    func insert(_ image: UIImage, for clubID: String, version: String? = nil) {
        if let oldKey = keyByClubID[clubID] {
            storage.removeObject(forKey: oldKey)
        }
        let key = version.map { "\(clubID):\($0)" } ?? clubID
        let pixelCost = (image.cgImage.map { $0.width * $0.height * 4 }) ?? 0
        storage.setObject(image, forKey: key as NSString, cost: pixelCost)
        keyByClubID[clubID] = key as NSString
    }

    func remove(for clubID: String) {
        if let key = keyByClubID.removeValue(forKey: clubID) {
            storage.removeObject(forKey: key)
        }
        storage.removeObject(forKey: clubID as NSString)
    }
}
