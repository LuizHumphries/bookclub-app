import Foundation

/// Which annotation the composer sheet works on: nil creates, otherwise edits its text.
struct NoteComposerTarget: Identifiable {
    let id = UUID()
    let annotation: APIUserBookAnnotation?
    var initialKind: UserBookAnnotationKind = .note
}
