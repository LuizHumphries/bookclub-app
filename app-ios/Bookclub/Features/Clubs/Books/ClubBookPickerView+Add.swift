import Foundation
import SwiftUI

extension ClubBookPickerView {
    func add(_ item: BookSearchItem) async {
        guard addingID == nil else { return }
        // Capture mode at tap time so completion semantics stay stable while in flight.
        let requestedPastRead = addingPastRead
        let canAdd = requestedPastRead ? canAddPastRead : canAddClubBook
        guard canAdd, let externalId = item.externalId, item.isAddable else {
            errorMessage = copy.clubBookNotAddable
            return
        }

        if requestedPastRead {
            errorMessage = nil
            pastReadSetupItem = item
            return
        }

        addingID = item.id
        errorMessage = nil
        defer { addingID = nil }
        let mutationKey = "\(requestedPastRead ? "past" : "available"):\(item.source.rawValue):\(externalId)"
        let mutationID = addingMutationKey == mutationKey
            ? (addingMutationID ?? UUID().uuidString)
            : UUID().uuidString
        addingMutationKey = mutationKey
        addingMutationID = mutationID

        do {
            let clubBook: APIClubBook
            if requestedPastRead {
                clubBook = try await service.createPastReadClubBook(
                    clubID: clubID,
                    source: item.source.rawValue,
                    externalID: externalId,
                    mutationID: mutationID
                )
            } else {
                clubBook = try await service.createClubBook(
                    clubID: clubID,
                    source: item.source.rawValue,
                    externalID: externalId
                )
            }
            knownBookIDs.insert(clubBook.book.id)
            if let externalID = clubBook.book.externalId, !externalID.isEmpty {
                knownExternalBookIDs.insert(externalID)
            }
            onAdded(clubBook)
            addingMutationKey = nil
            addingMutationID = nil
            if !requestedPastRead {
                dismiss()
            }
        } catch {
            if !isRetryableShelfMutationError(error) {
                addingMutationID = nil
                addingMutationKey = nil
            }
            errorMessage = clubBookAddErrorMessage(for: error, copy: copy)
            if isClubBookCapacityError(error) {
                await onCapacityReached()
            }
        }
    }

    func submitPastRead(
        _ item: BookSearchItem,
        memberCompletion: String,
        notReadMembershipIDs: [String],
        readOn: PartialDate?
    ) async -> Bool {
        guard addingID == nil,
              canAddPastRead,
              let externalID = item.externalId,
              item.isAddable else {
            errorMessage = copy.clubBookNotAddable
            return false
        }

        let mutationKey = [
            "past", item.source.rawValue, externalID, memberCompletion,
            notReadMembershipIDs.joined(separator: ","), readOn.map { "\($0.wireValue)/\($0.precision.rawValue)" } ?? ""
        ].joined(separator: ":")
        let mutationID = addingMutationKey == mutationKey
            ? (addingMutationID ?? UUID().uuidString)
            : UUID().uuidString
        addingMutationKey = mutationKey
        addingMutationID = mutationID
        addingID = item.id
        errorMessage = nil
        defer { addingID = nil }

        do {
            let clubBook = try await service.createPastReadClubBook(
                clubID: clubID,
                source: item.source.rawValue,
                externalID: externalID,
                memberCompletion: memberCompletion,
                notReadMembershipIds: notReadMembershipIDs,
                readOn: readOn,
                mutationID: mutationID
            )
            knownBookIDs.insert(clubBook.book.id)
            if let externalID = clubBook.book.externalId, !externalID.isEmpty {
                knownExternalBookIDs.insert(externalID)
            }
            onAdded(clubBook)
            addingMutationKey = nil
            addingMutationID = nil
            return true
        } catch {
            if !isRetryableShelfMutationError(error) {
                addingMutationID = nil
                addingMutationKey = nil
            }
            errorMessage = clubBookAddErrorMessage(for: error, copy: copy)
            if isClubBookCapacityError(error) {
                await onCapacityReached()
            }
            return false
        }
    }
}
