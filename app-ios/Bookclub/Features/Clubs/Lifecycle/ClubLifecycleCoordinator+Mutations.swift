import Foundation
import Observation

extension ClubLifecycleCoordinator {
    /// Opens the confirmation surface only. No UUID is generated and no request is
    /// sent until the caller confirms.
    func requestCloseConfirmation() {
        guard canStartLifecycleMutation,
              let club,
              ClubDetailSurfaceCapabilities.resolve(club: club).canCloseClub else {
            return
        }

        invalidateWork()
        operation = .close
        phase = .confirmingClose
        failure = nil
        pendingMutationID = nil
        desiredStateAfterMutation = nil
        reconciliation = nil
        retryTarget = .none
    }

    func beginCloseConfirmation() {
        requestCloseConfirmation()
    }

    func cancelCloseConfirmation() {
        cancel()
    }

    /// Confirms a close intent, or explicitly retries a failed close with its original
    /// mutation ID. A new ID is produced only when this intent has never had one.
    func confirmClose() async {
        guard phase == .confirmingClose
                || (retryTarget == .mutation && phase == .retryableFailure
                    && operation == .close && pendingMutationID != nil)
        else { return }

        let id = pendingMutationID ?? mutationIDProvider()
        pendingMutationID = id
        await performMutation(.close, mutationID: id)
    }

    func close() async {
        await confirmClose()
    }

    /// Reopen is a direct action. It uses the same ID/retry path as close but never
    /// enters a destructive confirmation phase.
    func reopen() async {
        if retryTarget == .mutation,
           phase == .retryableFailure,
           operation == .reopen,
           pendingMutationID != nil {
            await retryMutation()
            return
        }

        guard canStartLifecycleMutation,
              let club,
              ClubDetailSurfaceCapabilities.resolve(club: club).canReopenClub else {
            return
        }

        invalidateWork()
        operation = .reopen
        failure = nil
        reconciliation = nil
        retryTarget = .none
        pendingMutationID = mutationIDProvider()
        await performMutation(.reopen, mutationID: pendingMutationID ?? "")
    }

    func performReopen() async {
        await reopen()
    }

    /// Retries a failed mutation or, after a successful mutation whose projection
    /// refresh failed, retries only the refresh. It never creates a replacement UUID.
    func retry() async {
        switch retryTarget {
        case .mutation:
            await retryMutation()
        case .authoritativeFetch:
            await retryAuthoritativeFetch()
        case .fullRefresh:
            await retryRefresh()
        case .none:
            return
        }
    }

    func retryMutation() async {
        guard retryTarget == .mutation,
              let operation,
              let pendingMutationID else { return }
        await performMutation(operation, mutationID: pendingMutationID)
    }

    /// Dismissal/cancellation invalidates every in-flight result before clearing the
    /// intent, so a late URL response cannot publish a toast or resurrect a screen.
    func cancel() {
        invalidateWork()
        operation = nil
        phase = .idle
        failure = nil
        pendingMutationID = nil
        desiredStateAfterMutation = nil
        reconciliation = nil
        retryTarget = .none
    }

    func performMutation(
        _ operation: ClubLifecycleOperation,
        mutationID: String
    ) async {
        let requestGeneration = beginGeneration()
        self.operation = operation
        phase = operation == .close ? .closing : .reopening
        failure = nil
        reconciliation = nil
        retryTarget = .none

        do {
            let returnedClub = try await mutation(operation, mutationID: mutationID)
            guard isCurrent(requestGeneration) else { return }

            // This is the first publication after a successful POST. No refresh or
            // announcement can happen before this returned Club is installed.
            install(returnedClub)
            returnedClubInstalled(operation)
            lastMutationID = mutationID
            pendingMutationID = nil
            desiredStateAfterMutation = returnedClub.state

            await runRefresh(
                generation: requestGeneration,
                desiredState: returnedClub.state,
                completedOperation: operation
            )
        } catch is CancellationError {
            guard isCurrent(requestGeneration) else { return }
            phase = .idle
        } catch {
            guard isCurrent(requestGeneration) else { return }
            await handleMutationFailure(
                error,
                operation: operation,
                mutationID: mutationID,
                generation: requestGeneration
            )
        }
    }

    func mutation(
        _ operation: ClubLifecycleOperation,
        mutationID: String
    ) async throws -> APIClub {
        switch operation {
        case .close:
            return try await closeOperation(mutationID)
        case .reopen:
            return try await reopenOperation(mutationID)
        }
    }

