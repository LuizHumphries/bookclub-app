import Foundation
import SwiftUI

extension PageReactionComposerSheet {
    @ViewBuilder
    var reviewStep: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.s1) {
            Text(copy.reactionsReviewStep).bookclubText(.headlineSm).foregroundStyle(BookclubColor.onSurface)
            reviewSection(title: copy.reactionsAudienceStep, value: audienceSummary, step: .audience)
            reviewSection(
                title: copy.reactionsPagesStep,
                value: parsedStartPage.map(copy.reactionsPage) ?? copy.reactionsPagesStep,
                step: .pages
            )
            if let content {
                reviewContentSection(content)
            }
        }
    }

    private func reviewSection(title: String, value: String, step: Step) -> some View {
        HStack(alignment: .center, spacing: BookclubSpace.stackSm) {
            VStack(alignment: .leading, spacing: BookclubSpace.micro) {
                Text(title).bookclubText(.labelBold).foregroundStyle(BookclubColor.onSurfaceVariant)
                Text(value).bookclubText(.bodyMd).foregroundStyle(BookclubColor.onSurface)
            }
            .frame(maxWidth: .infinity, alignment: .leading)
            Button(copy.reactionsEdit) { self.step = step }
                .buttonStyle(BookclubButtonStyle(variant: .text, size: .sm, fullWidth: false))
                .accessibilityLabel("\(copy.reactionsEdit) \(title)")
        }
        .padding(BookclubSpace.s2)
        .background(BookclubColor.surfaceContainer)
        .clipShape(RoundedRectangle(cornerRadius: BookclubRadius.sm, style: .continuous))
    }

    private func reviewContentSection(_ content: PageReactionContent) -> some View {
        VStack(alignment: .leading, spacing: BookclubSpace.s1) {
            HStack(alignment: .center, spacing: BookclubSpace.stackSm) {
                Text(copy.reactionsComposeStep)
                    .bookclubText(.labelBold)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                    .frame(maxWidth: .infinity, alignment: .leading)
                Button(copy.reactionsEdit) { step = .compose }
                    .buttonStyle(BookclubButtonStyle(variant: .text, size: .sm, fullWidth: false))
                    .accessibilityLabel("\(copy.reactionsEdit) \(copy.reactionsComposeStep)")
            }
            contentSummary(content)
        }
        .padding(BookclubSpace.s2)
        .background(BookclubColor.surfaceContainer)
        .clipShape(RoundedRectangle(cornerRadius: BookclubRadius.sm, style: .continuous))
    }

    private func contentAccessibilitySummary(_ content: PageReactionContent) -> String {
        switch content {
        case .text(let value), .emoji(let value): return value
        case .image(_, let altText, let caption), .gif(_, let altText, let caption):
            return caption.map { "\($0) — \(altText)" } ?? altText
        }
    }

    private var audienceSummary: String {
        switch audience {
        case .onlyYou: copy.reactionsAudienceOnlyYou
        case .everyone: copy.reactionsAudienceEveryone
        case .personalized:
            selectedClubNames.isEmpty
                ? copy.reactionsAudiencePersonalized
                : "\(copy.reactionsAudiencePersonalized): \(selectedClubNames)"
        }
    }

    @ViewBuilder
    private func contentSummary(_ content: PageReactionContent) -> some View {
        switch content {
        case let .text(value): Text(value).bookclubText(.bodyLg).foregroundStyle(BookclubColor.onSurface)
        case let .emoji(value): Text(value).font(.system(size: BookclubIcon.lg))
        case let .image(_, altText, caption), let .gif(_, altText, caption):
            VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                if let mediaData {
                    PageReactionMediaView(
                        data: mediaData,
                        animated: mediaKind == .gif && !reduceMotion
                    )
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .frame(maxHeight: BookclubSpace.s6 * 5)
                    .clipShape(RoundedRectangle(cornerRadius: BookclubRadius.sm, style: .continuous))
                    .accessibilityLabel(altText)
                }
                if let caption, !caption.isEmpty {
                    Text(caption)
                        .bookclubText(.bodyMd)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)
                }
                Text(copy.reactionsMediaAltText)
                    .bookclubText(.labelSm)
                    .fontWeight(.semibold)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                Text(altText)
                    .bookclubText(.labelSm)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
            }
        }
    }
}
