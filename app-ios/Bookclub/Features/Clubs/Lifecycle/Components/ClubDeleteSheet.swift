import Foundation
import Observation
import PhotosUI
import SwiftUI
import UIKit

struct ClubDeleteSheet: View {
    let clubID: String
    let clubName: String
    let service: ClubService
    let copy: BookclubCopy
    let canDelete: Bool
    let onDeleted: () -> Void

    @Environment(\.dismiss) private var dismiss
    @State private var isDeleting = false
    @State private var errorMessage: String?

    var body: some View {
        BookclubPage(flow: .form, backdrop: .none, topPadding: BookclubSpace.s2) {
            VStack(alignment: .leading, spacing: BookclubSpace.stackMd) {
                Text(copy.clubDeleteTitle)
                    .bookclubText(.headlineMd)
                    .foregroundStyle(BookclubColor.onSurface)

                Text(clubName)
                    .bookclubText(.bodyLg)
                    .foregroundStyle(BookclubColor.onSurface)

                Text(copy.clubDeleteBody)
                    .bookclubText(.bodyMd)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)

                if let errorMessage {
                    BookclubNotice(text: errorMessage, isError: true)
                }

                Button {
                    Task { await deleteClub() }
                } label: {
                    Text(copy.clubDeleteAction)
                }
                .buttonStyle(BookclubButtonStyle(variant: .danger, size: .lg, isLoading: isDeleting))
                .disabled(isDeleting || !canDelete)

                Button(copy.cancelAction) { dismiss() }
                    .buttonStyle(BookclubButtonStyle(variant: .text, size: .md))
            }
            .frame(maxWidth: .infinity, alignment: .leading)
        }
        .bookclubSheet([.medium])
    }

    private func deleteClub() async {
        guard canDelete else { return }
        isDeleting = true
        errorMessage = nil
        defer { isDeleting = false }

        do {
            try await service.deleteClub(id: clubID)
            dismiss()
            onDeleted()
        } catch is CancellationError {
            return
        } catch {
            errorMessage = localizedAPIErrorMessage(for: error, copy: copy, fallback: copy.clubDeleteFailed)
        }
    }
}
