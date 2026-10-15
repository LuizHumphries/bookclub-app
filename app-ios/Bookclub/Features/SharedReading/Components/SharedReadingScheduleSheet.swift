import Foundation
import SwiftUI

struct SharedReadingScheduleSheet: View {
    let round: APISharedReadingRound
    let isSubmitting: Bool
    let onConfirm: (Date, Int) async -> Bool

    @State private var startsAt: Date
    @State private var duration: Int
    @State private var didFail = false

    @Environment(\.dismiss) private var dismiss
    @Environment(AppSettings.self) private var settings

    private var copy: BookclubCopy { BookclubCopy(language: settings.language) }

    init(
        round: APISharedReadingRound,
        isSubmitting: Bool,
        onConfirm: @escaping (Date, Int) async -> Bool
    ) {
        self.round = round
        self.isSubmitting = isSubmitting
        self.onConfirm = onConfirm
        let earliest = Date().addingTimeInterval(60)
        let current = APITimestamp.parse(round.startsAt) ?? earliest
        _startsAt = State(initialValue: max(earliest, current))
        _duration = State(initialValue: min(365, max(1, round.durationDays)))
    }

    var body: some View {
        NavigationStack {
            Form {
                if didFail {
                    Section {
                        BookclubNotice(text: copy.sharedReadingUpdateFailed, tone: .error)
                    }
                }

                Section(copy.sharedReadingTimingSection) {
                    DatePicker(
                        copy.sharedReadingStartsLabel,
                        selection: $startsAt,
                        in: Date()...
                    )
                    Stepper(copy.sharedReadingDays(duration), value: $duration, in: 1...365)
                }
            }
            .navigationTitle(copy.sharedReadingEditSchedule)
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button(copy.cancelAction) { dismiss() }
                }
                ToolbarItem(placement: .confirmationAction) {
                    Button(copy.sharedReadingSaveSchedule) {
                        confirm()
                    }
                    .disabled(isSubmitting)
                }
            }
        }
        .bookclubSheet([.medium])
    }

    private func confirm() {
        guard !isSubmitting else { return }
        didFail = false
        Task {
            if await onConfirm(startsAt, duration) {
                dismiss()
            } else {
                didFail = true
            }
        }
    }
}
