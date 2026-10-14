import Foundation
import Observation
import PhotosUI
import SwiftUI
import UIKit

extension ClubService {
    func clubBookLoadEpoch(for clubID: String) -> UInt64 {
        clubBookMutationEpochs[clubID] ?? 0
    }

    func clubBookLoadGeneration(for clubID: String) -> UInt64 {
        clubBookLoadGenerations[clubID] ?? 0
    }

    /// Marks the instant a ClubBook collection load begins. The caller passes this
    /// token through to the eventual snapshot so completion order cannot determine
    /// which concurrent response is published.
    @discardableResult
    func beginClubBookCollectionLoad(for clubID: String) -> UInt64 {
        let next = (clubBookLoadGenerations[clubID] ?? 0) &+ 1
        clubBookLoadGenerations[clubID] = next
        return next
    }

    func acceptsClubBookLoad(_ snapshot: ClubSnapshot) -> Bool {
        guard let generation = snapshot.clubBookLoadGeneration,
              let latestGeneration = clubBookLoadGenerations[snapshot.club.id] else {
            return true
        }
        return generation >= latestGeneration
    }

    @discardableResult
    func store(_ snapshot: ClubSnapshot) -> ClubSnapshot {
        guard acceptsClubBookLoad(snapshot),
              !invalidatedSnapshotIDs.contains(snapshot.club.id) else {
            return snapshots[snapshot.club.id] ?? snapshot
        }

        if snapshot.club.isRestricted {
            // A fresh masking response retires any locally selected artwork. The
            // restricted projection must win over an image loaded before access changed.
            ClubImageCache.shared.remove(for: snapshot.club.id)
        }

        reconcilePostMutationCollection(snapshot)
        let reconciled = applyingMemberOverlays(to: applyingClubBookOverlays(to: snapshot))
        snapshots[snapshot.club.id] = reconciled
        return reconciled
    }

    /// Stores a list response while allowing a caller that just completed a
    /// mutation to retire the matching overlay/tombstone when the server agrees.
    /// A response that still contains the old row remains fenced by the overlay.
    @discardableResult
    func storeAuthoritative(
        _ snapshot: ClubSnapshot,
        reconciledClubBookID: String? = nil,
        deletedClubBookID: String? = nil
    ) -> ClubSnapshot {
        guard acceptsClubBookLoad(snapshot),
              !invalidatedSnapshotIDs.contains(snapshot.club.id) else {
            return snapshots[snapshot.club.id] ?? snapshot
        }

        if let reconciledClubBookID,
           snapshot.books.contains(where: { $0.id == reconciledClubBookID }) {
            let key = bookKey(snapshot.club.id, reconciledClubBookID)
            clubBookOverlays.removeValue(forKey: key)
            clubBookOverlayEpochs.removeValue(forKey: key)
        }

        if let deletedClubBookID,
           clubBookTombstones.contains(bookKey(snapshot.club.id, deletedClubBookID)),
           !snapshot.books.contains(where: { $0.id == deletedClubBookID }) {
            let key = bookKey(snapshot.club.id, deletedClubBookID)
            clubBookTombstones.remove(key)
            clubBookTombstoneEpochs.removeValue(forKey: key)
            clubBookOverlays.removeValue(forKey: key)
            clubBookOverlayEpochs.removeValue(forKey: key)
        }

        return store(snapshot)
    }

    /// Installs the exact object returned by archive/unarchive and records the
    /// overlay before any follow-up refresh begins.
    @discardableResult
    func adoptReturnedClubBook(_ returned: APIClubBook, clubID: String) -> ClubSnapshot? {
        guard returned.clubId == clubID,
              let current = snapshots[clubID],
              let replaced = current.replacingClubBook(returned, matching: returned.id) else {
            return nil
        }

        let key = bookKey(clubID, returned.id)
        clubBookTombstones.remove(key)
        clubBookTombstoneEpochs.removeValue(forKey: key)
        clubBookOverlays[key] = returned
        clubBookOverlayEpochs[key] = advanceClubBookMutationEpoch(for: clubID)
        snapshots[clubID] = replaced
        return replaced
    }

