import Foundation

/// The fixed set of preset avatars the API accepts (`avatarPreset`). `nil` means initials on a
/// token colour derived from the owner's id. The keys are stable and double as the asset names
/// under `Resources/Assets.xcassets/Avatars`, so the final art can be swapped without code changes.
enum AvatarPreset {
    static let keys: [String] = (1...24).map { String(format: "book-%02d", $0) }

    static func isValid(_ key: String?) -> Bool {
        key.map(keys.contains) ?? false
    }

    /// An unknown key (a newer server set) renders as initials instead of a missing image.
    static func resolved(_ key: String?) -> String? {
        isValid(key) ? key : nil
    }
}
