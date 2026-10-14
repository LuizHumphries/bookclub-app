import Foundation
import SwiftUI

extension APISharedReadingRound {
    func replacing(_ reading: APIClubReading) -> APISharedReadingRound {
        APISharedReadingRound(
            id: id,
            clubId: clubId,
            clubBookId: clubBookId,
            state: state,
            startsAt: startsAt,
            deadlineAt: deadlineAt,
            durationDays: durationDays,
            lateJoinPolicySnapshot: lateJoinPolicySnapshot,
            startedAt: startedAt,
            finalizedAt: finalizedAt,
            readings: readings.map { $0.id == reading.id ? reading : $0 }
        )
    }
}
