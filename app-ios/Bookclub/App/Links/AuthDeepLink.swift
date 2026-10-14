import Foundation
import Observation
import SwiftUI

enum AuthDeepLink: Equatable {
    case verifyEmail(token: String)
    case passwordReset(token: String)
}

func authLinkRetryIsAvailable(_ state: AuthLinkResultState) -> Bool {
    state == .retryableConnectivity
}

func authLinkNeedsRecovery(_ state: AuthLinkResultState) -> Bool {
    state == .terminalExpiredOrUsed || state == .terminalMalformed
}

func accountRecoveryRoute(for link: AuthDeepLink) -> AccountRoute {
    switch link {
    case .verifyEmail: return .verificationRecovery
    case .passwordReset: return .forgotPassword
    }
}

func authLinkBackRoute() -> AccountRoute { .signIn }
