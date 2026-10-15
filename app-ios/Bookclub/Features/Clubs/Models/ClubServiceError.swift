import Foundation
import Observation
import PhotosUI
import SwiftUI
import UIKit

enum ClubServiceError: Error {
    case emptyInvitationToken
    case unavailable
    case withdrawalTargetUnavailable
    case withdrawalResponseMismatch
    case clubBookResponseMismatch
    case malformedAnnotationsPage(expected: Int, received: Int)
    case nonProgressingAnnotationsPage
    case annotationPaginationLimitExceeded
}
