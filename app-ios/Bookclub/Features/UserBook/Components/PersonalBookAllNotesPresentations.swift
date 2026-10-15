import SwiftUI

/// What the all-notes sheet presents from inside its navigation stack: the audience editor
/// and the delete-note dialog, each only while that sheet is up.
struct PersonalBookAllNotesPresentations: ViewModifier {
    let copy: BookclubCopy
    @Bindable var model: UserBookModel

    func body(content: Content) -> some View {
        content
            .sheet(isPresented: Binding(
                get: { model.isShowingAudiencePicker && model.isShowingAllNotes },
                set: { model.isShowingAudiencePicker = $0 }
            )) {
                UserBookNoteAudienceEditor(copy: copy, model: model)
                    .bookclubSheet([.medium, .large])
            }
            .modifier(PersonalBookDeleteNoteDialog(copy: copy, model: model, inAllNotes: true))
    }
}
