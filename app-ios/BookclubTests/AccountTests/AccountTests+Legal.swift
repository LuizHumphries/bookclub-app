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
        XCTAssertEqual(configuration.privacyPolicyURL(for: .englishUS)?.absoluteString, "https://bookclub.example/privacy")
        XCTAssertEqual(configuration.termsURL(for: .englishUS)?.absoluteString, "https://bookclub.example/terms")
        let supportURL = try XCTUnwrap(configuration.supportURL)
        let components = try XCTUnwrap(URLComponents(url: supportURL, resolvingAgainstBaseURL: false))
        XCTAssertEqual(components.scheme, "mailto")
        XCTAssertEqual(components.path, "support@bookclub.example")
        XCTAssertNil(components.query)
    }

    func testLegalAccessLocalizesCanonicalAPIDocumentsAndKeepsTermsVersion() throws {
        let historicalVersion = "705e194f066bb38f2dfadf89d33183d4d1b1fde81dbc2492a32de9c1b5efdc90"
        let configuration = LegalAccessConfiguration(infoDictionary: [
            "API_BASE_URL": "https://api.bookclub.example/v1",
            "BOOKCLUB_PRIVACY_POLICY_URL": "https://api.bookclub.example/privacy",
            "BOOKCLUB_TERMS_URL": "https://api.bookclub.example/terms?version=\(historicalVersion)"
        ])

        XCTAssertEqual(
            configuration.privacyPolicyURL(for: .portugueseBR)?.absoluteString,
            "https://api.bookclub.example/privacy"
        )
        XCTAssertEqual(
            configuration.privacyPolicyURL(for: .englishUS)?.absoluteString,
            "https://api.bookclub.example/privacy/en"
        )
        XCTAssertEqual(
            configuration.termsURL(for: .portugueseBR)?.absoluteString,
            "https://api.bookclub.example/terms?version=\(historicalVersion)"
        )
        XCTAssertEqual(
            configuration.termsURL(for: .englishUS)?.absoluteString,
            "https://api.bookclub.example/terms/en?version=\(historicalVersion)"
        )

        let englishDefaults = LegalAccessConfiguration(infoDictionary: [
            "API_BASE_URL": "https://api.bookclub.example",
            "BOOKCLUB_PRIVACY_POLICY_URL": "https://api.bookclub.example/privacy/en",
            "BOOKCLUB_TERMS_URL": "https://api.bookclub.example/terms/en?version=\(historicalVersion)"
        ])
        XCTAssertEqual(
            englishDefaults.privacyPolicyURL(for: .portugueseBR)?.absoluteString,
            "https://api.bookclub.example/privacy"
        )
        XCTAssertEqual(
            englishDefaults.termsURL(for: .portugueseBR)?.absoluteString,
            "https://api.bookclub.example/terms?version=\(historicalVersion)"
        )
    }

    func testLegalAccessPreservesCustomDestinationsAndFailsClosedWithoutConfiguration() throws {
        let custom = LegalAccessConfiguration(infoDictionary: [
            "API_BASE_URL": "https://api.bookclub.example",
            "BOOKCLUB_PRIVACY_POLICY_URL": "https://legal.bookclub.example/privacy",
            "BOOKCLUB_TERMS_URL": "https://api.bookclub.example/legal/terms"
        ])
        XCTAssertEqual(
            custom.privacyPolicyURL(for: .englishUS)?.absoluteString,
            "https://legal.bookclub.example/privacy"
        )
        XCTAssertEqual(
            custom.termsURL(for: .englishUS)?.absoluteString,
            "https://api.bookclub.example/legal/terms"
        )

        let differentPort = LegalAccessConfiguration(infoDictionary: [
            "API_BASE_URL": "https://api.bookclub.example:8443",
            "BOOKCLUB_PRIVACY_POLICY_URL": "https://api.bookclub.example/privacy"
        ])
        XCTAssertEqual(
            differentPort.privacyPolicyURL(for: .englishUS)?.absoluteString,
            "https://api.bookclub.example/privacy"
        )

        let missing = LegalAccessConfiguration(infoDictionary: ["API_BASE_URL": "https://api.bookclub.example"])
        XCTAssertNil(missing.privacyPolicyURL(for: .englishUS))
        XCTAssertNil(missing.termsURL(for: .portugueseBR))
    }

    func testLegalAccessRejectsMissingUnexpandedOrPrivateDestinations() {
        let encodedVersionDelimiter =
            "https://bookclub.example/terms?version%3D" + String(repeating: "a", count: 64)
        for value in [
            "", "$(BOOKCLUB_PRIVACY_POLICY_URL)", "http://bookclub.example/privacy",
            "file:///private/privacy.html", "javascript:alert(1)",
            "https://name:password@bookclub.example/privacy",
            "https://bookclub.example/privacy?token=secret",
            "https://bookclub.example/terms?version=not-a-sha256",
            encodedVersionDelimiter,
            "https://bookclub.example/terms?version=aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa&draft=true",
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

        let versionedTerms = LegalAccessConfiguration(infoDictionary: [
            "BOOKCLUB_TERMS_URL": "https://bookclub.example/terms?version=705e194f066bb38f2dfadf89d33183d4d1b1fde81dbc2492a32de9c1b5efdc90"
        ])
        XCTAssertEqual(
            versionedTerms.termsURL?.query,
            "version=705e194f066bb38f2dfadf89d33183d4d1b1fde81dbc2492a32de9c1b5efdc90"
        )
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
