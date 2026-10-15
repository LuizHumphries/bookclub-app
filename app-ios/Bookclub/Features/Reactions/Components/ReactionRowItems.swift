import SwiftUI

/// Legacy annotation reaction rows of one expanded section.
struct ReactionRowItems: View {
    let rows: [ReactionProjection]
    let scope: ReactionsScope
    let copy: BookclubCopy
    let canMutateViewer: Bool
    let viewerName: String?
    let viewerImage: String?
    let onAudience: (ReactionProjection) -> Void
    let onDelete: (ReactionProjection) -> Void
    let onHide: (ReactionProjection) -> Void
    let onReport: (ReactionProjection) -> Void

    var body: some View {
        ForEach(rows) { row in
            ReactionRow(
                row: row,
                scope: scope,
                copy: copy,
                onAudience: { onAudience(row) },
                onDelete: { onDelete(row) },
                onHide: { onHide(row) },
                onReport: { onReport(row) },
                canMutateViewer: canMutateViewer,
                viewerName: viewerName,
                viewerImage: viewerImage
            )
        }
    }
}