    /// Installs the exact response from a successful create command and fences older
    /// collection responses with the same overlay mechanism as archive/unarchive.
    @discardableResult
    func adoptCreatedClubBook(_ returned: APIClubBook, clubID: String) -> ClubSnapshot? {
        guard returned.clubId == clubID,
              let current = snapshots[clubID],
              let inserted = current.insertingClubBook(returned) else {
            return nil
        }

        let key = bookKey(clubID, returned.id)
        let mutationEpoch = advanceClubBookMutationEpoch(for: clubID)
        clubBookTombstones.remove(key)
        clubBookTombstoneEpochs.removeValue(forKey: key)
        clubBookOverlays[key] = returned
        clubBookOverlayEpochs[key] = mutationEpoch
        snapshots[clubID] = inserted
        return inserted
    }

    /// Installs the exact response from pending Shared Reading selection before the
    /// eventual-consistency refresh begins. A later successful GET may replace it;
    /// callers re-apply this response after that GET so the accepted selection cannot
    /// regress to the old pending state.
    @discardableResult
    func adoptReturnedClubReading(
        _ returned: APIClubReading,
        matching expected: APIClubReading,
        clubID: String
    ) -> ClubSnapshot? {
        guard let current = snapshots[clubID],
              let installed = current.installingClubReading(returned, matching: expected) else {
            return nil
        }

        snapshots[clubID] = installed
        return installed
    }

    /// Marks a ClubBook deleted only after the transport has accepted its 204.
    /// The tombstone remains until a newer collection response confirms absence.
    @discardableResult
    func adoptDeletedClubBook(clubID: String, clubBookID: String) -> ClubSnapshot? {
        let mutationEpoch = advanceClubBookMutationEpoch(for: clubID)
        let key = bookKey(clubID, clubBookID)
        guard let current = snapshots[clubID] else {
            clubBookTombstones.insert(key)
            clubBookTombstoneEpochs[key] = mutationEpoch
            return nil
        }

        clubBookOverlays.removeValue(forKey: key)
        clubBookOverlayEpochs.removeValue(forKey: key)
        clubBookTombstones.insert(key)
        clubBookTombstoneEpochs[key] = mutationEpoch
        let removed = current.removingClubBook(id: clubBookID)
        snapshots[clubID] = removed
        return removed
    }

    func bookKey(_ clubID: String, _ clubBookID: String) -> String {
        "\(clubID):\(clubBookID)"
    }

    func advanceClubBookMutationEpoch(for clubID: String) -> UInt64 {
        let next = (clubBookMutationEpochs[clubID] ?? 0) &+ 1
        clubBookMutationEpochs[clubID] = next
        return next
    }

    /// A request carrying an epoch from before a mutation is fenced by the
    /// overlay/tombstone. A request carrying the current epoch started after the
    /// mutation and is allowed to reconcile it, including an external opposite state.
    func reconcilePostMutationCollection(_ snapshot: ClubSnapshot) {
        guard let requestEpoch = snapshot.clubBookLoadEpoch else { return }
        let clubID = snapshot.club.id
        let prefix = "\(clubID):"

        let overlayKeys = clubBookOverlayEpochs.keys.filter { $0.hasPrefix(prefix) }
        for key in overlayKeys {
            guard let overlayEpoch = clubBookOverlayEpochs[key],
                  overlayEpoch <= requestEpoch,
                  let bookID = key.split(separator: ":", maxSplits: 1).last,
                  snapshot.books.contains(where: { $0.id == String(bookID) }) else { continue }
            clubBookOverlays.removeValue(forKey: key)
            clubBookOverlayEpochs.removeValue(forKey: key)
        }

        let tombstoneKeys = clubBookTombstoneEpochs.keys.filter { $0.hasPrefix(prefix) }
        for key in tombstoneKeys {
            guard let tombstoneEpoch = clubBookTombstoneEpochs[key],
                  tombstoneEpoch <= requestEpoch,
                  let bookID = key.split(separator: ":", maxSplits: 1).last,
                  !snapshot.books.contains(where: { $0.id == String(bookID) }) else { continue }
            clubBookTombstones.remove(key)
            clubBookTombstoneEpochs.removeValue(forKey: key)
        }
    }

