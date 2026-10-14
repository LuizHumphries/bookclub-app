import SwiftUI
import UIKit

struct SharedReadingParticipantSelectionOptions: View {
    let records: [APIReadingRecord]
    let preferredRecordID: String?
    let deadlinePassed: Bool
    let isSubmitting: Bool
    let errorMessage: String?
    let copy: BookclubCopy
    let onSelect: (ClubReadingSelection, String?) async -> Bool
    var onSelectionSucceeded: (() -> Void)?

    @State private var isSaving = false
    @State private var didFail = false
    @State private var lastSelection: (ClubReadingSelection, String?)?

    private var primaryRecord: APIReadingRecord? {
        records.first(where: { $0.id == preferredRecordID }) ?? records.first
    }

    private var otherRecords: [APIReadingRecord] {
        guard let primaryRecord else { return records }
        return records.filter { $0.id != primaryRecord.id }
    }

    private var disabled: Bool { isSubmitting || isSaving }

    private func isLoading(_ selection: ClubReadingSelection, recordID: String?) -> Bool {
        guard isSaving, let lastSelection else { return false }
        return lastSelection.0 == selection && lastSelection.1 == recordID
    }

    var body: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
            if let errorMessage {
                BookclubNotice(text: errorMessage, tone: .error)
            } else if didFail {
                BookclubNotice(text: copy.sharedReadingUpdateFailed, tone: .error)
            }

            if didFail, let lastSelection {
                Button(copy.retryAction) {
                    choose(lastSelection.0, recordID: lastSelection.1)
                }
                .buttonStyle(BookclubButtonStyle(variant: .tonal, size: .md))
                .disabled(disabled)
            }

            if deadlinePassed {
                BookclubNotice(text: copy.sharedReadingDeadlinePassed, tone: .info)
            }

            if let primaryRecord {
                SharedReadingChoiceButton(
                    title: copy.sharedReadingUseExistingReading,
                    detail: copy.sharedReadingUseExistingReadingDetail(
                        primaryRecord.currentPage,
                        primaryRecord.pageCount
                    ),
                    systemImage: "arrow.trianglehead.merge",
                    tone: .existing,
                    isLoading: isLoading(.importExisting, recordID: primaryRecord.id)
                ) {
                    choose(.importExisting, recordID: primaryRecord.id)
                }
                .disabled(disabled)
            }

            if !deadlinePassed {
                SharedReadingChoiceButton(
                    title: copy.sharedReadingStartNew,
                    detail: copy.sharedReadingStartNewDetail,
                    systemImage: "book.closed",
                    tone: .new,
                    isLoading: isLoading(.startNew, recordID: nil)
                ) {
                    choose(.startNew, recordID: nil)
                }
                .disabled(disabled)
            }

            if !otherRecords.isEmpty {
                VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                    Text(copy.sharedReadingOtherCycles)
                        .bookclubText(.labelSm)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)

                    ForEach(otherRecords) { record in
                        Button {
                            choose(.importExisting, recordID: record.id)
                        } label: {
                            Label(
                                copy.sharedReadingImportRecord(
                                    readingStatusLabel(record.status),
                                    formattedDate(record.updatedAt)
                                ),
                                systemImage: "arrow.trianglehead.merge"
                            )
                            .frame(maxWidth: .infinity, alignment: .leading)
                        }
                        .buttonStyle(BookclubButtonStyle(variant: .ghost, size: .md))
                        .disabled(disabled)
                    }
                }
                .padding(.top, BookclubSpace.s1)
            }
        }
    }

    private func choose(_ selection: ClubReadingSelection, recordID: String?) {
        guard !disabled else { return }
        didFail = false
        lastSelection = (selection, recordID)
        isSaving = true
        Task { @MainActor in
            let succeeded = await onSelect(selection, recordID)
            isSaving = false
            if succeeded {
                onSelectionSucceeded?()
            } else {
                didFail = true
            }
        }
    }

    private func readingStatusLabel(_ status: ReadingStatus) -> String {
        switch status {
        case .reading: copy.bookStatusReading
        case .paused: copy.bookStatusPaused
        case .completed: copy.clubReadingFinished
        case .abandoned, .unknown: copy.clubReadingUnavailable
        }
    }

    private func formattedDate(_ value: String) -> String {
        guard let date = APITimestamp.parse(value) else { return value }
        let formatter = DateFormatter()
        formatter.locale = copy.language.locale
        formatter.dateStyle = .medium
        formatter.timeStyle = .short
        return formatter.string(from: date)
    }
}
