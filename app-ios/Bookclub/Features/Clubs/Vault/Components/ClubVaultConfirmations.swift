import SwiftUI

/// The two confirmations behind the manage menu: finish the reading, extend its grace.
struct ClubVaultConfirmations: ViewModifier {
    let copy: BookclubCopy
    @Binding var isShowingFinish: Bool
    @Binding var isShowingGrace: Bool
    let onFinish: () -> Void
    let onExtendGrace: () -> Void

    func body(content: Content) -> some View {
        content
            .confirmationDialog(
                copy.clubBookFinishConfirm,
                isPresented: $isShowingFinish,
                titleVisibility: .visible
            ) {
                Button(copy.clubBookFinishConfirm, role: .destructive) {
                    onFinish()
                }
            } message: {
                Text(copy.clubBookFinishBody)
            }
            .confirmationDialog(
                copy.clubBookGraceAction,
                isPresented: $isShowingGrace,
                titleVisibility: .visible
            ) {
                Button(copy.clubBookGraceAction) {
                    onExtendGrace()
                }
            } message: {
                Text(copy.clubBookGraceBody)
            }
    }
}
