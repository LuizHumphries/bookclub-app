import Foundation
import Observation
import SwiftUI

/// The API's verdict on whether a claimed past day became an activity day
/// (`activityDayReason` on `POST /v1/reading-records/{id}/progress`). Unknown future values
/// degrade to `.unknown`, whose copy claims nothing about the streak.
enum ActivityDayReason: String, Sendable, CaseIterable {
    case counted
    case noAdvancement = "no_advancement"
    case partialDate = "partial_date"
    case outsideWindow = "outside_window"
    case notAdjacent = "not_adjacent"
    case unknown

    init(wire: String?) {
        self = wire.flatMap(ActivityDayReason.init(rawValue:)) ?? .unknown
    }
}

extension ActivityDayReason: Decodable {
    init(from decoder: any Decoder) throws {
        self.init(wire: try? decoder.singleValueContainer().decode(String.self))
    }
}

/// What tapping a calendar day means. The window mirrors the API: a claimed day counts only
/// within 7 days before the reader's today (and only if it touches an existing run).
enum StreakDayKind: Equatable, Sendable {
    case future
    case today
    /// Within the 7-day window: may count toward the streak when adjacent to a run.
    case catchUp
    /// Older than the window: pages are saved, but the day cannot count toward the streak.
    case tooOld

    static let windowDays = 7

    static func classify(_ day: CalendarDay, today: CalendarDay) -> StreakDayKind {
        if day > today { return .future }
        if day == today { return .today }
        return daysBetween(day, today) <= windowDays ? .catchUp : .tooOld
    }

    static func daysBetween(_ earlier: CalendarDay, _ later: CalendarDay) -> Int {
        var calendar = Calendar(identifier: .gregorian)
        calendar.timeZone = TimeZone(secondsFromGMT: 0) ?? calendar.timeZone
        func date(_ day: CalendarDay) -> Date {
            calendar.date(from: DateComponents(year: day.year, month: day.month, day: day.day)) ?? Date(timeIntervalSince1970: 0)
        }
        return calendar.dateComponents([.day], from: date(earlier), to: date(later)).day ?? 0
    }

    var isLoggable: Bool { self != .future }
}

