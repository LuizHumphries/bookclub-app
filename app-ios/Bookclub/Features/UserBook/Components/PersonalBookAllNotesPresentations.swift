import SwiftUI

/// What the all-notes sheet presents from inside its navigation stack: the audience editor
/// and the delete-note dialog, each only while that sheet is up.
struct PersonalBookAllNotesPresentations<Audience: View>: ViewModifier {
    @Binding var isShowingAudience: Bool
    @ViewBuilder let audience: () -> Audience
    let deleteDialog: PersonalBookDeleteNoteDialog

    func body(content: Content) -> some View {
        content
            .sheet(isPresented: $isShowingAudience) {
                audience()
            }
            .modifier(deleteDialog)
    }
}
