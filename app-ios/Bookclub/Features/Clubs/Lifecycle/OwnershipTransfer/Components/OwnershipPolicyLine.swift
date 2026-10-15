import SwiftUI

/// How many clubs the reader owns now, and how many they would own after the transfer.
struct OwnershipPolicyLine: View {
    let policy: OwnershipTransferPolicy
    let copy: BookclubCopy

    var body: some View {
        Text(
            copy.clubTransferPolicy(
                current: policy.openOwnedClubs,
                after: policy.openOwnedClubsAfterTransfer,
                max: policy.maxOpenOwnedClubs
            )
        )
        .bookclubText(.bodyMd)
        .foregroundStyle(BookclubColor.onSurfaceVariant)
    }
}
