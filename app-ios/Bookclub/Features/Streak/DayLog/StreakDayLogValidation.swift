import Foundation
import Observation
import SwiftUI

enum StreakDayLogValidation: Equatable, Sendable {
    case empty
    case invalid
    case notHigher(current: Int)
    case tooHigh(total: Int)
    case valid(page: Int)

    var page: Int? {
        if case let .valid(page) = self { return page }
        return nil
    }

    /// The API takes an absolute page that must exceed the record's current page, and the page
    /// cannot pass the total when it is known (`total <= 0` means unknown).
    /// `recordReadingProgress.page` maximum in the OpenAPI contract (2^53 - 1).
    static let maxTransportPage = 9_007_199_254_740_991

    static func validate(input: String, mode: StreakDayLogMode, current: Int, total: Int) -> StreakDayLogValidation {
        let trimmed = input.trimmingCharacters(in: .whitespacesAndNewlines)
        if trimmed.isEmpty { return .empty }
        guard let number = Int(trimmed), number > 0, number <= Self.maxTransportPage else { return .invalid }
        var target = number
        if mode == .pagesRead {
            let (sum, overflow) = current.addingReportingOverflow(number)
            if overflow || sum > Self.maxTransportPage { return total > 0 ? .tooHigh(total: total) : .invalid }
            target = sum
        }
        if target <= current { return .notHigher(current: current) }
        if total > 0, target > total { return .tooHigh(total: total) }
        return .valid(page: target)
    }
}
