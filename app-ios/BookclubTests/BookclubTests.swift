import XCTest
@testable import Bookclub

final class BookclubTests: XCTestCase {
    func testConfigurationReadsAPIBaseURL() throws {
        let configuration = try AppConfiguration(infoDictionary: [
            "API_BASE_URL": "https://example.com"
        ])

        XCTAssertEqual(configuration.apiBaseURL.absoluteString, "https://example.com")
    }

    func testConfigurationRejectsMissingAPIBaseURL() {
        XCTAssertThrowsError(try AppConfiguration(infoDictionary: [:])) { error in
            XCTAssertEqual(error as? AppConfigurationError, .missingAPIBaseURL)
        }
    }

    func testConfigurationRejectsNonHTTPURL() {
        XCTAssertThrowsError(try AppConfiguration(infoDictionary: [
            "API_BASE_URL": "ftp://example.com"
        ])) { error in
            XCTAssertEqual(
                error as? AppConfigurationError,
                .invalidAPIBaseURL("ftp://example.com")
            )
        }
    }
}
