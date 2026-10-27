import SwiftUI

/// The delete confirmation and the rules explainer, over the settings sheet.
struct ClubSettingsSheets: ViewModifier {
    let club: APIClub
    let service: ClubService
    let copy: BookclubCopy
    let canDelete: Bool
    @Binding var isShowingDelete: Bool
    @Binding var isShowingRulesInfo: Bool
    let onDeleted: () -> Void

    func body(content: Content) -> some View {
        content
            .sheet(isPresented: $isShowingDelete) {
                ClubDeleteSheet(
                    clubID: club.id,
                    clubName: club.visibleName(restrictedFallback: copy.clubRestrictedFallback),
                    service: service,
                    copy: copy,
                    canDelete: canDelete,
                    onDeleted: onDeleted
                )
            }
            .sheet(isPresented: $isShowingRulesInfo) {
                ClubRulesInfoSheet(copy: copy)
            }
    }
}
