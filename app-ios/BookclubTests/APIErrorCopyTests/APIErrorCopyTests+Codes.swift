import Foundation
import XCTest
@testable import Bookclub

extension APIErrorCopyTests {
    func testEveryContractAPIErrorCodeHasBilingualLocalizedCopy() {
        let fallback = "fallback"
        let english = BookclubCopy(language: .englishUS)
        let portuguese = BookclubCopy(language: .portugueseBR)

        for code in APIErrorCode.knownValues {
            let englishMessage = english.apiErrorMessage(code: code, fallback: fallback)
            let portugueseMessage = portuguese.apiErrorMessage(code: code, fallback: fallback)

            XCTAssertNotEqual(englishMessage, fallback, code)
            XCTAssertNotEqual(portugueseMessage, fallback, code)
            XCTAssertNotEqual(englishMessage, english.apiErrorUnknown, code)
            XCTAssertNotEqual(portugueseMessage, portuguese.apiErrorUnknown, code)
            XCTAssertFalse(englishMessage.contains(code), code)
            XCTAssertFalse(portugueseMessage.contains(code), code)
            XCTAssertNotEqual(englishMessage, portugueseMessage, code)
        }
    }

    func testUnknownAndMissingAPIErrorCodesUseSafeLocalizedFallbacks() {
        let fallback = "fallback"
        let english = BookclubCopy(language: .englishUS)
        let portuguese = BookclubCopy(language: .portugueseBR)

        XCTAssertEqual(english.apiErrorMessage(code: nil, fallback: fallback), fallback)
        XCTAssertEqual(portuguese.apiErrorMessage(code: nil, fallback: fallback), fallback)
        let unknownEnglish = english.apiErrorMessage(code: "FUTURE_CODE", fallback: fallback)
        let unknownPortuguese = portuguese.apiErrorMessage(code: "FUTURE_CODE", fallback: fallback)
        XCTAssertNotEqual(unknownEnglish, fallback)
        XCTAssertNotEqual(unknownPortuguese, fallback)
        XCTAssertEqual(unknownEnglish, english.apiErrorUnknown)
        XCTAssertEqual(unknownPortuguese, portuguese.apiErrorUnknown)
    }
}
