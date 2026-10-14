import Foundation
import SwiftUI

/// Presents the completion celebration above the page and animates its appearance.
struct SharedReadingCompletionOverlay: ViewModifier {
    @Binding var completion: SharedReadingCompletion?
    let copy: BookclubCopy
    let reduceMotion: Bool

    func body(content: Content) -> some View {
        content
            .overlay {
                if let completion {
                    SharedReadingCompletionCelebration(
                        completion: completion,
                        copy: copy,
                        onDismiss: {
                            withAnimation(reduceMotion ? nil : BookclubMotion.standard) {
                                self.completion = nil
                            }
                        }
                    )
                    .transition(.opacity)
                }
            }
            .animation(
                reduceMotion ? nil : BookclubMotion.standard,
                value: completion != nil
            )
    }
}
