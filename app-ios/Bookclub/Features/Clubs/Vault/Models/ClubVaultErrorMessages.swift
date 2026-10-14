import SwiftUI

func isRetryableShelfMutationError(_ error: Error) -> Bool {
    if error is URLError { return true }
    if case APIClientError.transport = error { return true }
    return false
}

func safetyReportSubmissionMessage(for error: Error, copy: BookclubCopy) -> String {
    guard case let APIClientError.http(status, _, _) = error else {
        return copy.safetyReportFailed
    }
    switch status {
    case 400: return copy.safetyReportBadRequest
    case 403: return copy.safetyReportForbidden
    case 404: return copy.safetyReportNotFound
    case 409: return copy.safetyReportConflict
    case 429: return copy.safetyReportRateLimited
    default: return copy.safetyReportFailed
    }
}
