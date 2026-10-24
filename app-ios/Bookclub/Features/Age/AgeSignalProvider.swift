import Foundation
import UIKit
#if canImport(DeclaredAgeRange)
import DeclaredAgeRange
#endif

/// What the store told us about the 18 boundary. `nil` from a provider means "no signal":
/// the API is unavailable, the person declined, or the request failed. Nothing is posted.
enum AgeSignalResult: String, Equatable, Sendable {
    case adult
    case minor
}

@MainActor
protocol AgeSignalProviding {
    func requestAdultSignal() async -> AgeSignalResult?
}

/// Reads Apple's Declared Age Range, asking only whether the person is 18 or older.
/// Declared Age Range needs iOS 26 and the `com.apple.developer.declared-age-range`
/// entitlement; this target supports iOS 17, so below 26 (or without the framework or
/// entitlement) the provider reports no signal and the app behaves as before.
@MainActor
struct DeclaredAgeRangeProvider: AgeSignalProviding {
    func requestAdultSignal() async -> AgeSignalResult? {
        #if canImport(DeclaredAgeRange)
        if #available(iOS 26.0, *) {
            return await Self.request()
        }
        #endif
        return nil
    }

    #if canImport(DeclaredAgeRange)
    @available(iOS 26.0, *)
    private static func request() async -> AgeSignalResult? {
        guard let controller = topViewController() else { return nil }
        do {
            let response = try await AgeRangeService.shared.requestAgeRange(
                ageGates: 18,
                in: controller
            )
            switch response {
            case .sharing(let range):
                if let lower = range.lowerBound, lower >= 18 { return .adult }
                if let upper = range.upperBound, upper < 18 { return .minor }
                return nil
            case .declinedSharing:
                return nil
            @unknown default:
                return nil
            }
        } catch {
            return nil
        }
    }
    #endif

    private static func topViewController() -> UIViewController? {
        let scene = UIApplication.shared.connectedScenes
            .compactMap { $0 as? UIWindowScene }
            .first { $0.activationState == .foregroundActive }
        var top = scene?.keyWindow?.rootViewController
        while let presented = top?.presentedViewController { top = presented }
        return top
    }
}

/// Decides when to ask. Only a complete account whose age is self-declared adult gains
/// anything from the signal; it is asked at most once per account per process.
@MainActor
final class AgeSignalCoordinator {
    private let provider: any AgeSignalProviding
    private var askedAccountIDs: Set<String> = []

    init(provider: any AgeSignalProviding = DeclaredAgeRangeProvider()) {
        self.provider = provider
    }

    func shouldAsk(age: AccountAge?, accountID: String?) -> Bool {
        guard let age, let accountID, !askedAccountIDs.contains(accountID) else { return false }
        return age.ageStatus == "complete"
            && age.ageBand == "18_plus"
            && age.ageAssurance == "self_declared"
    }

    func run(authService: AuthService) async {
        let accountID = authService.currentUser?.id
        guard shouldAsk(age: authService.age, accountID: accountID), let accountID else { return }
        askedAccountIDs.insert(accountID)
        guard let result = await provider.requestAdultSignal() else { return }
        try? await authService.recordAgeSignal(source: "apple_declared_age_range", result: result.rawValue)
    }
}
