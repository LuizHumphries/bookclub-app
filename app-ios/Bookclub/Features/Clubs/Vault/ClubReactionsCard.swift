import SwiftUI

func clubReactionLabelOpacity(reducingTransparency: Bool, highContrast: Bool) -> Double {
    reducingTransparency || highContrast
        ? BookclubClubReactionCardColor.opaqueLabelOpacity
        : BookclubClubReactionCardColor.labelOpacity
}

/// Decorative artwork and a localized label; the containing NavigationLink owns the action.
struct ClubReactionsCard: View {
    let label: String
    var artwork: String = "ClubReactionsCard"
    var artworkWidthToHeight: CGFloat = BookclubClubReactionCardMetric.artworkWidthToHeight
    var artworkFocalY: CGFloat = BookclubClubReactionCardMetric.artworkFocalY

    @Environment(\.colorSchemeContrast) private var colorSchemeContrast
    @Environment(\.accessibilityReduceTransparency) private var reduceTransparency

    private var labelOpacity: Double {
        clubReactionLabelOpacity(
            reducingTransparency: reduceTransparency,
            highContrast: colorSchemeContrast == .increased
        )
    }

    var body: some View {
        ZStack(alignment: .bottomLeading) {
            HStack(spacing: BookclubSpace.micro) {
                Text(label)
                    .bookclubText(.clubReactionAction)
                    .foregroundStyle(BookclubClubReactionCardColor.labelInk)
                    .multilineTextAlignment(.center)
                    .fixedSize(horizontal: false, vertical: true)

                Image(systemName: "chevron.forward")
                    .bookclubIcon(BookclubIcon.sm)
                    .foregroundStyle(BookclubClubReactionCardColor.labelInk)
            }
            .padding(.horizontal, BookclubClubReactionCardMetric.labelHorizontalPadding)
            .frame(minHeight: BookclubClubReactionCardMetric.labelMinimumHeight)
            .background(
                BookclubClubReactionCardColor.labelFill.opacity(labelOpacity),
                in: Capsule()
            )
            .shadow(
                color: BookclubShadow.clubReactionLabel.color,
                radius: BookclubShadow.clubReactionLabel.radius,
                x: 0,
                y: BookclubShadow.clubReactionLabel.y
            )
            .padding(.leading, BookclubClubReactionCardMetric.labelInset)
            .padding(.bottom, BookclubClubReactionCardMetric.labelInset)
        }
        .frame(
            maxWidth: .infinity,
            minHeight: BookclubClubReactionCardMetric.minimumHeight,
            alignment: .bottomLeading
        )
        .background {
            GeometryReader { geometry in
                let size = geometry.size
                let scaledHeight = max(
                    size.width / artworkWidthToHeight,
                    size.height
                )
                let scaledWidth = scaledHeight * artworkWidthToHeight
                let overflow = max(0, scaledHeight - size.height)

                ZStack {
                    BookclubClubReactionCardColor.fallback

                    Image(artwork)
                        .resizable()
                        .frame(width: scaledWidth, height: scaledHeight)
                        .position(
                            x: size.width * BookclubClubReactionCardMetric.artworkFocalX,
                            y: scaledHeight / 2 - overflow * artworkFocalY
                        )
                        .accessibilityHidden(true)

                    BookclubClubReactionCardColor.overlay
                        .opacity(BookclubClubReactionCardColor.veilOpacity)
                        .accessibilityHidden(true)

                    LinearGradient(
                        stops: [
                            .init(
                                color: BookclubClubReactionCardColor.overlay.opacity(
                                    BookclubClubReactionCardColor.fadeStartOpacity
                                ),
                                location: BookclubClubReactionCardMetric.fadeStartLocation
                            ),
                            .init(
                                color: BookclubClubReactionCardColor.overlay.opacity(
                                    BookclubClubReactionCardColor.fadeEndOpacity
                                ),
                                location: BookclubClubReactionCardMetric.fadeEndLocation
                            )
                        ],
                        startPoint: .top,
                        endPoint: .bottom
                    )
                    .accessibilityHidden(true)
                }
                .frame(width: size.width, height: size.height)
            }
            .accessibilityHidden(true)
        }
        .clipShape(RoundedRectangle(cornerRadius: BookclubRadius.card, style: .continuous))
        .shadow(
            color: BookclubShadow.clubReactionCard.color,
            radius: BookclubShadow.clubReactionCard.radius,
            x: 0,
            y: BookclubShadow.clubReactionCard.y
        )
        .accessibilityElement(children: .contain)
    }
}
