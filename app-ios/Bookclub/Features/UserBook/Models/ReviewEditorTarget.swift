import Foundation

/// Which Review the editor sheet works on: nil creates, otherwise edits the existing one.
struct ReviewEditorTarget: Identifiable {
    let id = UUID()
    let annotation: APIUserBookAnnotation?
}
