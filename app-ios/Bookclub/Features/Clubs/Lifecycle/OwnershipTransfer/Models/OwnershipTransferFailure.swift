import Foundation
import Observation
import SwiftUI

enum OwnershipTransferFailure: Equatable, Sendable {
    case connectivity
    case resultMismatch
    case refresh
    case implementation
    case semantic(code: String)
}

enum OwnershipTransferRetryTarget: Equatable, Sendable {
    case none
    case mutation
    case fullRefresh
    case freshPreview
}

enum OwnershipTransferCoordinatorError: Error, Equatable, Sendable {
    case missingPreviewOperation
    case missingCommitOperation
    case missingFullRefreshOperation
}
