import Foundation
import XCTest
@testable import Bookclub

actor RequestCounter {
    private var value = 0

    func next() -> Int {
        value += 1
        return value
    }

    func count() -> Int {
        value
    }
}

actor InvitationAcceptanceGate {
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

final class InMemoryTokenStore: AuthTokenStore {
    private var token: String?

    func read() throws -> String? {
        token
    }

    func save(_ token: String) throws {
        self.token = token
    }

    func delete() throws {
        token = nil
    }
}

final class InMemoryPendingMutationJournalDataStore: PendingMutationJournalDataStore {
    var data: Data?

    func read() throws -> Data? { data }

    func write(_ data: Data) throws { self.data = data }

    func delete() throws { data = nil }
}

/// Stands in for a device whose keychain is unavailable — a missing entitlement
/// reads exactly like this.
final class RefusingTokenStore: AuthTokenStore {
    func read() throws -> String? {
        throw AuthTokenStoreError.unexpectedStatus(-34018)
    }

    func save(_ token: String) throws {
        throw AuthTokenStoreError.unexpectedStatus(-34018)
    }

    func delete() throws {
        throw AuthTokenStoreError.unexpectedStatus(-34018)
    }
}

final class MockURLProtocolCallback: @unchecked Sendable {
    private weak var protocolObject: MockURLProtocol?
    private let client: URLProtocolClient?

    init(protocolObject: MockURLProtocol, client: URLProtocolClient?) {
        self.protocolObject = protocolObject
        self.client = client
    }

    func didReceive(_ response: HTTPURLResponse, data: Data) {
        guard let protocolObject else { return }
        client?.urlProtocol(protocolObject, didReceive: response, cacheStoragePolicy: .notAllowed)
        client?.urlProtocol(protocolObject, didLoad: data)
        client?.urlProtocolDidFinishLoading(protocolObject)
    }

    func didFail(with error: Error) {
        guard let protocolObject else { return }
        client?.urlProtocol(protocolObject, didFailWithError: error)
    }
}

final class MockURLProtocol: URLProtocol, @unchecked Sendable {
    nonisolated(unsafe) static var requestHandler: ((URLRequest) throws -> (HTTPURLResponse, Data))?
    nonisolated(unsafe) static var asyncRequestHandler: ((URLRequest) async throws -> (HTTPURLResponse, Data))?

    static func bodyData(for request: URLRequest) -> Data? {
        if let httpBody = request.httpBody {
            return httpBody
        }

        guard let stream = request.httpBodyStream else { return nil }

        stream.open()
        defer { stream.close() }

        let bufferSize = 1_024
        let buffer = UnsafeMutablePointer<UInt8>.allocate(capacity: bufferSize)
        defer { buffer.deallocate() }

        var data = Data()
        while stream.hasBytesAvailable {
            let count = stream.read(buffer, maxLength: bufferSize)
            guard count > 0 else { break }
            data.append(buffer, count: count)
        }

        return data.isEmpty ? nil : data
    }

    override class func canInit(with request: URLRequest) -> Bool {
        true
    }

    override class func canonicalRequest(for request: URLRequest) -> URLRequest {
        request
    }

    override func startLoading() {
        if Self.asyncRequestHandler != nil {
            let request = request
            let callback = MockURLProtocolCallback(protocolObject: self, client: client)
            Task { @MainActor in
                do {
                    let (response, data) = try await Self.loadAsync(request)
                    callback.didReceive(response, data: data)
                } catch {
                    callback.didFail(with: error)
                }
            }
            return
        }

        guard let requestHandler = Self.requestHandler else {
            client?.urlProtocol(self, didFailWithError: URLError(.badServerResponse))
            return
        }

        do {
            let (response, data) = try requestHandler(request)
            client?.urlProtocol(self, didReceive: response, cacheStoragePolicy: .notAllowed)
            client?.urlProtocol(self, didLoad: data)
            client?.urlProtocolDidFinishLoading(self)
        } catch {
            client?.urlProtocol(self, didFailWithError: error)
        }
    }

    private static func loadAsync(_ request: URLRequest) async throws -> (HTTPURLResponse, Data) {
        guard let asyncRequestHandler else {
            throw URLError(.badServerResponse)
        }
        return try await asyncRequestHandler(request)
    }

    override func stopLoading() {}
}

@MainActor
final class RecordingAccessibilityAnnouncer: AccessibilityAnnouncing {
    private(set) var messages: [String] = []

    func announce(_ message: String) {
        messages.append(message)
    }
}

actor OwnershipTransferPreviewGate {
    private var waiters: [String: [CheckedContinuation<OwnershipTransferPreview, Never>]] = [:]
    private var started: Set<String> = []
    private var startWaiters: [String: [CheckedContinuation<Void, Never>]] = [:]

    func wait(for candidateID: String) async -> OwnershipTransferPreview {
        started.insert(candidateID)
        let pendingStarts = startWaiters.removeValue(forKey: candidateID) ?? []
        pendingStarts.forEach { $0.resume() }
        return await withCheckedContinuation { continuation in
            waiters[candidateID, default: []].append(continuation)
        }
    }

    func waitUntilStarted(_ candidateID: String) async {
        if started.contains(candidateID) { return }
        await withCheckedContinuation { continuation in
            startWaiters[candidateID, default: []].append(continuation)
        }
    }

    func resolve(_ candidateID: String, _ preview: OwnershipTransferPreview) {
        guard let continuation = waiters[candidateID]?.removeFirst() else { return }
        if waiters[candidateID]?.isEmpty == true {
            waiters[candidateID] = nil
        }
        continuation.resume(returning: preview)
    }
}

struct StubRegionProvider: RegionProviding {
    let regionCode: String?

    func currentRegionCode() async -> String? {
        regionCode
    }
}
