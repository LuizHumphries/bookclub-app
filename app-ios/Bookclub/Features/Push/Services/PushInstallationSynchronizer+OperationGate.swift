import Foundation

extension PushInstallationSynchronizer {
    func withOperationGate<T>(
        _ operation: () async throws -> T
    ) async throws -> T {
        await acquireOperationGate()
        do {
            let result = try await operation()
            releaseOperationGate()
            return result
        } catch {
            releaseOperationGate()
            throw error
        }
    }

    func acquireOperationGate() async {
        if !operationGateHeld {
            operationGateHeld = true
            return
        }
        await withCheckedContinuation { continuation in
            operationGateWaiters.append(continuation)
        }
    }

    func releaseOperationGate() {
        if let waiter = operationGateWaiters.first {
            operationGateWaiters.removeFirst()
            waiter.resume()
        } else {
            operationGateHeld = false
        }
    }
}
