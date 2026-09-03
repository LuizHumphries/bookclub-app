import SwiftUI
import UIKit

enum SharedReadingSetupEntryMode: String, Identifiable, Sendable {
    case manual
    case random

    var id: String { rawValue }
}

/// The draw commits to a local winner before moving. Its final carousel slot always
/// contains that winner; animation never decides the book or starts a server round.
struct SharedReadingDrawPlan: Equatable {
    let bookIDs: [String]
    let landingIndex: Int

    init?(bookIDs: [String], winnerID: String) {
        guard let winnerIndex = bookIDs.firstIndex(of: winnerID) else { return nil }
        self.bookIDs = bookIDs
        landingIndex = bookIDs.count == 1 ? 0 : bookIDs.count * 4 + winnerIndex
    }

    func bookID(at index: Int) -> String {
        bookIDs[((index % bookIDs.count) + bookIDs.count) % bookIDs.count]
    }

    var winnerID: String { bookID(at: landingIndex) }
}

enum SharedReadingPollSelection {
    /// The versioned poll contract accepts at most four options. Preview exactly the
    /// same stable shortlist that will be submitted, without a second selection form.
    static func candidates(from books: [APIClubBook]) -> [APIClubBook] {
        var seen = Set<String>()
        return Array(books.filter { $0.state == "available" && seen.insert($0.id).inserted }.prefix(4))
    }
}

struct SharedReadingSetupSheet: View {
    let books: [APIClubBook]
    let entryMode: SharedReadingSetupEntryMode
    let isSubmitting: Bool
    let onConfirm: (String, Date?, Int) async -> Bool

    @State private var selectedBookID: String?
    @State private var isScheduling = false
    @State private var startsNow = true
    @State private var scheduledDate = Date().addingTimeInterval(3_600)
    @State private var duration: Int
    @State private var isSaving = false
    @State private var didFail = false

    @Environment(\.dismiss) private var dismiss
    @Environment(AppSettings.self) private var settings

    private var copy: BookclubCopy { BookclubCopy(language: settings.language) }
    private var selectedBook: APIClubBook? { books.first { $0.id == selectedBookID } }

    init(
        books: [APIClubBook],
        defaultDuration: Int,
        entryMode: SharedReadingSetupEntryMode = .manual,
        isSubmitting: Bool,
        onConfirm: @escaping (String, Date?, Int) async -> Bool
    ) {
        self.books = books
        self.entryMode = entryMode
        self.isSubmitting = isSubmitting
        self.onConfirm = onConfirm
        _duration = State(initialValue: min(365, max(1, defaultDuration)))
    }

    var body: some View {
        NavigationStack {
            ScrollView {
                Group {
                    if entryMode == .random {
                        SharedReadingRandomDraw(books: books, copy: copy, onChoose: choose)
                    } else {
                        SharedReadingManualPicker(
                            books: books,
                            selectedBookID: selectedBookID,
                            copy: copy,
                            onChoose: choose
                        )
                    }
                }
                .padding(BookclubSpace.containerMargin)
                .padding(.top, BookclubSpace.stackSm)
                .padding(.bottom, BookclubSpace.stackMd)
            }
            .background(BookclubColor.surface)
            .navigationTitle("")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) { closeButton }
            }
            .navigationDestination(isPresented: $isScheduling) {
                schedule
            }
        }
        .bookclubSheet([.large])
        .interactiveDismissDisabled(isSaving || isSubmitting)
    }

    private var closeButton: some View {
        Button(copy.closeAction, systemImage: "xmark") { dismiss() }
            .labelStyle(.iconOnly)
            .disabled(isSaving || isSubmitting)
    }

    private func choose(_ bookID: String) {
        selectedBookID = bookID
        didFail = false
        isScheduling = true
    }

    private var schedule: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: BookclubSpace.stackMd) {
                Text(copy.sharedReadingSetPace)
                    .bookclubText(.headlineLg)
                    .foregroundStyle(BookclubColor.onSurface)
                    .accessibilityAddTraits(.isHeader)

                if let selectedBook {
                    SharedReadingBookOption(book: selectedBook)
                }

                if didFail {
                    BookclubNotice(text: copy.sharedReadingSelectFailed, tone: .error)
                }

                VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                    Text(copy.sharedReadingTimingSection)
                        .bookclubText(.headlineSm)
                        .foregroundStyle(BookclubColor.onSurface)
                    Picker(copy.sharedReadingTimingLabel, selection: $startsNow) {
                        Text(copy.sharedReadingStartNow).tag(true)
                        Text(copy.sharedReadingSchedule).tag(false)
                    }
                    .pickerStyle(.segmented)

                    if !startsNow {
                        DatePicker(copy.sharedReadingStartsLabel, selection: $scheduledDate, in: Date()...)
                            .tint(BookclubColor.primary)
                    }
                }

                SharedReadingDurationPicker(duration: $duration, copy: copy)
            }
            .padding(BookclubSpace.containerMargin)
        }
        .background(BookclubColor.surface)
        .disabled(isSaving || isSubmitting)
        .safeAreaInset(edge: .bottom) {
            Button(action: confirm) {
                Text(copy.sharedReadingStart)
            }
            .buttonStyle(BookclubButtonStyle(isLoading: isSaving || isSubmitting))
            .disabled(selectedBook == nil || isSaving || isSubmitting)
            .padding(BookclubSpace.containerMargin)
            .background(BookclubColor.surface)
        }
        .navigationBarBackButtonHidden(isSaving || isSubmitting)
        .toolbar {
            ToolbarItem(placement: .topBarTrailing) { closeButton }
        }
    }

    private func confirm() {
        guard let selectedBookID, !isSaving, !isSubmitting else { return }
        isSaving = true
        didFail = false
        Task {
            let succeeded = await onConfirm(selectedBookID, startsNow ? nil : scheduledDate, duration)
            isSaving = false
            if succeeded { dismiss() } else { didFail = true }
        }
    }
}

