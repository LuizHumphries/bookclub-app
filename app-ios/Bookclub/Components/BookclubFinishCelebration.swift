import SwiftUI

/// A small finish moment, kept native so it feels like part of the reading room rather
/// than a detached effect. The card is the result; the short burst simply gives the state
/// change a visible beginning and end.
struct BookclubFinishCelebration: View {
    let copy: BookclubCopy
    let stats: BookclubCompletionStats?
    let onDismiss: () -> Void

    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @State private var isCardVisible = false

    var body: some View {
        ZStack {
            Rectangle()
                .fill(BookclubColor.onSurface.opacity(0.12))
                .ignoresSafeArea()

            BookclubFinishCard(copy: copy, stats: stats, onDismiss: onDismiss)
                .frame(maxWidth: BookclubSpace.completionCardWidth)
                .padding(.horizontal, BookclubSpace.containerMargin)
                .overlay(alignment: .top) {
                    BookclubCompletionBurst()
                        .frame(height: BookclubSpace.s6)
                        .padding(.top, BookclubSpace.s2)
                }
                .scaleEffect(isCardVisible ? 1 : BookclubMotion.pressScale)
                .opacity(isCardVisible ? 1 : 0)
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity)
        .accessibilityElement(children: .contain)
        .accessibilityAddTraits(.isModal)
        .onAppear {
            guard !isCardVisible else { return }

            if reduceMotion {
                isCardVisible = true
            } else {
                withAnimation(BookclubMotion.expressive) {
                    isCardVisible = true
                }
            }
        }
    }
}
