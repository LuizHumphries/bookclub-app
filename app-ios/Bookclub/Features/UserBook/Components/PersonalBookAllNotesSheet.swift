import SwiftUI

/// Every note, uncapped, with a Write shortcut and Done. `presentations` is applied inside
/// the navigation stack so the audience editor and the delete dialog present from the same
/// place they always have; the rows are a slot.
struct PersonalBookAllNotesSheet<Rows: View, Presentations: ViewModifier>: View {
    let title: String
    let writeLabel: String
    let doneLabel: String
    let hasEntry: Bool
    let onWrite: () -> Void
    let onDone: () -> Void
    let presentations: Presentations
    @ViewBuilder let rows: () -> Rows

    var body: some View {
        NavigationStack {
            ScrollView {
                if hasEntry {
                    VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                        rows()
                    }
                    .padding(BookclubSpace.containerMargin)
                }
            }
            .background { BookclubNookArtBackground() }
            .navigationTitle(title)
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .topBarLeading) {
                    Button(writeLabel, action: onWrite)
                        .accessibilityIdentifier("notes.write")
                }
                ToolbarItem(placement: .confirmationAction) {
                    Button(doneLabel, action: onDone)
                }
            }
            .modifier(presentations)
        }
        .bookclubSheet([.large])
    }
}
