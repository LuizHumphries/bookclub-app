import SwiftUI

/// Avatar, name, email, and whether the address is confirmed. This is the screen's
/// heading, so the name is set in display type and the avatar carries the reader's
/// accent colour rather than one shared pale blue.
struct IdentityHeader: View {
    let user: AuthUser?
    let copy: BookclubCopy

    @Environment(AppSettings.self) private var settings

    var body: some View {
        Group {
            if dynamicTypeSize.isBookclubAccessibilitySize {
                VStack(alignment: .leading, spacing: BookclubSpace.relatedSiblings) {
                    avatar
                    identityDetails
                }
            } else {
                HStack(alignment: .top, spacing: BookclubSpace.relatedSiblings) {
                    avatar
                    identityDetails
                    Spacer(minLength: 0)
                }
            }
        }
    }

    @Environment(\.dynamicTypeSize) private var dynamicTypeSize

    private var avatar: some View {
        BookclubAvatar(
            image: settings.profileImage,
            remoteImage: user?.image?.bookclubImage,
            remoteURL: user?.image?.bookclubImageURL,
            name: user?.displayName ?? "",
            size: BookclubSpace.avatarProfile
        )
    }

    private func emailText(_ email: String) -> some View {
        Text(email)
            .bookclubText(.bodyMd)
            .foregroundStyle(BookclubColor.onSurfaceVariant)
            .lineLimit(1)
    }

    private var identityDetails: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.inlineIconLabel) {
            BookclubIdentityName(
                name: user?.displayName ?? "",
                standardStyle: .headlineLg
            )

            if let email = user?.email, !email.isEmpty, email != user?.displayName {
                // Fits: plain. Too long: one line that dissolves at its end.
                ViewThatFits(in: .horizontal) {
                    emailText(email)
                        .fixedSize(horizontal: true, vertical: false)
                    emailText(email)
                        .frame(maxWidth: .infinity, alignment: .leading)
                        .bookclubTrailingFade(width: BookclubSpace.s3)
                }
            }

            VerificationBadge(isVerified: user?.emailVerified == true, copy: copy)
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }
}
