import SwiftUI

/// One line of copy joining the arrival: it lifts into place and fades up, nothing else.
struct EntranceRise: ViewModifier {
    let shown: Bool
    let animation: Animation?

    func body(content: Content) -> some View {
        content
            .opacity(shown ? 1 : 0)
            .offset(y: shown ? 0 : BookclubChangelogMetric.entranceCopyRise)
            .animation(animation, value: shown)
    }
}
