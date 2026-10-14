import Foundation
import SwiftUI

struct SharedReadingCompletionCelebration: View {
    let completion: SharedReadingCompletion
    let copy: BookclubCopy
    let onDismiss: () -> Void

    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @State private var isCardVisible = false

    var body: some View {
        ZStack {
            Rectangle()
                .fill(BookclubColor.onSurface.opacity(0.12))
                .ignoresSafeArea()

            SharedReadingCompletionCard(
                completion: completion,
                copy: copy,
                onDismiss: onDismiss
            )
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
