import Foundation
import Observation

/// The result of consuming an inbound auth link. Terminal token failures are
/// distinct from transport failures so Retry is offered only when appropriate.
enum AuthLinkResultState: Equatable {
    case idle
    case loading
    case succeeded
    case terminalExpiredOrUsed
    case terminalMalformed
    case retryableConnectivity
    case failed
}
