import Foundation
import SwiftUI

struct SharedReadingChooseAction: View {
    let label: String
    let isSubmitting: Bool
    let onChoose: () -> Void

    var body: some View {
        Button(action: onChoose) {
            Label(label, systemImage: "shuffle")
                .frame(maxWidth: .infinity)
        }
        .buttonStyle(BookclubButtonStyle(variant: .solid, size: .lg))
        .disabled(isSubmitting)
    }
}
