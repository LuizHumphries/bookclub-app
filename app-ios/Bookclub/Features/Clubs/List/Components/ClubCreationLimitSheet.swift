import SwiftUI

/// A server refusal can race any displayed projection. No local admission is inferred.
struct ClubCreationLimitSheet: View {
    let copy: BookclubCopy
    var limits: AccountCapacityLimits? = nil
    @Environment(\.dismiss) private var dismiss
    var body: some View {
        BookclubPage(flow: .form, backdrop: .none) {
            Text(copy.clubLimitSheetTitle).bookclubText(.headlineMd)
            Text(limits.map { copy.clubLimitSheetBody(maxOpenOwnedClubs: $0.maxOpenOwnedClubs, maxTotalMemberships: $0.maxTotalMemberships) } ?? copy.clubLimitSheetBody)
                .bookclubText(.bodyMd)
            Text(copy.clubLimitSheetTiming).bookclubText(.bodyMd).foregroundStyle(BookclubColor.onSurfaceVariant)
            Button(copy.clubLimitSheetCTA) { dismiss() }
                .buttonStyle(BookclubButtonStyle(variant: .solid, size: .lg))
        }.bookclubSheet([.medium])
    }
}
