import SwiftUI

/// The full review text, with an Edit shortcut and Done.
struct PersonalBookReviewSheet: View {
    let title: String
    let text: String?
    let editLabel: String
    let doneLabel: String
    let onEdit: () -> Void
    let onDone: () -> Void

    var body: some View {
        NavigationStack {
            ScrollView {
                if let text {
                    Text(text)
                        .bookclubText(.bodyMdStrong)
                        .foregroundStyle(BookclubColor.onSurface)
                        .frame(maxWidth: .infinity, alignment: .leading)
                        .padding(BookclubSpace.containerMargin)
                }
            }
            .background { BookclubNookArtBackground() }
            .navigationTitle(title)
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .topBarLeading) {
                    Button(editLabel, action: onEdit)
                        .accessibilityIdentifier("review.sheet.edit")
                }
                ToolbarItem(placement: .confirmationAction) {
                    Button(doneLabel, action: onDone)
                }
            }
        }
        .bookclubSheet([.medium, .large])
    }
}
