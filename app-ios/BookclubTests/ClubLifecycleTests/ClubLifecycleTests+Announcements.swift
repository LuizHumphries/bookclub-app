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

    func testNoteDeletionToastAnnouncesFailureAndResetsItsErrorToneAfterSuccess() {
        let announcer = RecordingAccessibilityAnnouncer()
        let center = BookclubToastCenter(announcer: announcer)
        let copy = BookclubCopy(language: .portugueseBR)

        center.show(copy.bookNoteDeleteFailed, isError: true)
        XCTAssertTrue(center.isError)
        XCTAssertEqual(center.message, copy.bookNoteDeleteFailed)

        center.show(copy.bookNoteDeleted)
        XCTAssertFalse(center.isError)
        XCTAssertEqual(announcer.messages, [copy.bookNoteDeleteFailed, copy.bookNoteDeleted])
    }
}
