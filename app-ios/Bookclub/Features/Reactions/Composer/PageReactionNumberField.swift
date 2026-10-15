import Foundation
import SwiftUI

struct PageReactionNumberField: View {
    let label: String
    let accent: BookclubAccent
    let prominent: Bool
    @Binding var text: String
    @FocusState private var isFocused: Bool

    var body: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.s1) {
            HStack(alignment: .center, spacing: BookclubSpace.micro) {
                Image(systemName: prominent ? "book.closed.fill" : "book.closed")
                    .bookclubIcon(BookclubIcon.sm)
                    .foregroundStyle(accent.ink)
                Text(label)
                    .bookclubText(.labelBold)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
            }
            TextField("", text: $text)
            .bookclubText(prominent ? .displayLg : .headlineLg)
            .foregroundStyle(BookclubColor.onSurface)
            .keyboardType(.numberPad)
            .textContentType(.none)
            .focused($isFocused)
            .onAppear {
                if text.isEmpty { text = "1" }
                isFocused = true
            }
            .accessibilityLabel(label)
            .accessibilityIdentifier("reactions.page")
            .multilineTextAlignment(.leading)
            .frame(maxWidth: .infinity, minHeight: prominent ? BookclubSpace.s6 * 2 : BookclubSpace.s6 + BookclubSpace.s2, alignment: .leading)
            .padding(.horizontal, BookclubSpace.s2)
            .submitLabel(.next)
        }
        .padding(BookclubSpace.s2)
        .background(accent.fill)
        .clipShape(RoundedRectangle(cornerRadius: BookclubRadius.card, style: .continuous))
        .bookclubShadow(BookclubShadow.clubReactionCard)
    }
}