struct SharedReadingManualPicker: View {
    let books: [APIClubBook]
    var selectedBookID: String?
    let copy: BookclubCopy
    let onChoose: (String) -> Void

    var body: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackMd) {
            VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                Text(copy.sharedReadingManualTitle)
                    .bookclubText(.headlineLg)
                    .foregroundStyle(BookclubColor.onSurface)
                    .accessibilityAddTraits(.isHeader)
                Text(copy.sharedReadingManualBody)
                    .bookclubText(.bodyMd)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
            }

            if books.isEmpty {
                BookclubNotice(text: copy.sharedReadingNoEligibleBooks, tone: .info)
            }

            VStack(spacing: BookclubSpace.stackSm) {
                ForEach(books) { book in
                    Button { onChoose(book.id) } label: {
                        SharedReadingBookOption(book: book, isSelected: selectedBookID == book.id)
                    }
                    .buttonStyle(BookclubPressStyle())
                    .accessibilityAddTraits(selectedBookID == book.id ? .isSelected : [])
                }
            }
        }
    }
}

/// `nil` selection renders a read-only preview; a Boolean renders a single-choice row.
struct SharedReadingBookOption: View {
    let book: APIClubBook
    var isSelected: Bool?

    var body: some View {
        BookclubSelectionSurface(
            rim: isSelected == true ? BookclubColor.primaryFixed : BookclubColor.surfaceContainerLow
        ) {
            HStack(spacing: BookclubSpace.gutter) {
                BookclubCover(title: book.book.title, url: book.book.coverURL, size: .sm)
                    .accessibilityHidden(true)
                VStack(alignment: .leading, spacing: BookclubSpace.micro) {
                    Text(book.book.title)
                        .bookclubText(.headlineSm)
                        .foregroundStyle(BookclubColor.onSurface)
                        .fixedSize(horizontal: false, vertical: true)
                    Text(book.book.authors.joined(separator: ", "))
                        .bookclubText(.labelSm)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)
                }
                .frame(maxWidth: .infinity, alignment: .leading)
                if let isSelected {
                    Image(systemName: isSelected ? "checkmark.circle.fill" : "circle")
                        .bookclubIcon(BookclubIcon.xl)
                        .foregroundStyle(isSelected ? BookclubColor.primary : BookclubColor.outlineVariant)
                        .accessibilityHidden(true)
                }
            }
            .padding(BookclubSpace.gutter)
            .multilineTextAlignment(.leading)
        }
        .accessibilityElement(children: .combine)
    }
}

struct SharedReadingRandomDraw: View {
    @State private var books: [APIClubBook]
    let copy: BookclubCopy
    let onChoose: (String) -> Void

    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @State private var plan: SharedReadingDrawPlan?
    @State private var position: CGFloat = 0
    @State private var revealed = false
    @State private var drawAttempt = 0

    private var winner: APIClubBook? { books.first { $0.id == plan?.winnerID } }

    init(books: [APIClubBook], copy: BookclubCopy, onChoose: @escaping (String) -> Void) {
        _books = State(initialValue: books)
        self.copy = copy
        self.onChoose = onChoose
    }

