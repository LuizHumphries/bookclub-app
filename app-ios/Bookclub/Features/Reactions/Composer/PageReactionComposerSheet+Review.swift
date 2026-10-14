import Foundation
import SwiftUI

extension PageReactionComposerSheet {
    var reviewStep: some View {
        PageReactionComposerReviewStep(
            copy: copy,
            audienceSummary: audienceSummary,
            pageSummary: parsedStartPage.map(copy.reactionsPage) ?? copy.reactionsPagesStep,
            content: content,
            mediaData: mediaData,
            isAnimatedMedia: isAnimatedMedia,
            onEdit: { step = $0 }
        )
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
}
