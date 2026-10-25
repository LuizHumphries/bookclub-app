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

extension String {
    var nilIfEmpty: String? { isEmpty ? nil : self }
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
    private(set) var notificationPermissionPromptV1Attempted: Bool

    @ObservationIgnored private let regionProvider: RegionProviding
    @ObservationIgnored private let defaults: UserDefaults
    @ObservationIgnored private var hasChosenLanguage: Bool

    init(
        regionProvider: RegionProviding = DeviceRegionProvider(),
        defaults: UserDefaults = .standard
    ) {
        self.regionProvider = regionProvider
        self.defaults = defaults

        let stored = defaults.string(forKey: Key.language).flatMap(AppLanguage.init(rawValue:))
        hasChosenLanguage = stored != nil
        language = stored ?? .forRegion(Locale.current.region?.identifier)
        theme = defaults.string(forKey: Key.theme).flatMap(AppTheme.init(rawValue:)) ?? .light
        icon = .forAlternateName(UIApplication.shared.alternateIconName)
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
}
