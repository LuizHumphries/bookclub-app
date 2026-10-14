import SwiftUI
import UIKit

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