enum StreakDayLogMode: Equatable, Sendable {
    case newPage
    case pagesRead
}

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
        todayAtSubmit: (@MainActor () -> CalendarDay)? = nil,
        submit: @escaping Submit
    ) {
        self.todayAtSubmit = todayAtSubmit ?? { today }
        self.day = day
        self.kind = StreakDayKind.classify(day, today: today)
        self.books = books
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

/// Bottom sheet opened by tapping a day of the Home streak calendar.
struct StreakDayLogSheet: View {
    @State private var model: StreakDayLogModel
    let copy: BookclubCopy
    let dateLabel: String
    @Environment(\.dismiss) private var dismiss
    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    init(model: StreakDayLogModel, copy: BookclubCopy, dateLabel: String) {
        _model = State(initialValue: model)
        self.copy = copy
        self.dateLabel = dateLabel
    }

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: BookclubSpace.stackMd) {
                Text(copy.streakDayLogTitle(date: dateLabel))
                    .bookclubText(.headlineSm)
                    .foregroundStyle(BookclubColor.onSurface)
                    .accessibilityAddTraits(.isHeader)
                if model.books.isEmpty {
                    Text(copy.streakDayLogNoBooks)
                        .bookclubText(.bodyMd)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)
                        .accessibilityIdentifier("home.streak.daylog.empty")
                } else if model.isFinished {
                    resultBlock
                } else {
                    form.disabled(model.isSaving)
                }
            }
            .padding(BookclubSpace.containerMargin)
        }
        .scrollBounceBehavior(.basedOnSize)
        .safeAreaInset(edge: .bottom, spacing: 0) { actionBar }
        .bookclubSheet([.large])
        .interactiveDismissDisabled(model.phase == .saving)
        .accessibilityIdentifier("home.streak.daylog.sheet")
    }

    /// The primary action stays pinned below the scrolling form so it is never
    /// pushed off screen by the keyboard, a note, or a long book list.
    @ViewBuilder
    private var actionBar: some View {
        if model.books.isEmpty {
            EmptyView()
        } else {
            Group {
                if model.isFinished {
                    Button(copy.doneAction) { dismiss() }
                        .buttonStyle(BookclubButtonStyle(variant: .solid, size: .lg, fullWidth: true))
                        .accessibilityIdentifier("home.streak.daylog.done")
                } else {
                    Button(copy.streakDayLogConfirm) {
                        Task { await model.confirm() }
                    }
                    .buttonStyle(BookclubButtonStyle(variant: .solid, size: .lg, fullWidth: true, isLoading: model.phase == .saving))
                    .disabled(!model.canConfirm)
                    .accessibilityIdentifier("home.streak.daylog.confirm")
                }
            }
            .padding(.horizontal, BookclubSpace.containerMargin)
            .padding(.vertical, BookclubSpace.s1)
            .background(BookclubColor.surface)
        }
    }

    @ViewBuilder
    private var form: some View {
        if model.kind == .catchUp {
            note(copy.streakDayLogCatchUpNote)
        } else if model.kind == .tooOld {
            note(copy.streakDayLogTooOldNote)
        }
        VStack(alignment: .leading, spacing: BookclubSpace.s1) {
            Text(copy.streakDayLogBookLabel)
                .bookclubText(.labelBold)
                .foregroundStyle(BookclubColor.onSurfaceVariant)
            ForEach(model.books) { book in
                bookRow(book)
            }
        }
        if let book = model.selectedBook {
            Text(copy.streakDayLogCurrent(page: book.currentPage, total: book.pageCount))
                .bookclubText(.labelSm)
                .monospacedDigit()
                .foregroundStyle(BookclubColor.onSurfaceVariant)
                .accessibilityIdentifier("home.streak.daylog.current")
            Picker(copy.streakDayLogModeLabel, selection: $model.mode) {
                Text(copy.streakDayLogModePage).tag(StreakDayLogMode.newPage)
                Text(copy.streakDayLogModePagesRead).tag(StreakDayLogMode.pagesRead)
            }
            .pickerStyle(.segmented)
            .accessibilityIdentifier("home.streak.daylog.mode")
            .onChange(of: model.mode) { model.input = "" }
            if model.mode == .newPage {
                BookclubField(
                    label: copy.streakDayLogModePage,
                    placeholder: copy.streakDayLogPagePlaceholder,
                    text: $model.input,
                    inputAccessibilityIdentifier: "home.streak.daylog.page.input",
                    errorMessage: errorText(for: model.visibleError),
                    keyboardType: .numberPad,
                    submitLabel: .done
                )
                if let page = model.validation.page {
                    previewCard(from: book.currentPage, to: page)
                }
            } else {
                pagesReadStepper(book: book)
            }
        }
        if model.phase == .failed {
            BookclubNotice(text: copy.bookUpdateFailed, tone: .error)
                .accessibilityIdentifier("home.streak.daylog.error")
        }
    }

    /// Pages-read mode: the same big value, slider and jump buttons as the book progress sheet,
    /// with the pages read as the input and the resulting page shown in the preview card.
    @ViewBuilder
    private func pagesReadStepper(book: LibraryBook) -> some View {
        let maximum = book.pageCount > 0 ? max(book.pageCount - book.currentPage, 1) : 200
        let pages = min(Int(model.input) ?? 0, maximum)
        let binding = Binding<Double>(
            get: { Double(pages) },
            set: { model.input = $0 >= 1 ? String(Int($0)) : "" }
        )
        VStack(alignment: .leading, spacing: BookclubSpace.s1) {
            HStack(alignment: .lastTextBaseline, spacing: BookclubSpace.s1) {
                Text(pages.formatted())
                    .bookclubText(.displayLg)
                    .monospacedDigit()
                    .contentTransition(.numericText(value: Double(pages)))
                    .foregroundStyle(BookclubColor.onSurface)
                Text(copy.streakDayLogModePagesRead)
                    .bookclubText(.bodyMd)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
            }
            .animation(reduceMotion ? nil : BookclubMotion.spring, value: pages)
            .accessibilityElement(children: .combine)
            .accessibilityIdentifier("home.streak.daylog.pages.value")
            Slider(value: binding, in: 0...Double(maximum), step: 1)
                .tint(BookclubColor.tertiary)
                .sensoryFeedback(.selection, trigger: pages)
                .accessibilityLabel(copy.streakDayLogModePagesRead)
                .accessibilityIdentifier("home.streak.daylog.pages.slider")
            HStack(spacing: BookclubSpace.pageJumpGap) {
                ForEach(bookPageJumpOffsets, id: \.self) { jump in
                    Button(jump > 0 ? "+\(jump)" : "\(jump)") {
                        let next = clampedBookPage(from: pages, by: jump, maximum: maximum)
                        model.input = next >= 1 ? String(next) : ""
                    }
                    .buttonStyle(
                        BookclubButtonStyle(
                            variant: .ghost,
                            size: .sm,
                            fullWidth: true,
                            accent: jump > 0 ? BookclubColor.tertiary : BookclubColor.error
                        )
                    )
                    .frame(maxWidth: .infinity, minHeight: BookclubSpace.tapTarget)
                }
            }
            if let message = errorText(for: model.visibleError) {
                BookclubNotice(text: message, tone: .error)
            }
        }
        if let page = model.validation.page {
            previewCard(from: book.currentPage, to: page)
        }
    }

    /// "Page 10 → page 145" as two large numerals joined by an arrow.
    private func previewCard(from: Int, to: Int) -> some View {
        HStack(spacing: BookclubSpace.stackMd) {
            previewColumn(label: copy.streakDayLogPreviewNow, value: from, emphasized: false)
            Image(systemName: "arrow.right")
                .bookclubIcon(BookclubIcon.md)
                .foregroundStyle(BookclubColor.tertiary)
                .accessibilityHidden(true)
            previewColumn(label: copy.streakDayLogModePage, value: to, emphasized: true)
        }
        .frame(maxWidth: .infinity)
        .padding(BookclubSpace.containerMargin)
        .background(BookclubColor.tertiary.opacity(0.1), in: RoundedRectangle(cornerRadius: 16, style: .continuous))
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(copy.streakDayLogPreview(from: from, to: to))
        .accessibilityIdentifier("home.streak.daylog.preview")
    }

    private func previewColumn(label: String, value: Int, emphasized: Bool) -> some View {
        VStack(spacing: 2) {
            Text(label)
                .bookclubText(.labelSm)
                .foregroundStyle(BookclubColor.onSurfaceVariant)
            Text(value.formatted())
                .bookclubText(.headlineSm)
                .monospacedDigit()
                .foregroundStyle(emphasized ? BookclubColor.tertiary : BookclubColor.onSurface)
        }
        .frame(maxWidth: .infinity)
    }

    private var resultBlock: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackMd) {
            if case let .done(reason) = model.phase {
                BookclubNotice(
                    text: copy.streakDayLogResult(reason),
                    tone: reason == .noAdvancement ? .info : .success
                )
                .accessibilityIdentifier("home.streak.daylog.result")
            }
        }
    }

    private func note(_ text: String) -> some View {
        Text(text)
            .bookclubText(.bodyMd)
            .foregroundStyle(BookclubColor.onSurfaceVariant)
            .fixedSize(horizontal: false, vertical: true)
            .accessibilityIdentifier("home.streak.daylog.note")
    }

    private func errorText(for validation: StreakDayLogValidation?) -> String? {
        switch validation {
        case let .notHigher(current): copy.streakDayLogErrorNotHigher(current: current)
        case let .tooHigh(total): copy.streakDayLogErrorTooHigh(total: total)
        case .invalid: copy.streakDayLogErrorNotHigher(current: model.selectedBook?.currentPage ?? 0)
        default: nil
        }
    }

    private func bookRow(_ book: LibraryBook) -> some View {
        let selected = book.id == model.selectedBookID
        return Button {
            model.select(book.id)
        } label: {
            HStack(spacing: BookclubSpace.s1) {
                Image(systemName: selected ? "checkmark.circle.fill" : "circle")
                    .bookclubIcon(BookclubIcon.md)
                    .foregroundStyle(selected ? BookclubColor.primary : BookclubColor.onSurfaceVariant)
                VStack(alignment: .leading, spacing: 0) {
                    Text(book.title)
                        .bookclubText(.labelBold)
                        .foregroundStyle(BookclubColor.onSurface)
                        .lineLimit(2)
                    Text(book.author)
                        .bookclubText(.labelSm)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)
                        .lineLimit(1)
                }
                Spacer(minLength: 0)
            }
            .frame(maxWidth: .infinity, minHeight: BookclubSpace.tapTarget, alignment: .leading)
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(book.title)
        .accessibilityAddTraits(selected ? [.isButton, .isSelected] : .isButton)
        .accessibilityIdentifier("home.streak.daylog.book.\(book.id)")
    }
}

