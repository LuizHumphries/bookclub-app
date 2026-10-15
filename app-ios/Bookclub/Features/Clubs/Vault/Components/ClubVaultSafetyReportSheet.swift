import SwiftUI

/// The report form for one shared note.
struct ClubVaultSafetyReportSheet: View {
    let clubID: String
    let clubBookID: String
    let annotation: APIClubBookAnnotation?
    let service: ClubService

    var body: some View {
        if let annotation {
            SafetyReportSheet(
                target: .sharedNote(
                    clubID: clubID,
                    clubBookID: clubBookID,
                    membershipID: annotation.membershipId,
                    annotationID: annotation.annotationId
                ),
                service: service.contractService
            )
        }
    }
}
