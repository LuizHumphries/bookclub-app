import Foundation
import Observation
import PhotosUI
import SwiftUI
import UIKit

struct SharedReadingPollSetupSheet: View {
    let books: [APIClubBook]
    let isSubmitting: Bool
    let onConfirm: ([String]) async -> Bool

    @State private var didFail = false
    @State private var isSaving = false
    @Environment(AppSettings.self) private var settings
    @Environment(\.dismiss) private var dismiss

    private var copy: BookclubCopy { BookclubCopy(language: settings.language) }
    private var candidates: [APIClubBook] { SharedReadingPollSelection.candidates(from: books) }

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: BookclubSpace.stackMd) {
                    VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                        Text(copy.sharedReadingPollSetupTitle)
                            .bookclubText(.headlineLg)
                            .foregroundStyle(BookclubColor.onSurface)
                            .accessibilityAddTraits(.isHeader)
                        Text(copy.sharedReadingPollSetupBody)
                            .bookclubText(.bodyMd)
                            .foregroundStyle(BookclubColor.onSurfaceVariant)
                    }
                    if didFail {
                        BookclubNotice(text: copy.sharedReadingPollCreateFailed, tone: .error)
                    }
                    if candidates.count < 2 {
                        BookclubNotice(text: copy.sharedReadingPollNeedsBooks, tone: .info)
                    }
                    VStack(spacing: BookclubSpace.stackSm) {
                        ForEach(candidates) { book in
                            SharedReadingBookOption(book: book)
                        }
                    }
                }
                .padding(BookclubSpace.containerMargin)
            }
            .background(BookclubColor.surface)
            .safeAreaInset(edge: .bottom) {
                Button(copy.sharedReadingPollOpenAction) { confirm() }
                    .buttonStyle(BookclubButtonStyle(isLoading: isSaving || isSubmitting))
                    .disabled(candidates.count < 2 || isSaving || isSubmitting)
                    .padding(BookclubSpace.containerMargin)
                    .background(BookclubColor.surface)
            }
            .navigationTitle("")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button(copy.closeAction, systemImage: "xmark") { dismiss() }
                        .labelStyle(.iconOnly)
                        .disabled(isSaving || isSubmitting)
                }
            }
        }
        .bookclubSheet([.large])
        .interactiveDismissDisabled(isSaving || isSubmitting)
    }

    private func confirm() {
        let selection = candidates.map(\.id)
        guard (2...4).contains(selection.count), !isSubmitting, !isSaving else { return }
        isSaving = true
        didFail = false
        Task {
            let succeeded = await onConfirm(selection)
            isSaving = false
            if succeeded { dismiss() } else { didFail = true }
        }
    }
}
