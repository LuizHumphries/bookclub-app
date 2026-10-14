import SwiftUI

/// "Novo por aqui? Criar conta" — one sentence with the second half tappable, sitting
/// against the leading edge like everything else on the screen.
struct AccountFooterLink: View {
    let prompt: String
    let action: String
    let onTap: () -> Void

    var body: some View {
        HStack(spacing: BookclubSpace.inlineIconLabel) {
            Text(prompt)
                .foregroundStyle(BookclubColor.onSurfaceVariant)

            Button(action, action: onTap)
                .buttonStyle(.plain)
                .foregroundStyle(BookclubColor.primary)
                .fontWeight(.bold)
        }
        .bookclubText(.labelBold)
        .fontWeight(.regular)
    }
}
