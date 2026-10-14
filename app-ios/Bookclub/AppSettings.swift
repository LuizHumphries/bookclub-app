import Foundation
import ImageIO
import Observation
import SwiftUI
import UIKit
import UniformTypeIdentifiers

enum AppLanguage: String, CaseIterable, Identifiable, Sendable {
    case englishUS = "en-US"
    case portugueseBR = "pt-BR"

    var id: String { rawValue }

    var locale: Locale {
        Locale(identifier: rawValue)
    }

    var displayName: String {
        switch self {
        case .englishUS: return "English"
        case .portugueseBR: return "Português"
        }
    }

    /// The default only. The reader can override it in Account.
    static func forRegion(_ regionCode: String?) -> AppLanguage {
        switch regionCode?.uppercased() {
        case "BR":
            return .portugueseBR
        default:
            return .englishUS
        }
    }
}

/// How the page history is ordered. Raw values are the API `order` query values.
/// The app only ever asks for insertion order (`recorded`).
enum ProgressHistorySort: String, CaseIterable, Sendable {
    case recorded
    case read
}

/// Resolves the region the reader is in.
///
/// The authoritative source is the API, which can read the region off the request IP
/// without the client ever talking to a geolocation vendor or asking for location
/// permission. That endpoint does not exist yet, so `DeviceRegionProvider` stands in.
/// When it lands, add a provider that calls it and pass it to `AppSettings`.
protocol RegionProviding: Sendable {
    func currentRegionCode() async -> String?
}

struct DeviceRegionProvider: RegionProviding {
    func currentRegionCode() async -> String? {
        Locale.current.region?.identifier
    }
}

enum AppTheme: String, CaseIterable, Identifiable, Sendable {
    case light
    case dark

    var id: String { rawValue }

    var colorScheme: ColorScheme {
        switch self {
        case .light: return .light
        case .dark: return .dark
        }
    }
}

/// The six Nookling home-screen icons the reader can pick between.
///
/// A1 is the primary icon in the asset catalog, so it has no alternate name — that is
/// how UIKit spells "go back to the default".
enum AppIcon: String, CaseIterable, Identifiable, Sendable {
    case nooklingA1 = "nookling-a1"
    case nooklingA2 = "nookling-a2"
    case nooklingA3 = "nookling-a3"
    case nooklingA4 = "nookling-a4"
    case nooklingA5 = "nookling-a5"
    case nooklingA6 = "nookling-a6"

    var id: String { rawValue }

    var alternateName: String? {
        switch self {
        case .nooklingA1: return nil
        case .nooklingA2: return "AppIconA2"
        case .nooklingA3: return "AppIconA3"
        case .nooklingA4: return "AppIconA4"
        case .nooklingA5: return "AppIconA5"
        case .nooklingA6: return "AppIconA6"
        }
    }

    /// The square artwork used to preview the choice inside the app.
    var previewAsset: String {
        switch self {
        case .nooklingA1: return "AppIconPreviewA1"
        case .nooklingA2: return "AppIconPreviewA2"
        case .nooklingA3: return "AppIconPreviewA3"
        case .nooklingA4: return "AppIconPreviewA4"
        case .nooklingA5: return "AppIconPreviewA5"
        case .nooklingA6: return "AppIconPreviewA6"
        }
    }

    static func forAlternateName(_ name: String?) -> AppIcon {
        allCases.first { $0.alternateName == name } ?? .nooklingA1
    }
}

enum ProfileImageError: Error {
    case unreadable
    case tooLarge
}

extension String {
    var nilIfEmpty: String? { isEmpty ? nil : self }

    /// Account images are either compact data references written by this app or a URL
    /// returned by a future image host. Keeping the decoding here lets every surface use
    /// the same server value without copying transport details into views.
    var bookclubImage: UIImage? {
        guard hasPrefix("data:image/"),
              let separator = firstIndex(of: ",") else { return nil }
        let encoded = String(self[index(after: separator)...])
        guard let data = Data(base64Encoded: encoded) else { return nil }
        return UIImage(data: data)
    }

