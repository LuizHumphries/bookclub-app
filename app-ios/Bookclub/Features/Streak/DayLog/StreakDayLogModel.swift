import Foundation
import Observation
import SwiftUI

/// View model for the day drawer. It owns selection, validation and the submitted result; the
/// network call is injected so tests do not need a server.
@MainActor
@Observable
final class StreakDayLogModel {
    enum Phase: Equatable {
        case editing
        case saving
        case done(ActivityDayReason?)
        case failed
    }

    /// Logs `page` for the book and returns the API verdict. `readAt` is nil for today.
    typealias Submit = @MainActor (_ bookID: String, _ page: Int, _ readAt: PartialDate?) async throws -> ActivityDayReason?

    let day: CalendarDay
    let kind: StreakDayKind
    let books: [LibraryBook]
    var selectedBookID: String?
    var input = ""
    var mode: StreakDayLogMode = .newPage
    private(set) var phase: Phase = .editing

    @ObservationIgnored private let submit: Submit
    @ObservationIgnored private let todayAtSubmit: @MainActor () -> CalendarDay

    init(
        day: CalendarDay,
        today: CalendarDay,
        books: [LibraryBook],
        mode: StreakDayLogMode = .newPage,
        todayAtSubmit: (@MainActor () -> CalendarDay)? = nil,
        submit: @escaping Submit
    ) {
        self.todayAtSubmit = todayAtSubmit ?? { today }
        self.day = day
        self.kind = StreakDayKind.classify(day, today: today)
        self.books = books
        self.mode = mode
        self.submit = submit
        self.selectedBookID = books.count == 1 ? books.first?.id : nil
    }

    var selectedBook: LibraryBook? { books.first { $0.id == selectedBookID } }

    var validation: StreakDayLogValidation {
        guard let book = selectedBook else { return .empty }
        return .validate(input: input, mode: mode, current: book.currentPage, total: book.pageCount)
    }

    /// An error is shown only once the reader has typed something.
    var visibleError: StreakDayLogValidation? {
        switch validation {
        case .empty, .valid: nil
        default: validation
        }
    }

    var canConfirm: Bool {
        kind.isLoggable && validation.page != nil && phase != .saving
    }

    var isFinished: Bool {
        if case .done = phase { return true }
        return false
    }

    /// The day sent as `readAt`: absent for today, a day-precision local date for the past.
    /// "Today" is recomputed at submission, so a sheet opened before midnight and confirmed
    /// after it sends the selected day explicitly instead of letting the API credit the new day.
    var readAt: PartialDate? {
        day == todayAtSubmit() ? nil : PartialDate(year: day.year, month: day.month, day: day.day, precision: .day)
    }

    var isSaving: Bool { phase == .saving }

    func select(_ id: String) {
        guard !isSaving else { return }
        selectedBookID = id
        input = ""
        phase = .editing
    }

    func confirm() async {
        guard canConfirm, let id = selectedBookID, let page = validation.page else { return }
        phase = .saving
        do {
            let reason = try await submit(id, page, readAt)
            phase = .done(reason)
        } catch {
            phase = .failed
        }
    }
}

extension StreakDayLogModel: Identifiable {
    nonisolated var id: String { "streak-day-log" }
}