    var body: some View {
        VStack(spacing: BookclubSpace.stackMd) {
            Text(copy.sharedReadingDrawTitle)
                .bookclubText(.headlineLg)
                .foregroundStyle(BookclubColor.onSurface)
                .multilineTextAlignment(.center)
                .accessibilityAddTraits(.isHeader)

            if books.isEmpty {
                BookclubNotice(text: copy.sharedReadingNoEligibleBooks, tone: .info)
            } else {
                SharedReadingDrawStage(
                    books: books,
                    plan: plan,
                    position: position,
                    revealed: revealed,
                    allowsMotion: !reduceMotion
                )
                .accessibilityHidden(true)

                VStack(spacing: BookclubSpace.stackSm) {
                    Text(revealed ? copy.sharedReadingDrawWinner : copy.sharedReadingDrawing)
                        .bookclubText(.headlineMd)
                        .foregroundStyle(BookclubColor.onSurface)

                    if revealed, let winner {
                        Text(winner.book.title)
                            .bookclubText(.headlineSm)
                            .foregroundStyle(BookclubColor.primary)
                        Text(winner.book.authors.joined(separator: ", "))
                            .bookclubText(.bodyMd)
                            .foregroundStyle(BookclubColor.onSurfaceVariant)
                        Button { onChoose(winner.id) } label: {
                            Text(copy.sharedReadingUseBook)
                        }
                        .buttonStyle(BookclubButtonStyle())
                        .padding(.top, BookclubSpace.stackSm)
                        .transition(.opacity)
                        Button(copy.sharedReadingReroll, action: reroll)
                            .buttonStyle(BookclubButtonStyle(variant: .text, size: .md))
                    }
                }
                .multilineTextAlignment(.center)
            }
        }
        .task(id: drawAttempt) { await draw() }
        .onChange(of: reduceMotion) { _, _ in drawAttempt += 1 }
        .sensoryFeedback(.success, trigger: revealed) { _, isRevealed in isRevealed }
    }

    private func reroll() {
        guard revealed else { return }
        withAnimation(nil) {
            plan = nil
            position = 0
            revealed = false
            drawAttempt += 1
        }
    }

    @MainActor
    private func draw() async {
        guard !revealed, !books.isEmpty else { return }
        if plan == nil, let chosen = books.randomElement() {
            plan = SharedReadingDrawPlan(bookIDs: books.map(\.id), winnerID: chosen.id)
        }
        guard let plan else { return }

        if !reduceMotion, books.count > 1 {
            do {
                try await Task.sleep(for: .seconds(BookclubMotion.durationDrawEntrance))
                withAnimation(BookclubMotion.draw) { position = CGFloat(plan.landingIndex) }
                try await Task.sleep(for: .seconds(BookclubMotion.durationDraw))
            } catch { return }
        } else {
            position = CGFloat(plan.landingIndex)
        }
        guard !Task.isCancelled else { return }
        withAnimation(reduceMotion ? nil : BookclubMotion.burst) { revealed = true }
        if let winner {
            UIAccessibility.post(notification: .announcement, argument: copy.sharedReadingSelectedBook(winner.book.title))
        }
    }
}

struct SharedReadingDrawStage: View {
    let books: [APIClubBook]
    let plan: SharedReadingDrawPlan?
    let position: CGFloat
    let revealed: Bool
    var allowsMotion = true

    var body: some View {
        BookclubSelectionSurface {
            GeometryReader { proxy in
                let stride = BookclubCover.Size.lg.width + BookclubSelection.carouselSpacing
                let slots = books.count == 1 ? 1 : (plan?.landingIndex ?? 0) + 3

                ZStack {
                    HStack(spacing: BookclubSelection.carouselSpacing) {
                        ForEach(0..<slots, id: \.self) { index in
                            if let book = book(at: index) {
                                BookclubCover(title: book.book.title, url: book.book.coverURL, size: .lg)
                                    .scaleEffect(revealed && index == plan?.landingIndex ? 1 : BookclubSelection.carouselScale)
                                    .opacity(!revealed || index == plan?.landingIndex ? 1 : BookclubSelection.quietOpacity)
                            }
                        }
                    }
                    .fixedSize()
                    .frame(width: proxy.size.width, alignment: .leading)
                    .offset(x: (proxy.size.width - BookclubCover.Size.lg.width) / 2 - position * stride)

                    if allowsMotion {
                        ForEach(0..<BookclubSelection.sparkCount, id: \.self) { index in
                            let angle = Double(index) * .pi * 2 / Double(BookclubSelection.sparkCount)
                            Capsule()
                                .fill(index.isMultiple(of: 2) ? BookclubColor.primary : BookclubAccent.amber.ink)
                                .frame(width: BookclubSelection.sparkSize / 2, height: BookclubSelection.sparkSize)
                                .rotationEffect(.degrees(revealed ? Double(index) * BookclubSelection.sparkRotation : 0))
                                .offset(
                                    x: revealed ? cos(angle) * BookclubSelection.sparkRadius : 0,
                                    y: revealed ? sin(angle) * BookclubSelection.sparkRadius : 0
                                )
                                .opacity(revealed ? 1 : 0)
                        }
                    }
                }
                .frame(width: proxy.size.width, height: proxy.size.height)
                .clipped()
            }
            .frame(height: BookclubSelection.carouselHeight)
        }
    }