    var bookclubImageURL: URL? {
        guard !hasPrefix("data:") else { return nil }
        // Compact Club references are authenticated API resources. They are hydrated
        // by ClubService; treating them as public URLs would omit the bearer boundary.
        if hasPrefix("/v1/clubs/") && contains("/image") { return nil }
        if hasPrefix("http://") {
            return URL(string: "https://" + dropFirst("http://".count))
        }
        return URL(string: self)
    }
}

extension UIImage {
    /// Centre-cropped to a square and scaled down, preserving orientation.
    func squareThumbnail(side: CGFloat) -> UIImage {
        let source = min(size.width, size.height)
        let target = min(side, source)
        let format = UIGraphicsImageRendererFormat.default()
        format.scale = 1
        format.opaque = true

        return UIGraphicsImageRenderer(size: CGSize(width: target, height: target), format: format)
            .image { _ in
                let scale = target / source
                let width = size.width * scale
                let height = size.height * scale
                draw(in: CGRect(
                    x: (target - width) / 2,
                    y: (target - height) / 2,
                    width: width,
                    height: height
                ))
            }
    }
}

/// The reader's profile picture cache. The account owns the image reference now; this
/// file keeps a local thumbnail so the Account tab never waits on the network.
struct ProfileImageStore: Sendable {
    private let fileURL: URL

    init(directory: URL? = nil) {
        let base = directory ?? FileManager.default
            .urls(for: .applicationSupportDirectory, in: .userDomainMask)[0]
        try? FileManager.default.createDirectory(at: base, withIntermediateDirectories: true)
        fileURL = base.appendingPathComponent("profile-image.jpg")
    }

    func load() -> Data? {
        try? Data(contentsOf: fileURL)
    }

    func save(_ data: Data) throws {
        try data.write(to: fileURL, options: [.atomic, .completeFileProtection])
    }

    func clear() {
        try? FileManager.default.removeItem(at: fileURL)
    }
}

@MainActor
@Observable
final class AppSettings {
    private enum Key {
        static let language = "settings.language"
        static let theme = "settings.theme"
        /// Device-local, versioned guard for the one-time native notification prompt.
        /// This is deliberately not account state: the OS permission belongs to the app
        /// installation, even when the reader signs out or changes accounts.
        static let notificationPermissionPromptV1Attempted =
            "settings.notificationPermissionPrompt.v1.attempted"
    }

    /// Region decides until the reader picks a language in Account; after that the
    /// choice sticks, and `refreshLanguage()` stops overriding it.
    private(set) var language: AppLanguage

    var theme: AppTheme {
        didSet {
            guard theme != oldValue else { return }
            defaults.set(theme.rawValue, forKey: Key.theme)
        }
    }

    private(set) var icon: AppIcon
    private(set) var profileImage: UIImage?
    private(set) var notificationPermissionPromptV1Attempted: Bool

    @ObservationIgnored private let regionProvider: RegionProviding
    @ObservationIgnored private let defaults: UserDefaults
    @ObservationIgnored private let profileImages: ProfileImageStore
    @ObservationIgnored private var hasChosenLanguage: Bool

    init(
        regionProvider: RegionProviding = DeviceRegionProvider(),
        defaults: UserDefaults = .standard,
        profileImages: ProfileImageStore = ProfileImageStore()
    ) {
        self.regionProvider = regionProvider
        self.defaults = defaults
        self.profileImages = profileImages

        let stored = defaults.string(forKey: Key.language).flatMap(AppLanguage.init(rawValue:))
        hasChosenLanguage = stored != nil
        language = stored ?? .forRegion(Locale.current.region?.identifier)
        theme = defaults.string(forKey: Key.theme).flatMap(AppTheme.init(rawValue:)) ?? .light
        icon = .forAlternateName(UIApplication.shared.alternateIconName)
        profileImage = profileImages.load().flatMap(UIImage.init(data:))
        notificationPermissionPromptV1Attempted = defaults.bool(
            forKey: Key.notificationPermissionPromptV1Attempted
        )
    }

