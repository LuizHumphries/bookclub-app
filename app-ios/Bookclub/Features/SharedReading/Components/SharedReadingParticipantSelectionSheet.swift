import SwiftUI
import UIKit

struct SharedReadingParticipantSelectionSheet: View {
    let book: APIClubBook?
    let records: [APIReadingRecord]
    let preferredRecordID: String?
    let deadlinePassed: Bool
    let isSubmitting: Bool
    let errorMessage: String?
    let onSelect: (ClubReadingSelection, String?) async -> Bool
    let onSelectionSucceeded: (() -> Void)?

    @Environment(AppSettings.self) private var settings
    @Environment(\.dismiss) private var dismiss

    private var copy: BookclubCopy { BookclubCopy(language: settings.language) }

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: BookclubSpace.stackMd) {
                    if let book {
                        HStack(alignment: .top, spacing: BookclubSpace.gutter) {
                            BookclubCover(title: book.book.title, url: book.book.coverURL, size: .md)
                            VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                                Text(book.book.title)
                                    .bookclubText(.headlineMd)
                                    .foregroundStyle(BookclubColor.onSurface)
                                Text(book.book.authorLine)
                                    .bookclubText(.bodyMd)
                                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                            }
                            .frame(maxWidth: .infinity, alignment: .leading)
                        }
                    }

                    VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                        Text(copy.sharedReadingParticipantTitle)
                            .bookclubText(.headlineMd)
                            .foregroundStyle(BookclubColor.onSurface)
                            .accessibilityAddTraits(.isHeader)
                        Text(copy.sharedReadingParticipantBody)
                            .bookclubText(.bodyMd)
                            .foregroundStyle(BookclubColor.onSurfaceVariant)
                    }

                    SharedReadingParticipantSelectionOptions(
                        records: records,
                        preferredRecordID: preferredRecordID,
                        deadlinePassed: deadlinePassed,
                        isSubmitting: isSubmitting,
                        errorMessage: errorMessage,
                        copy: copy,
                        onSelect: onSelect,
                        onSelectionSucceeded: {
                            onSelectionSucceeded?()
                            dismiss()
                        }
                    )
                }
                .padding(BookclubSpace.containerMargin)
            }
            .background(BookclubColor.surface)
            .navigationTitle("")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button(copy.closeAction, systemImage: "xmark") {
                        dismiss()
                    }
                    .labelStyle(.iconOnly)
                    .disabled(isSubmitting)
                }
            }
        }
        .bookclubSheet([.large])
        .interactiveDismissDisabled(isSubmitting)
    }
}
