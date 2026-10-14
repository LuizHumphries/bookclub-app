import Foundation
import Observation
import PhotosUI
import SwiftUI
import UIKit

@MainActor
final class ClubService {
    let client: APIClient
    /// Invitation list/revoke transport lives in the contract adapter so this feature
    /// cannot accidentally drift from the pinned OpenAPI response shape. ClubService
    /// still owns capability gates, duplicate-command suppression, and snapshot state.
    let contractService: ClubContractService
    /// Keyed by club id. A list request returns snapshots to `LibraryStore`; only that
    /// store may publish them after its generation fence accepts the response.
    var snapshots: [String: ClubSnapshot] = [:]
    /// A confirmed ClubBook response is stronger than any collection load that
    /// started before it. Keep the returned row as an overlay until a post-mutation
    /// authoritative list agrees, so an older load cannot revert archive state.
    var clubBookOverlays: [String: APIClubBook] = [:]
    /// An accepted member action is stronger than a roster GET that may lag behind it.
    /// The row stays overlaid (`nil` = removed) until a fetched roster agrees. Keyed by
    /// "clubID:membershipID".
    var memberOverlays: [String: APIClubMembership?] = [:]
    /// A confirmed delete tombstones the row until a newer list confirms absence.
    /// This prevents an older list response from re-inserting a deleted ClubBook.
    var clubBookTombstones: Set<String> = []
    /// Monotonic per-club mutation epochs let a collection response identify whether
    /// it began before or after the mutation that installed an overlay/tombstone.
    var clubBookMutationEpochs: [String: UInt64] = [:]
    /// Every collection load gets its own generation, even when two loads begin in
    /// the same mutation epoch. Only the newest started generation may publish.
    var clubBookLoadGenerations: [String: UInt64] = [:]
    var clubBookOverlayEpochs: [String: UInt64] = [:]
    var clubBookTombstoneEpochs: [String: UInt64] = [:]
    /// A detail request can outlive a leave/delete mutation. Keep its result from
    /// repopulating the cache after the mutation invalidated this club. An explicit
    /// invitation acceptance calls `allowSnapshot` before publishing the rejoin.
    var invalidatedSnapshotIDs: Set<String> = []
    /// Detail entry points can arrive from both a list tap and a deep link. One task per
    /// Club/session keeps those paths from issuing duplicate authoritative fan-outs.
    var snapshotTasks: [String: Task<ClubSnapshot, Error>] = [:]
    /// Commands in flight, and commands that have just landed, keyed by what they do to
    /// what. See `command(_:_:)`.
    var inFlight: Set<String> = []
    var settled: [String: Date] = [:]
    let hydratedClubImages = NSCache<NSString, NSString>()
    /// Invitation acceptance is the one mutation whose view can be replaced by an
    /// incoming link while a request is unresolved. Keep a service-wide gate as a
    /// second line of defence so the manual token form and the received-link sheet
    /// cannot create two accept POSTs on the same session.
    var activeAccepts = 0
    var maxConcurrentAccepts = 0
    /// A force refresh cancels the coalesced request that was already in flight, then
    /// installs a replacement. The generation check keeps the canceled request from
    /// removing the replacement when its outer await resumes later.
    var snapshotTaskGenerations: [String: UInt64] = [:]
    var nextSnapshotTaskGeneration: UInt64 = 0
    /// Long enough to cover a double tap and a refresh landing under the thumb, short
    /// enough that a reader who genuinely meant it twice is not told no.
    static let commandCooldown: TimeInterval = 1.2

    init(client: APIClient) {
        self.client = client
        self.contractService = ClubContractService(client: client)
        hydratedClubImages.countLimit = 12
        hydratedClubImages.totalCostLimit = 12_000_000
    }

}
