import Foundation
import Observation
import PhotosUI
import SwiftUI
import UIKit

extension ClubDetailView {
    func canReportMembership(_ membership: APIClubMembership) -> Bool {
        guard let viewerMembershipID = club?.viewerMembership?.id,
              membership.id != viewerMembershipID else {
            return false
        }
        if let viewerUserID = authService.currentUser?.id,
           membership.user?.id == viewerUserID {
            return false
        }
        return true
    }

    func queueSafetyReport(_ target: SafetyReportTarget) {
        pendingSafetyReportTarget = target
        selectedMembership = nil
    }

    func loadPastReadReviews() async {
        pastReadReviewLoadGeneration &+= 1
        let generation = pastReadReviewLoadGeneration
        isLoadingPastReadReviews = true
        defer {
            if pastReadReviewLoadGeneration == generation {
                isLoadingPastReadReviews = false
            }
        }

        do {
            let reviews = try await service.listPastReadReviews(clubID: clubID)
            guard pastReadReviewLoadGeneration == generation else { return }
            pastReadReviews = reviews
            pastReadReviewErrorMessage = nil
        } catch is CancellationError {
            return
        } catch {
            guard pastReadReviewLoadGeneration == generation else { return }
            if (error as? APIClientError)?.errorCode?.rawValue == "NOT_FOUND" {
                // A missing Club is an access/lifecycle outcome, not a review-load
                // failure. Remove the stale detail route instead of showing the
                // generic "item unavailable" copy with a retry that can never work.
                handleDeletedClub()
                return
            }
            pastReadReviewErrorMessage = localizedAPIErrorMessage(
                for: error,
                copy: copy,
                fallback: copy.clubPastReadReviewError
            )
        }
    }

    func resolvePastReadReview(
        _ review: APIPastReadReview,
        outcome: String
    ) async {
        guard resolvingPastReadReviewID == nil else { return }
        let key = "\(clubID):\(review.clubBookId):\(review.membershipId):\(outcome)"
        let mutationID = pastReadReviewMutationIDs[key] ?? UUID().uuidString
        pastReadReviewMutationIDs[key] = mutationID
        resolvingPastReadReviewID = review.id
        defer { resolvingPastReadReviewID = nil }

        do {
            let updated = try await service.resolvePastReadReview(
                clubID: clubID,
                clubBookID: review.clubBookId,
                outcome: outcome,
                mutationID: mutationID
            )
            pastReadReviewMutationIDs[key] = nil
            if let index = pastReadReviews.firstIndex(where: { $0.id == updated.id }) {
                pastReadReviews[index] = updated
            } else {
                pastReadReviews.append(updated)
            }
            _ = await store.reload()
            await loadPastReadReviews()
            toasts.show(copy.clubPastReadReviewResolved)
        } catch is CancellationError {
            return
        } catch {
            if !isRetryableShelfMutationError(error) {
                pastReadReviewMutationIDs[key] = nil
            }
            pastReadReviewErrorMessage = localizedAPIErrorMessage(
                for: error,
                copy: copy,
                fallback: copy.clubPastReadReviewDecisionFailed
            )
        }
    }

    func refreshClubDetail() async {
        async let reviewRefresh: Void = loadPastReadReviews()
        if isSharedReadingMode {
            async let detailRefresh: Void = lifecycle.refresh()
            async let sharedReadingRefresh: Void = loadSharedReadingOverview()
            _ = await (detailRefresh, sharedReadingRefresh, reviewRefresh)
        } else {
            async let detailRefresh: Void = lifecycle.refresh()
            _ = await (detailRefresh, reviewRefresh)
        }
    }

    /// Suspended contexts are resumable only in Free Choice. Shared Reading controls
    /// activation at the round boundary, so exposing this command there would always
    /// produce the contract's mode-conflict response.
    func resumeClubReading(_ reading: APIClubReading) async {
        guard club?.readingMode != ClubReadingMode.sharedReading.rawValue,
              surfaceCapabilities.allowsMutation(surfaceCapabilities.canStartClubReading),
              reading.lifecycle == "suspended",
              reading.outcome == nil,
              resumingReadingID == nil else {
            return
        }

        resumingReadingID = reading.id
        defer { resumingReadingID = nil }
        let mutationID = UUID().uuidString

        do {
            let updated = try await service.command(
                "activateClubReading:\(clubID):\(reading.id)"
            ) {
                try await service.contractService.activateClubReading(
                    clubID: clubID,
                    readingID: reading.id,
                    clientMutationID: mutationID
                )
            }
            guard updated.id == reading.id,
                  updated.clubMembershipId == reading.clubMembershipId,
                  updated.clubBookId == reading.clubBookId else {
                throw ClubServiceError.unavailable
            }

            projection.readings.removeAll { $0.id == updated.id }
            projection.readings.insert(updated, at: 0)
            _ = await store.reload()
            toasts.show(copy.clubReadingResumed)
        } catch is CancellationError {
            return
        } catch {
            toasts.show(localizedAPIErrorMessage(for: error, copy: copy, fallback: copy.clubReadingResumeFailed), isError: true)
        }
    }
}
