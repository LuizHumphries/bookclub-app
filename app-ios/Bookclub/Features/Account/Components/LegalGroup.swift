import SwiftUI

struct LegalGroup: View {
    let copy: BookclubCopy
    let legalAccess: LegalAccessConfiguration

    @Environment(\.openURL) private var openURL
    @State private var feedback: String?

    var body: some View {
        BookclubSettingsGroup(title: copy.accountSectionLegal) {
            legalRow(copy.privacyPolicy, url: legalAccess.privacyPolicyURL(for: copy.language))
            BookclubRowDivider()
            legalRow(copy.termsAndCommunityStandards, url: legalAccess.termsURL(for: copy.language))
            BookclubRowDivider()
            legalRow(copy.support, url: legalAccess.supportURL)

            if let feedback {
                BookclubNotice(text: feedback, isError: true)
                    .padding(.horizontal, BookclubSpace.cardPadding)
                    .padding(.bottom, BookclubSpace.stackSm)
            }
        }
    }

    private func legalRow(_ title: String, url: URL?) -> some View {
        BookclubSettingsRow(
            title: title,
            role: .action,
            action: {
                guard let url else {
                    feedback = title == copy.support ? copy.supportUnavailable : copy.legalLinkUnavailable
                    return
                }
                openURL(url) { accepted in
                    feedback = accepted ? nil : copy.legalLinkOpenFailed
                }
            }
        )
        .accessibilityAddTraits(.isLink)
    }
}