    func applyingClubBookOverlays(to snapshot: ClubSnapshot) -> ClubSnapshot {
        var books = snapshot.books.filter {
            !clubBookTombstones.contains(bookKey(snapshot.club.id, $0.id))
        }

        for (key, overlay) in clubBookOverlays {
            let parts = key.split(separator: ":", maxSplits: 1).map(String.init)
            guard parts.first == snapshot.club.id,
                  let index = books.firstIndex(where: { $0.id == overlay.id }) else { continue }
            books[index] = overlay
        }

        return ClubSnapshot(
            club: snapshot.club,
            memberships: snapshot.memberships,
            membershipPolicy: snapshot.membershipPolicy,
            clubBookPolicy: snapshot.clubBookPolicy,
            clubBookLoadEpoch: snapshot.clubBookLoadEpoch,
            clubBookLoadGeneration: snapshot.clubBookLoadGeneration,
            books: books,
            readings: snapshot.readings
        )
    }

    /// Publishes an authoritative Club mutation without discarding the detail data that
    /// is still visible while memberships, ClubBooks, and ClubReadings refresh.
    func applyUpdatedClub(_ club: APIClub) {
        let existing = snapshots[club.id]
        store(
            ClubSnapshot(
                club: club,
                memberships: existing?.memberships ?? [],
                membershipPolicy: existing?.membershipPolicy,
                clubBookPolicy: existing?.clubBookPolicy,
                clubBookLoadEpoch: existing?.clubBookLoadEpoch,
                clubBookLoadGeneration: existing?.clubBookLoadGeneration,
                books: existing?.books ?? [],
                readings: existing?.readings ?? []
            )
        )
    }

    /// Publishes an accepted member action to the cached Club so every screen that reads
    /// the snapshot agrees, even when the follow-up refresh fails. `nil` means removed.
    @discardableResult
    func applyMemberChange(
        clubID: String,
        membershipID: String,
        updated: APIClubMembership?
    ) -> ClubSnapshot? {
        guard let snapshot = snapshots[clubID] else { return nil }
        if let updated, !snapshot.memberships.contains(where: { $0.id == updated.id }) {
            return snapshot
        }
        memberOverlays["\(clubID):\(membershipID)"] = .some(updated)
        let next = applyingMemberOverlays(to: snapshot)
        snapshots[clubID] = next
        return next
    }

    /// Re-applies every unretired member action to a roster, retiring the ones the
    /// roster already agrees with.
    func applyingMemberOverlays(to snapshot: ClubSnapshot) -> ClubSnapshot {
        let clubID = snapshot.club.id
        let prefix = "\(clubID):"
        var memberships = snapshot.memberships
        var policy = snapshot.membershipPolicy
        for (key, overlay) in memberOverlays where key.hasPrefix(prefix) {
            let membershipID = String(key.dropFirst(prefix.count))
            guard let index = memberships.firstIndex(where: { $0.id == membershipID }) else {
                memberOverlays.removeValue(forKey: key)
                continue
            }
            if let overlay {
                if memberships[index].role == overlay.role, memberships[index].state == overlay.state {
                    memberOverlays.removeValue(forKey: key)
                } else {
                    memberships[index] = overlay
                }
            } else {
                memberships.remove(at: index)
                if let current = policy, let total = current.totalMemberships {
                    policy = ClubMembershipPolicy(
                        maxMembershipsPerClub: current.maxMembershipsPerClub,
                        totalMemberships: max(0, total - 1)
                    )
                }
            }
        }
        return ClubSnapshot(
            club: snapshot.club,
            memberships: memberships,
            membershipPolicy: policy,
            clubBookPolicy: snapshot.clubBookPolicy,
            clubBookLoadEpoch: snapshot.clubBookLoadEpoch,
            clubBookLoadGeneration: snapshot.clubBookLoadGeneration,
            books: snapshot.books,
            readings: snapshot.readings
        )
    }
}
