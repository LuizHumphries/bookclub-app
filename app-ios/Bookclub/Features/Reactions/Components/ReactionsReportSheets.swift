import SwiftUI

/// Safety report sheets for a shared note and a page reaction. A nil target means
/// the sheet has nothing to report and presents empty, as before.
struct ReactionsReportSheets: ViewModifier {
    @Binding var isShowingNoteReport: Bool
    @Binding var isShowingPageReactionReport: Bool
    let noteTarget: SafetyReportTarget?
    let pageReactionTarget: SafetyReportTarget?
    let service: ClubContractService

    func body(content: Content) -> some View {
        content
            .sheet(isPresented: $isShowingNoteReport) {
                if let noteTarget {
                    SafetyReportSheet(target: noteTarget, service: service)
                }
            }
            .sheet(isPresented: $isShowingPageReactionReport) {
                if let pageReactionTarget {
                    SafetyReportSheet(target: pageReactionTarget, service: service)
                }
            }
    }
}
