import SwiftUI

/// Pushes the book detail screen inside the picker's navigation stack.
struct ClubBookPickerDetailDestination: ViewModifier {
    @Binding var detailItem: BookSearchItem?
    let model: SearchViewModel

    func body(content: Content) -> some View {
        content.navigationDestination(isPresented: Binding(
            get: { detailItem != nil },
            set: { if !$0 { detailItem = nil } }
        )) {
            if let detailItem {
                BookSearchDetailView(item: detailItem, model: model, showsAddAction: false)
            }
        }
    }
}

/// Past-read setup sheet raised when a past read is picked.
struct ClubBookPickerSheets: ViewModifier {
    let clubID: String
    let service: ClubService
    let copy: BookclubCopy
    @Binding var pastReadSetupItem: BookSearchItem?
    @Binding var errorMessage: String?
    let onSubmitPastRead: (BookSearchItem, String, [String], PartialDate?) async -> Bool

    func body(content: Content) -> some View {
        content.sheet(item: $pastReadSetupItem) { item in
            PastReadSetupSheet(
                clubID: clubID,
                item: item,
                service: service,
                copy: copy,
                submissionErrorMessage: $errorMessage,
                onSubmit: { memberCompletion, notReadMembershipIDs, readOn in
                    await onSubmitPastRead(item, memberCompletion, notReadMembershipIDs, readOn)
                }
            )
        }
    }
}
