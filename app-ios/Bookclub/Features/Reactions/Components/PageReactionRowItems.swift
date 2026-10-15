import SwiftUI

/// Page reaction rows of one expanded section.
struct PageReactionRowItems: View {
    let reactions: [APIPageReaction]
    let scope: ReactionsScope
    let copy: BookclubCopy
    let viewerMembershipID: String?
    let viewerName: String?
    let viewerImage: String?
    let canMutateViewer: Bool
    let canMutatePageReaction: Bool
    let loadMedia: ((APIPageReaction) async throws -> Data)?
    let onDelete: (APIPageReaction) -> Void
    let onAudience: (APIPageReaction) -> Void
    let onHide: (APIPageReaction) -> Void
    let onReport: (APIPageReaction) -> Void

    var body: some View {
        ForEach(reactions, id: \.reactionId) { reaction in
            let isViewer = scope == .club &&
                viewerMembershipID != nil &&
                reaction.author?.membershipId == viewerMembershipID
            PageReactionRowView(
                reaction: reaction,
                copy: copy,
                scope: scope,
                isViewer: isViewer,
                viewerName: viewerName,
                viewerImage: viewerImage,
                canMutateViewer: scope == .yours ? canMutateViewer : canMutatePageReaction,
                loadMedia: loadMedia,
                onDelete: { onDelete(reaction) },
                onAudience: scope == .yours && canMutateViewer ? { onAudience(reaction) } : nil,
                onHide: scope == .club && isViewer ? { onHide(reaction) } : nil,
                onReport: scope == .club &&
                    viewerMembershipID != nil &&
                    reaction.author?.membershipId != nil &&
                    !reaction.profileRestricted &&
                    !reaction.contentRestricted &&
                    reaction.content != nil &&
                    !isViewer ? { onReport(reaction) } : nil
            )
        }
    }
}
