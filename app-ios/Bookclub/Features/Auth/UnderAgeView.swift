import SwiftUI

/// Calm dead end for sign-ups under the minimum age. Nothing the person entered is kept;
/// the only way forward is back to the start.
struct UnderAgeView: View {
    let onBackToStart: () -> Void

    @Environment(AppSettings.self) private var settings

    private var copy: BookclubCopy {
        BookclubCopy(language: settings.language)
    }

    var body: some View {
        BookclubPage(
            flow: .form,
            backdrop: .none,
            decoration: .authPattern,
            topPadding: BookclubSpace.s2
        ) {
            BookclubAuthHeader(title: copy.ageUnderTitle, subtitle: copy.ageUnderBody)

            Button(action: onBackToStart) {
                Text(copy.ageUnderAction)
            }
            .buttonStyle(BookclubButtonStyle(variant: .solid, size: .lg))
            .accessibilityIdentifier("auth.under-age.back")
        }
        .accessibilityIdentifier("auth.under-age")
        .navigationBarBackButtonHidden(true)
        .navigationBarTitleDisplayMode(.inline)
    }
}