    func handleMutationFailure(
        _ error: Error,
        operation: ClubLifecycleOperation,
        mutationID: String,
        generation requestGeneration: UInt64
    ) async {
        let code = apiErrorCode(error)

        if isConnectivity(error) {
            failure = .connectivity
            phase = .retryableFailure
            self.operation = operation
            pendingMutationID = mutationID
            desiredStateAfterMutation = nil
            reconciliation = nil
            retryTarget = .mutation
            return
        }

        if code == "CLUB_CLOSED", operation == .close {
            await convergeConflict(
                operation: operation,
                mutationID: mutationID,
                desiredState: .closed,
                generation: requestGeneration
            )
            return
        }

        if code == "CLUB_NOT_CLOSED", operation == .reopen {
            await convergeConflict(
                operation: operation,
                mutationID: mutationID,
                desiredState: .open,
                generation: requestGeneration
            )
            return
        }

        if code == "FORBIDDEN" {
            await resolveAccessChanged(operation: operation, generation: requestGeneration)
            return
        }

        if code == "NOT_FOUND" {
            await resolveNotFound(operation: operation, generation: requestGeneration)
            return
        }

        if code == "IDEMPOTENCY_KEY_REUSED" {
            failure = .idempotencyKeyReused
            phase = .deterministicFailure
            // This is an implementation failure, not an ambiguous network outcome.
            // Do not expose the failed command as a retryable mutation and do not
            // allow a menu tap to create a replacement UUID. An authoritative full
            // refresh is the only recovery path.
            self.operation = nil
            pendingMutationID = nil
            desiredStateAfterMutation = nil
            reconciliation = nil
            retryTarget = .fullRefresh
            return
        }

        // A response outside the known command-error table still leaves the POST
        // outcome ambiguous. Reconcile with a GET; an explicit retry of that GET is
        // never permitted to repeat the command.
        await convergeConflict(
            operation: operation,
            mutationID: nil,
            desiredState: operation == .close ? .closed : .open,
            generation: requestGeneration
        )
    }

    func convergeConflict(
        operation: ClubLifecycleOperation,
        mutationID: String?,
        desiredState: ClubState,
        generation requestGeneration: UInt64
    ) async {
        do {
            let fetched = try await fetchAuthoritativeClub()
            guard isCurrent(requestGeneration) else { return }

            guard fetched.state == desiredState else {
                failure = .conflict
                phase = .deterministicFailure
                self.operation = nil
                pendingMutationID = nil
                desiredStateAfterMutation = nil
                reconciliation = nil
                retryTarget = .fullRefresh
                return
            }

            install(fetched)
            if let mutationID {
                lastMutationID = mutationID
            }
            pendingMutationID = nil
            desiredStateAfterMutation = desiredState
            reconciliation = nil
            retryTarget = .none
            await runRefresh(
                generation: requestGeneration,
                desiredState: desiredState,
                completedOperation: operation
            )
        } catch is CancellationError {
            return
        } catch {
            guard isCurrent(requestGeneration) else { return }
            if apiErrorCode(error) == "NOT_FOUND" {
                await resolveNotFound(operation: operation, generation: requestGeneration)
            } else {
                failure = isConnectivity(error) ? .connectivity : .refresh
                phase = .retryableFailure
                self.operation = operation
                pendingMutationID = nil
                desiredStateAfterMutation = desiredState
                reconciliation = .conflict(
                    operation: operation,
                    desiredState: desiredState
                )
                retryTarget = .authoritativeFetch
            }
        }
    }

    func resolveAccessChanged(
        operation: ClubLifecycleOperation,
        generation requestGeneration: UInt64
    ) async {
        do {
            let fetched = try await fetchAuthoritativeClub()
            guard isCurrent(requestGeneration) else { return }
            install(fetched)
        } catch is CancellationError {
            return
        } catch {
            guard isCurrent(requestGeneration) else { return }
            // The stale-action response is deterministic, but an unsuccessful
            // reconciliation GET is not proof that access actually changed. Keep the
            // current Club visible and offer a refresh instead of announcing an
            // access loss based on an unavailable projection.
            failure = isConnectivity(error) ? .connectivity : .refresh
            phase = .retryableFailure
            self.operation = operation
            pendingMutationID = nil
            desiredStateAfterMutation = nil
            reconciliation = .accessChanged(operation: operation)
            retryTarget = .authoritativeFetch
            return
        }

        guard isCurrent(requestGeneration) else { return }
        failure = .forbidden
        phase = .accessChanged
        self.operation = operation
        pendingMutationID = nil
        desiredStateAfterMutation = nil
        reconciliation = nil
        retryTarget = .none
        announce(.accessChanged)
    }

    func resolveNotFound(
        operation: ClubLifecycleOperation,
        generation requestGeneration: UInt64
    ) async {
        do {
            let fetched = try await fetchAuthoritativeClub()
            guard isCurrent(requestGeneration) else { return }
            // A successful authenticated GET means the POST's 404 was stale; keep the
            // screen and the server-returned actions rather than forgetting the Club.
            install(fetched)
            failure = .notFound
            self.operation = nil
            pendingMutationID = nil
            reconciliation = nil
            // The authenticated GET recovered the Club. Keep the screen visible and
            // complete one ordinary projection refresh without claiming that the
            // failed mutation succeeded.
            desiredStateAfterMutation = fetched.state
            retryTarget = .none
            await runRefresh(
                generation: requestGeneration,
                desiredState: fetched.state,
                completedOperation: nil
            )
        } catch is CancellationError {
            return
        } catch {
            guard isCurrent(requestGeneration) else { return }
            if apiErrorCode(error) == "NOT_FOUND" {
                failure = .notFound
                phase = .notFound
                self.operation = nil
                pendingMutationID = nil
                desiredStateAfterMutation = nil
                reconciliation = nil
                retryTarget = .none
                forgetAndDismiss()
                announce(.notFound)
            } else {
                failure = isConnectivity(error) ? .connectivity : .refresh
                phase = .retryableFailure
                self.operation = operation
                pendingMutationID = nil
                desiredStateAfterMutation = nil
                reconciliation = .notFound(operation: operation)
                retryTarget = .authoritativeFetch
            }
        }
    }
}
