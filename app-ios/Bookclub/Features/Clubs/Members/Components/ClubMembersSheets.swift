import SwiftUI

/// Member actions sheet plus the safety-report sheet it can hand off to.
/// The report is presented after the actions sheet dismisses so the two never overlap.
struct ClubMembersSheets: ViewModifier {
    let clubID: String
    let service: ClubService
    let copy: BookclubCopy
    let isClubWritable: Bool
    let canReport: (APIClubMembership) -> Bool
    @Binding var selectedMembership: APIClubMembership?
    @Binding var pendingSafetyReportTarget: SafetyReportTarget?
    @Binding var safetyReportTarget: SafetyReportTarget?
    @Binding var isShowingSafetyReport: Bool
    let onMemberChanged: (APIClubMembership, APIClubMembership?) -> Void

    func body(content: Content) -> some View {
        content
            .sheet(item: $selectedMembership, onDismiss: {
                guard let target = pendingSafetyReportTarget else { return }
                pendingSafetyReportTarget = nil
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
                    onReport: {
                        pendingSafetyReportTarget = .memberProfile(
                            clubID: clubID,
                            membershipID: membership.id
                        )
                        selectedMembership = nil
                    }
                ) { updatedMembership in
                    onMemberChanged(membership, updatedMembership)
                }
            }
            .sheet(isPresented: $isShowingSafetyReport, onDismiss: { safetyReportTarget = nil }) {
                if let target = safetyReportTarget {
                    SafetyReportSheet(target: target, service: service.contractService)
                }
            }
    }
}
