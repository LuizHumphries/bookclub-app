import Foundation
import XCTest
@testable import Bookclub

extension AppConfigurationTests {
    func testConfigurationReadsAPIBaseURL() throws {
        let configuration = try AppConfiguration(infoDictionary: [
            "API_BASE_URL": "https://api.example.com",
            "APP_LINK_BASE_URL": "https://links.example.com"
        ])

        XCTAssertEqual(configuration.apiBaseURL.absoluteString, "https://api.example.com")
        XCTAssertEqual(configuration.appLinkBaseURL.absoluteString, "https://links.example.com")
    }

    func testConfigurationRejectsMissingAPIBaseURL() {
        XCTAssertThrowsError(try AppConfiguration(infoDictionary: [:])) { error in
            XCTAssertEqual(error as? AppConfigurationError, .missingAPIBaseURL)
        }
    }

    func testConfigurationRejectsNonHTTPURL() {
        XCTAssertThrowsError(try AppConfiguration(infoDictionary: [
            "API_BASE_URL": "ftp://example.com",
            "APP_LINK_BASE_URL": "https://links.example.com"
        ])) { error in
            XCTAssertEqual(
                error as? AppConfigurationError,
                .invalidAPIBaseURL("ftp://example.com")
            )
        }
    }

    func testConfigurationRejectsMissingAppLinkBaseURL() {
        XCTAssertThrowsError(try AppConfiguration(infoDictionary: [
            "API_BASE_URL": "https://api.example.com"
        ])) { error in
            XCTAssertEqual(error as? AppConfigurationError, .missingAppLinkBaseURL)
        }
    }

    func testConfigurationRejectsUntrustedAppLinkBaseURL() {
        for value in [
            "http://links.example.com",
            "https:///invite",
            "https://user:password@links.example.com",
            "https://links.example.com/invite?token=secret",
            "https://links.example.com/#fragment"
        ] {
            XCTAssertThrowsError(try AppConfiguration(infoDictionary: [
                "API_BASE_URL": "https://api.example.com",
                "APP_LINK_BASE_URL": value
            ])) { error in
                XCTAssertEqual(error as? AppConfigurationError, .invalidAppLinkBaseURL(value))
            }
        }
    }

    func testConfigurationAllowsAnAppLinkBasePathWhileTrustingItsAuthority() throws {
        let configuration = try AppConfiguration(infoDictionary: [
            "API_BASE_URL": "https://api.example.com",
            "APP_LINK_BASE_URL": "https://links.example.com/auth"
        ])

        XCTAssertEqual(configuration.appLinkBaseURL.absoluteString, "https://links.example.com/auth")
        XCTAssertEqual(
            AppDeepLink(
                url: URL(string: "https://links.example.com/invite?token=invite-token-aaaaaaaaaaaaaaaaaaaa")!,
                allowedHTTPSBaseURL: configuration.appLinkBaseURL
            ),
            .clubInvitation(token: "invite-token-aaaaaaaaaaaaaaaaaaaa")
        )
    }
}