    private func book(at index: Int) -> APIClubBook? {
        guard let plan else { return books.first }
        return books.first { $0.id == plan.bookID(at: index) }
    }
}

struct SharedReadingDurationPicker: View {
    @Binding var duration: Int
    let copy: BookclubCopy
    @Environment(\.dynamicTypeSize) private var dynamicTypeSize
    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    private var layout: AnyLayout {
        dynamicTypeSize.isAccessibilitySize
            ? AnyLayout(VStackLayout(spacing: BookclubSpace.stackSm))
            : AnyLayout(HStackLayout(alignment: .top, spacing: BookclubSpace.s1))
    }

    var body: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.gutter) {
            Text(copy.sharedReadingRoundDuration)
                .bookclubText(.headlineSm)
                .foregroundStyle(BookclubColor.onSurface)
            layout {
                preset(14, title: copy.sharedReadingPaceQuick)
                preset(30, title: copy.sharedReadingPaceSteady)
                preset(60, title: copy.sharedReadingPaceLeisurely)
            }
            BookclubSelectionSurface {
                Stepper(value: $duration, in: 1...365) {
                    VStack(alignment: .leading, spacing: BookclubSpace.micro) {
                        Text(copy.sharedReadingCustomDuration)
                            .bookclubText(.labelSm)
                            .foregroundStyle(BookclubColor.onSurfaceVariant)
                        Text(copy.sharedReadingDays(duration))
                            .bookclubText(.labelBold)
                            .foregroundStyle(BookclubColor.onSurface)
                    }
                }
                .padding(BookclubSpace.gutter)
            }
        }
    }

    private func preset(_ days: Int, title: String) -> some View {
        let selected = duration == days
        return Button {
            withAnimation(reduceMotion ? nil : BookclubMotion.standard) { duration = days }
        } label: {
            BookclubSelectionSurface(
                fill: selected ? BookclubColor.primaryFixed : BookclubColor.surfaceContainerLowest,
                rim: selected ? BookclubColor.primaryTint10 : BookclubColor.surfaceContainerLow
            ) {
                VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                    HStack(alignment: .firstTextBaseline, spacing: BookclubSpace.micro) {
                        Text(days.formatted()).bookclubText(.headlineLg)
                        Text(copy.sharedReadingDaysUnit).bookclubText(.labelSm)
                    }
                    calendar(days: days)
                    Group {
                        if dynamicTypeSize.isAccessibilitySize {
                            Text(title)
                        } else {
                            Text(title).lineLimit(2, reservesSpace: true)
                        }
                    }
                    .bookclubText(.labelSm)
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .fixedSize(horizontal: false, vertical: true)
                    Image(systemName: selected ? "checkmark.circle.fill" : "circle")
                        .bookclubIcon(BookclubIcon.md)
                        .accessibilityHidden(true)
                }
                .foregroundStyle(selected ? BookclubColor.onPrimaryFixedVariant : BookclubColor.onSurface)
                .padding(BookclubSpace.stackSm)
                .frame(maxWidth: .infinity, alignment: .leading)
            }
        }
        .buttonStyle(BookclubPressStyle())
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(copy.sharedReadingDays(days))
        .accessibilityValue(title)
        .accessibilityAddTraits(selected ? .isSelected : [])
    }

    private func calendar(days: Int) -> some View {
        Canvas { context, size in
            let columns = BookclubSelection.calendarColumns
            let rows = BookclubSelection.calendarRows
            let gap = BookclubSelection.calendarGap
            let width = (size.width - CGFloat(columns - 1) * gap) / CGFloat(columns)
            let height = (size.height - CGFloat(rows - 1) * gap) / CGFloat(rows)
            let filledRows = days == 14 ? 1 : days == 30 ? 2 : 4
            for row in 0..<rows {
                for column in 0..<columns {
                    let rect = CGRect(x: CGFloat(column) * (width + gap), y: CGFloat(row) * (height + gap), width: width, height: height)
                    context.fill(
                        Path(roundedRect: rect, cornerRadius: BookclubSelection.calendarDotRadius),
                        with: .color(BookclubColor.primary.opacity(row < filledRows ? 1 : BookclubSelection.quietOpacity))
                    )
                }
            }
        }
        .frame(height: BookclubSelection.calendarHeight)
        .accessibilityHidden(true)
    }
}
