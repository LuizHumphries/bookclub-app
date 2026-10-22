import SwiftUI

/// Public legal destinations are deliberately rendered as actions so a missing or
/// rejected build value can explain itself instead of opening an invented URL.
struct LegalAccessLinks: View {
    let legalAccess: LegalAccessConfiguration
    let copy: BookclubCopy
    var introductoryText: String?
    var centered = false
    var showsSupport = false
    var showsTerms = true

    @Environment(\.openURL) private var openURL
    @State private var feedback: String?

    var body: some View {
        VStack(alignment: centered ? .center : .leading, spacing: BookclubSpace.tightGap) {
            if let introductoryText {
                Text(introductoryText)
                    .bookclubText(.labelSm)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                    .fixedSize(horizontal: false, vertical: true)
            }

            ViewThatFits(in: .horizontal) {
                HStack(spacing: BookclubSpace.relatedSiblings) {
                    legalButton(copy.privacyPolicy, url: legalAccess.privacyPolicyURL(for: copy.language))
                    if showsTerms {
                        legalButton(copy.termsAndCommunityStandards, url: legalAccess.termsURL(for: copy.language))
                    }
                    if showsSupport {
                        legalButton(copy.support, url: legalAccess.supportURL, unavailableMessage: copy.supportUnavailable)
                    }
                }

                VStack(alignment: centered ? .center : .leading, spacing: BookclubSpace.tightGap) {
                    legalButton(copy.privacyPolicy, url: legalAccess.privacyPolicyURL(for: copy.language))
                    if showsTerms {
                        legalButton(copy.termsAndCommunityStandards, url: legalAccess.termsURL(for: copy.language))
                    }
                    if showsSupport {
                        legalButton(copy.support, url: legalAccess.supportURL, unavailableMessage: copy.supportUnavailable)
                    }
                }
            }

            if let feedback {
                Text(feedback)
                    .bookclubText(.labelSm)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                    .fixedSize(horizontal: false, vertical: true)
            }
        }
        .frame(maxWidth: .infinity, alignment: centered ? .center : .leading)
    }

    @ViewBuilder
    private func legalButton(_ title: String, url: URL?, unavailableMessage: String? = nil) -> some View {
        Button(title) {
            guard let url else {
                feedback = unavailableMessage ?? copy.legalLinkUnavailable
                return
            }
            openURL(url) { accepted in
                feedback = accepted ? nil : copy.legalLinkOpenFailed
            }
        }
        .buttonStyle(.plain)
        .bookclubText(.labelSm)
        .multilineTextAlignment(centered ? .center : .leading)
        .fontWeight(.bold)
        .foregroundStyle(BookclubColor.primary)
        .frame(minHeight: BookclubSpace.tapTarget, alignment: .leading)
        .accessibilityAddTraits(.isLink)
    }
}