    /// Claims the first-launch permission attempt exactly once. UserDefaults is the
    /// correct boundary for this ordinary, non-sensitive device preference; callers must
    /// invoke this before presenting the native permission request.
    @discardableResult
    func claimNotificationPermissionPromptV1() -> Bool {
        guard !notificationPermissionPromptV1Attempted else { return false }
        notificationPermissionPromptV1Attempted = true
        defaults.set(true, forKey: Key.notificationPermissionPromptV1Attempted)
        return true
    }

    func setLanguage(_ language: AppLanguage) {
        // An explicit pick counts even when it equals the current language, otherwise the later
        // region refresh would still override it.
        hasChosenLanguage = true
        defaults.set(language.rawValue, forKey: Key.language)
        guard language != self.language else { return }
        self.language = language
    }

    /// Resolves the region-derived language, unless the reader has already chosen one.
    func refreshLanguage() async {
        guard !hasChosenLanguage else { return }
        language = .forRegion(await regionProvider.currentRegionCode())
    }

    func setIcon(_ icon: AppIcon) async {
        guard icon != self.icon, UIApplication.shared.supportsAlternateIcons else { return }
        do {
            try await UIApplication.shared.setAlternateIconName(icon.alternateName)
            self.icon = icon
        } catch {
            self.icon = .forAlternateName(UIApplication.shared.alternateIconName)
        }
    }

    /// Stores a square thumbnail rather than the original: the avatar is never shown
    /// larger than 88pt, and a full-resolution photo would be megabytes on disk.
    func setProfileImage(_ data: Data) throws {
        guard let square = UIImage(data: data)?.squareThumbnail(side: 512),
              let jpeg = square.jpegData(compressionQuality: 0.85) else {
            throw ProfileImageError.unreadable
        }
        try profileImages.save(jpeg)
        profileImage = square
    }

    /// Encodes the selected Club image without transforming its bytes, format, or
    /// dimensions. The API owns the same three-megabyte limit, so reject an oversized
    /// selection before constructing a request body that cannot succeed.
    func imageReference(_ data: Data) throws -> String {
        guard data.count <= 3_000_000,
              let source = CGImageSourceCreateWithData(data as CFData, nil),
              let typeIdentifier = CGImageSourceGetType(source),
              let mimeType = UTType(typeIdentifier as String)?.preferredMIMEType,
              Self.clubImageMIMETypes.contains(mimeType) else {
            throw data.count > 3_000_000 ? ProfileImageError.tooLarge : ProfileImageError.unreadable
        }

        return "data:\(mimeType);base64,\(data.base64EncodedString())"
    }

    private static let clubImageMIMETypes: Set<String> = [
        "image/jpeg", "image/png", "image/gif", "image/webp", "image/heic", "image/heif"
    ]

    /// Account images retain the historical compact thumbnail contract. Club image
    /// selection uses `imageReference(_:)` above and never passes through this path.
    func profileImageReference(_ data: Data) throws -> String {
        guard let image = UIImage(data: data) else { throw ProfileImageError.unreadable }
        for side in [64.0, 48.0, 32.0] {
            let square = image.squareThumbnail(side: side)
            for quality in [0.55, 0.35, 0.2] {
                guard let jpeg = square.jpegData(compressionQuality: quality) else { continue }
                let reference = "data:image/jpeg;base64,\(jpeg.base64EncodedString())"
                if reference.utf8.count <= 1_900 {
                    return reference
                }
            }
        }

        throw ProfileImageError.tooLarge
    }

    func clearProfileImage() {
        profileImages.clear()
        profileImage = nil
    }
}
