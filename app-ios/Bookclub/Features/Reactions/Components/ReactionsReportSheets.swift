import SwiftUI

/// Safety report sheets for a shared note and a page reaction. A nil target means
/// the sheet has nothing to report and presents empty, as before.
struct ReactionsReportSheets: ViewModifier {
    @Bindable var model: ReactionsModel

    func body(content: Content) -> some View {
        content
            .sheet(isPresented: $model.isShowingReport) {
                if let target = model.noteReportTarget {
                    SafetyReportSheet(target: target, service: model.service.contractService)
                }
            }
            .sheet(isPresented: $model.isShowingPageReactionReport) {
                if let target = model.pageReactionReportTarget {
                    SafetyReportSheet(target: target, service: model.service.contractService)
                }
            }
    }
}
