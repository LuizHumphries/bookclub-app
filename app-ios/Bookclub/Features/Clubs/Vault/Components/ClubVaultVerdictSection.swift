import SwiftUI

/// The club's number: a skeleton while the first answer is pending, then the verdict.
/// Android counterpart: `ClubVaultVerdictSection`.
struct ClubVaultVerdictSection: View {
    let isInitialLoad: Bool
    let verdicts: ClubVaultVerdicts
    let copy: BookclubCopy

    var body: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
            BookclubSectionHeader(title: copy.clubVaultVerdictTitle)
            if isInitialLoad {
                ClubVaultVerdictLoading()
                    .bookclubSkeleton(label: copy.clubVaultLoading)
            } else {
                ClubVaultVerdict(verdicts: verdicts, copy: copy)
            }
        }
    }
}
