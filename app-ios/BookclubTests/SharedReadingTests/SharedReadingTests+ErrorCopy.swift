import Foundation
import XCTest
@testable import Bookclub

extension SharedReadingTests {
    func testSharedReadingCompletionCopyAndTransitionAreLocalized() {
        let english = BookclubCopy(language: .englishUS)
        let portuguese = BookclubCopy(language: .portugueseBR)

        XCTAssertEqual(english.sharedReadingCompletionTitle, "You finished together")
        XCTAssertEqual(portuguese.sharedReadingCompletionTitle, "Vocês concluíram juntos")
        XCTAssertEqual(english.sharedReadingCompletionDone, "Done")
        XCTAssertEqual(portuguese.sharedReadingCompletionDone, "Concluído")
        XCTAssertTrue(sharedReadingDidFinalize(previousState: .active, currentState: .finalized))
        XCTAssertTrue(sharedReadingDidFinalize(previousState: .unknown("future"), currentState: .finalized))
        XCTAssertFalse(sharedReadingDidFinalize(previousState: .finalized, currentState: .finalized))
        XCTAssertFalse(sharedReadingDidFinalize(previousState: .scheduled, currentState: .active))
    }

    func testSharedReadingUpdateErrorMessageUsesLocalizedCodeCopy() {
        let error = APIClientError.http(
            status: 409,
            code: APIErrorCode(rawValue: "SHARED_READING_ROUND_GATE_OPEN"),
            message: "Every remaining Club Reading must be Read or Abandoned before early finalization."
        )
        let copy = BookclubCopy(language: .englishUS)

        XCTAssertEqual(
            sharedReadingUpdateErrorMessage(
                error,
                copy: copy,
                fallback: copy.sharedReadingUpdateFailed
            ),
            copy.apiErrorRoundGateOpen
        )
    }

    func testSharedReadingUpdateErrorMessageUsesLocalizedCodeCopyWhenServerReasonIsBlank() {
        let error = APIClientError.http(
            status: 409,
            code: APIErrorCode(rawValue: "SHARED_READING_ROUND_GATE_OPEN"),
            message: "  \n"
        )
        let copy = BookclubCopy(language: .portugueseBR)

        XCTAssertEqual(
            sharedReadingUpdateErrorMessage(
                error,
                copy: copy,
                fallback: copy.sharedReadingUpdateFailed
            ),
            copy.apiErrorRoundGateOpen
        )
    }
}
