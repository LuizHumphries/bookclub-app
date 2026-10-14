import Foundation
import XCTest
@testable import Bookclub

@MainActor
final class StubBadgesService: BadgesFetching {
    var result: Result<BadgesResponse, Error>
    var seenResults: [Result<BadgeSeenReceipt, Error>] = []
    private(set) var seenCalls: [(id: String, mutationID: String)] = []

    init(result: Result<BadgesResponse, Error>) {
        self.result = result
    }

    func getBadges() async throws -> BadgesResponse {
        try result.get()
    }

    func markBadgeSeen(id: String, clientMutationID: String) async throws -> BadgeSeenReceipt {
        seenCalls.append((id, clientMutationID))
        guard !seenResults.isEmpty else { throw BadgesServiceError.seenAcknowledgementUnavailable }
        return try seenResults.removeFirst().get()
    }
}

actor BadgeResponseGate {
    private var isOpen = false
    private var waiters: [CheckedContinuation<Void, Never>] = []

    func wait() async {
        if isOpen { return }
        await withCheckedContinuation { continuation in
            waiters.append(continuation)
        }
    }

    func open() {
        isOpen = true
        let pending = waiters
        waiters.removeAll()
        pending.forEach { $0.resume() }
    }
}

@MainActor
final class SequencedBadgesService: BadgesFetching {
    let responses: [BadgesResponse]
    let firstResponseGate: BadgeResponseGate
    private(set) var callCount = 0

    init(responses: [BadgesResponse], firstResponseGate: BadgeResponseGate) {
        self.responses = responses
        self.firstResponseGate = firstResponseGate
    }

    func getBadges() async throws -> BadgesResponse {
        let index = callCount
        callCount += 1
        if index == 0 { await firstResponseGate.wait() }
        return responses[min(index, responses.count - 1)]
    }
}
