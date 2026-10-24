import Foundation
import XCTest
@testable import Bookclub

extension ClubLifecycleTests {
    func testToastAnnouncesSuccessExactlyOnceThroughSharedSeam() {
        let announcer = RecordingAccessibilityAnnouncer()
        let center = BookclubToastCenter(announcer: announcer)
        let message = BookclubCopy(language: .portugueseBR).clubInvitationRevokedToast

        center.show(message)

        XCTAssertEqual(center.message, message)
        XCTAssertEqual(announcer.messages, [message])
    }

    func testReviewDeletionToastAnnouncesFailureAndResetsItsErrorToneAfterSuccess() {
        let announcer = RecordingAccessibilityAnnouncer()
        let center = BookclubToastCenter(announcer: announcer)
        let copy = BookclubCopy(language: .portugueseBR)

        center.show(copy.bookReviewDeleteFailed, isError: true)
        XCTAssertTrue(center.isError)
        XCTAssertEqual(center.message, copy.bookReviewDeleteFailed)

        center.show(copy.bookReviewDeleted)
        XCTAssertFalse(center.isError)
        XCTAssertEqual(announcer.messages, [copy.bookReviewDeleteFailed, copy.bookReviewDeleted])
    }
}
