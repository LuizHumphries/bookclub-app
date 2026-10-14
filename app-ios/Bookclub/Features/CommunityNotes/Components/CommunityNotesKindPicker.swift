import SwiftUI

/// Notes / Reviews segmented switch shared by the inline preview and the full sheet.
struct CommunityNotesKindPicker: View {
    @Binding var tab: UserBookAnnotationKind
    let copy: BookclubCopy

    var body: some View {
        Picker(copy.communityNotesTitle, selection: $tab) {
            Text(copy.bookTabNotes).tag(UserBookAnnotationKind.note)
            Text(copy.bookTabReviews).tag(UserBookAnnotationKind.review)
        }
        .pickerStyle(.segmented)
        .accessibilityIdentifier("community-notes.tab")
    }
}