extension StreakDayLogModel: Identifiable {
    nonisolated var id: String { "streak-day-log" }
}

/// "October 5" / "5 de outubro", built from components so the day never shifts across zones.
func streakDayLabel(_ day: CalendarDay, language: AppLanguage) -> String {
    var calendar = Calendar(identifier: .gregorian)
    calendar.timeZone = TimeZone(secondsFromGMT: 0) ?? calendar.timeZone
    guard let date = calendar.date(from: DateComponents(year: day.year, month: day.month, day: day.day)) else {
        return day.iso
    }
    let formatter = DateFormatter()
    formatter.locale = Locale(identifier: language == .englishUS ? "en_US" : "pt_BR")
    formatter.calendar = calendar
    formatter.timeZone = calendar.timeZone
    formatter.setLocalizedDateFormatFromTemplate("MMMMd")
    return formatter.string(from: date)
}

/// Serializes day-log submissions per book across sheets, so a dismissed sheet's in-flight save
/// cannot race a second sheet for the same book.
@MainActor
final class StreakDayLogInFlight {
    private var ids: Set<String> = []

    struct Busy: Error {}

    func run<T>(_ id: String, _ work: () async throws -> T) async throws -> T {
        guard ids.insert(id).inserted else { throw Busy() }
        defer { ids.remove(id) }
        return try await work()
    }
}

/// The reader's "today" at submission: the current instant read in the profile time zone
/// (`reading-stats.timeZone`), never earlier than the profile today seen at open. Falls back to
/// the device zone when the profile zone is missing or unknown.
enum StreakDayLogClock {
    static func todayAtSubmit(openToday: CalendarDay, profileTimeZone: String?, now: Date) -> CalendarDay {
        var calendar = Calendar(identifier: .gregorian)
        calendar.timeZone = profileTimeZone.flatMap(TimeZone.init(identifier:)) ?? .current
        return max(openToday, CalendarDay(now, calendar: calendar))
    }
}
