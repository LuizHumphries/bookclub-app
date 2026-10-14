import SwiftUI

/// The member-facing sheets of the club detail: the actions for one member, and the
/// safety report that either a member row or the overflow menu can start.
///
/// A member report is queued while the member actions sheet dismisses, because
/// SwiftUI cannot present a second sheet from the first sheet's action callback
/// reliably.
struct ClubMemberSheets: ViewModifier {
    let clubID: String
    let service: ClubService
    let copy: BookclubCopy
    let isClubWritable: Bool
    @Binding var selectedMembership: APIClubMembership?
    @Binding var isShowingSafetyReport: Bool
    @Binding var safetyReportTarget: SafetyReportTarget?
    @Binding var pendingSafetyReportTarget: SafetyReportTarget?
    let canReport: (APIClubMembership) -> Bool
    let onReport: (APIClubMembership) -> Void
    let onMemberChanged: (APIClubMembership, APIClubMembership?) -> Void

    func body(content: Content) -> some View {
        content
            .sheet(isPresented: $isShowingSafetyReport, onDismiss: {
                safetyReportTarget = nil
            }) {
                if let target = safetyReportTarget {
                    SafetyReportSheet(target: target, service: service.contractService)
                }
            }
            .sheet(item: $selectedMembership, onDismiss: {
                guard let target = pendingSafetyReportTarget else { return }
                pendingSafetyReportTarget = nil
                // Give SwiftUI one run-loop turn to finish removing the member sheet
                // before asking it to present the report sheet.
                DispatchQueue.main.async {
                    safetyReportTarget = target
                    isShowingSafetyReport = true
                }
            }) { membership in
                ClubMemberActionsSheet(
                    clubID: clubID,
                    membership: membership,
                    service: service,
                    copy: copy,
                    isClubWritable: isClubWritable,
                    canReport: canReport(membership),
                    onReport: { onReport(membership) },
                    onChanged: { updated in onMemberChanged(membership, updated) }
                )
            }
    }
}

extension View {
    func clubMemberSheets(_ sheets: ClubMemberSheets) -> some View {
        modifier(sheets)
    }
}
