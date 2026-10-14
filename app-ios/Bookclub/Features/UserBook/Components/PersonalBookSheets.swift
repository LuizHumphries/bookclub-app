import SwiftUI

/// Every sheet the book screen can present, in their original order: page editor, audience
/// editor (only while the all-notes sheet is not up; that sheet presents its own), all
/// notes, full review and the note composer. Each body is a slot.
struct PersonalBookSheets<Page: View, Audience: View, AllNotes: View, Review: View, Composer: View>: ViewModifier {
    @Binding var isEditingPage: Bool
    @Binding var isShowingAudiencePicker: Bool
    @Binding var isShowingAllNotes: Bool
    @Binding var isShowingReview: Bool
    @Binding var composerTarget: NoteComposerTarget?
    @ViewBuilder let page: () -> Page
    @ViewBuilder let audience: () -> Audience
    @ViewBuilder let allNotes: () -> AllNotes
    @ViewBuilder let review: () -> Review
    @ViewBuilder let composer: (NoteComposerTarget) -> Composer

    func body(content: Content) -> some View {
        content
            .sheet(isPresented: $isEditingPage) {
                page()
            }
            .sheet(isPresented: Binding(
                get: { isShowingAudiencePicker && !isShowingAllNotes },
                set: { isShowingAudiencePicker = $0 }
            )) {
                audience()
            }
            .sheet(isPresented: $isShowingAllNotes) {
                allNotes()
            }
            .sheet(isPresented: $isShowingReview) {
                review()
            }
            .sheet(item: $composerTarget) { target in
                composer(target)
            }
    }
}
