import SwiftUI
struct RetrospectivaShareSection: View {
    let snapshot: RetrospectivaSnapshot
    let includeIdentity: Bool
    let identity: String?
    let isRendering: Bool
    let shareFailed: Bool
    let copy: BookclubCopy
    let onIncludeIdentityChange: (Bool) -> Void
    let onShare: () -> Void
    var body: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackMd) {
            RetrospectivaShareCard(snapshot: snapshot, identity: includeIdentity ? identity : nil, copy: copy)
                .accessibilityIdentifier("retrospectiva.share.preview")
            if let identity, !identity.isEmpty {
                Toggle(copy.retrospectivaShareIncludeIdentity, isOn: Binding(get: { includeIdentity }, set: { onIncludeIdentityChange($0) }))
                    .accessibilityIdentifier("retrospectiva.share.include-identity")
            }
            if shareFailed { BookclubNotice(text: copy.retrospectivaShareFailed, isError: true) }
            Button(copy.retrospectivaShareAction, action: onShare)
                .buttonStyle(BookclubButtonStyle(variant: .solid, size: .md, isLoading: isRendering))
                .disabled(isRendering).accessibilityIdentifier("retrospectiva.share.action")
        }
    }
}
