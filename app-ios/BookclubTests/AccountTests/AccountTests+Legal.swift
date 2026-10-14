import Foundation
import XCTest
@testable import Bookclub

extension AccountTests {
    func testLegalAccessUsesConfiguredPublicDestinations() throws {
        let configuration = LegalAccessConfiguration(infoDictionary: [
            "BOOKCLUB_PRIVACY_POLICY_URL": "https://bookclub.example/privacy",
            "BOOKCLUB_TERMS_URL": "https://bookclub.example/terms",
            "BOOKCLUB_SUPPORT_EMAIL": "support@bookclub.example"
        ])

        XCTAssertEqual(configuration.privacyPolicyURL?.absoluteString, "https://bookclub.example/privacy")
        XCTAssertEqual(configuration.termsURL?.absoluteString, "https://bookclub.example/terms")
        let supportURL = try XCTUnwrap(configuration.supportURL)
        let components = try XCTUnwrap(URLComponents(url: supportURL, resolvingAgainstBaseURL: false))
        XCTAssertEqual(components.scheme, "mailto")
        XCTAssertEqual(components.path, "support@bookclub.example")
        XCTAssertNil(components.query)
    }

    func testLegalAccessRejectsMissingUnexpandedOrPrivateDestinations() {
        for value in [
            "", "$(BOOKCLUB_PRIVACY_POLICY_URL)", "http://bookclub.example/privacy",
            "file:///private/privacy.html", "javascript:alert(1)",
            "https://name:password@bookclub.example/privacy",
            "https://bookclub.example/privacy?token=secret",
            "https://bookclub.example/privacy#draft", "https:///privacy"
        ] {
            let configuration = LegalAccessConfiguration(infoDictionary: [
                "BOOKCLUB_PRIVACY_POLICY_URL": value,
                "BOOKCLUB_TERMS_URL": value
            ])
            XCTAssertNil(configuration.privacyPolicyURL, "Unexpected privacy destination for \(value)")
            XCTAssertNil(configuration.termsURL, "Unexpected terms destination for \(value)")
        }
        let missing = LegalAccessConfiguration(infoDictionary: [:])
        XCTAssertNil(missing.privacyPolicyURL)
        XCTAssertNil(missing.termsURL)
        XCTAssertNil(missing.supportURL)
    }

    func testLegalSupportRejectsInjectedRecipientsAndMessageHeaders() {
        for value in [
            "", "$(BOOKCLUB_SUPPORT_EMAIL)", "not-an-email", "@bookclub.example",
            "support@bookclub.example?bcc=someone@else.example",
            "support@bookclub.example#fragment", "support@bookclub.example\r\nBcc: other@else.example",
            "support@bookclub.example,other@else.example",
            "support@bookclub.example;other@else.example",
            "support,other@bookclub.example", "support:other@bookclub.example",
            "support@bookclub.example."
        ] {
            let configuration = LegalAccessConfiguration(infoDictionary: ["BOOKCLUB_SUPPORT_EMAIL": value])
            XCTAssertNil(configuration.supportURL, "Unexpected support URL for \(value)")
        }
    }
}
