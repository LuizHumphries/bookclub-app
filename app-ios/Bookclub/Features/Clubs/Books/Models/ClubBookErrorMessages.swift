import Foundation
import Observation
import PhotosUI
import SwiftUI
import UIKit

func clubBookAddErrorMessage(for error: Error, copy: BookclubCopy) -> String {
    guard let clientError = error as? APIClientError else {
        return copy.clubBookAddFailed
    }
    return copy.apiErrorMessage(
        code: clientError.errorCode?.rawValue,
        fallback: copy.clubBookAddFailed
    )
}

func clubCreateErrorMessage(for error: Error, copy: BookclubCopy) -> String {
    guard let clientError = error as? APIClientError else {
        return copy.clubCreateFailed
    }
    return copy.apiErrorMessage(
        code: clientError.errorCode?.rawValue,
        fallback: copy.clubCreateFailed
    )
}

func isClubBookCapacityError(_ error: Error) -> Bool {
    guard let clientError = error as? APIClientError else { return false }
    return clientError.errorCode?.rawValue == "CLUB_BOOK_LIMIT_REACHED"
}
