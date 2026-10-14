import Foundation

enum PushSyncResult: Equatable, Sendable {
    case nothingToDo
    case registered
    case removed
    case permissionRequired
    case waitingForDeviceMapping
    case configurationUnavailable
    case retryableFailure
    case sessionChanged
}
