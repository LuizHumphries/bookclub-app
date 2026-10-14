import Foundation
import SwiftUI

/// The API code is stable behavior input, while its server message has no language
/// guarantee. Keep that diagnostic on the transport error and render localized copy.
func sharedReadingUpdateErrorMessage(
    _ error: Error,
    copy: BookclubCopy,
    fallback: String
) -> String {
    localizedAPIErrorMessage(for: error, copy: copy, fallback: fallback)
}

func sharedReadingRoundCanStart(_ round: APISharedReadingRound) -> Bool {
    round.state == .scheduled
}

func sharedReadingDidFinalize(
    previousState: SharedReadingRoundState?,
    currentState: SharedReadingRoundState
) -> Bool {
    currentState == .finalized && previousState != .finalized
}

func sharedReadingRoundNeedsParticipantSelection(
    _ round: APISharedReadingRound,
    viewerMembershipID: String?
) -> Bool {
    guard round.state == .active, let viewerMembershipID else { return false }
    return round.readings.contains {
        $0.clubMembershipId == viewerMembershipID &&
            $0.lifecycle == "pending" &&
            $0.outcome == nil
    }
}

func sharedReadingSelectionMutationKey(
    readingID: String,
    selection: ClubReadingSelection,
    recordID: String?
) -> String {
    "\(readingID):\(selection.rawValue):\(recordID ?? "")"
}

@MainActor
func sharedReadingEligibleImportRecords(
    round: APISharedReadingRound,
    clubBook: APIClubBook?,
    club: APIClub?,
    store: LibraryStore,
    deadlinePassed: Bool
) -> [APIReadingRecord] {
    guard club?.allowsReadingImport ?? true,
          let targetBookID = clubBook?.book.id else {
        return []
    }

    return store.books
        .filter { $0.book.id == targetBookID }
        .flatMap(\.sharedReadingImportRecords)
        .filter { !deadlinePassed || $0.status == .completed }
}

@MainActor
func sharedReadingPreferredImportRecordID(
    clubBook: APIClubBook?,
    store: LibraryStore
) -> String? {
    guard let target = clubBook else { return nil }
    return store.books.first(where: {
        ($0.book.source == target.book.source && $0.book.id == target.book.id) ||
            ($0.book.source == target.book.source &&
                $0.book.externalId != nil &&
                $0.book.externalId == target.book.externalId)
    })?.record?.id
}

func sharedReadingDeadlinePassed(_ round: APISharedReadingRound) -> Bool {
    guard let deadline = APITimestamp.parse(round.deadlineAt) else { return false }
    return Date() > deadline
}
