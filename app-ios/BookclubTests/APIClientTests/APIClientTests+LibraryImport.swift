import XCTest
@testable import Bookclub

extension APIClientTests {
    func testGoodreadsMultipartUsesBenignFilenameAndDecodesAcceptedJSON() async throws {
        let token = InMemoryTokenStore(); try token.save("fixture-session")
        let client = try makeAuthService(tokenStore: token).apiClient
        let csv = Data("Title,Review\r\nSynthetic,\"full, private review\"".utf8)
        defer { MockURLProtocol.requestHandler = nil }
        MockURLProtocol.requestHandler = { request in
            XCTAssertEqual(request.httpMethod, "POST")
            XCTAssertEqual(request.url?.path, "/v1/imports")
            XCTAssertEqual(request.value(forHTTPHeaderField: "Authorization"), "Bearer fixture-session")
            XCTAssertFalse(request.httpShouldHandleCookies)
            let type = try XCTUnwrap(request.value(forHTTPHeaderField: "Content-Type"))
            XCTAssertTrue(type.hasPrefix("multipart/form-data; boundary="))
            let boundary = String(type.dropFirst("multipart/form-data; boundary=".count))
            var expected = Data("--\(boundary)\r\nContent-Disposition: form-data; name=\"file\"; filename=\"goodreads.csv\"\r\nContent-Type: text/csv\r\n\r\n".utf8)
            expected.append(csv); expected.append(Data("\r\n--\(boundary)--\r\n".utf8))
            XCTAssertEqual(MockURLProtocol.bodyData(for: request), expected)
            return (try Self.emptyResponse(for: request, status: 202), Data("""
            {"id":"job","source":"goodreads","status":"queued","totalRows":1,"processedRows":0,"importedRows":0,"skippedRows":0,"unmatchedRows":0,"failureCode":null,"createdAt":"2026-10-25T00:00:00Z","completedAt":null}
            """.utf8))
        }
        let result = try await client.uploadLibraryImport(data: csv, response: LibraryImportSnapshot.self)
        XCTAssertEqual(result.value.status, "queued")
    }
    func testMultipartAcceptedResponseIsDiscardedAfterBearerReplacement() async throws {
        let token = InMemoryTokenStore(); try token.save("old-session")
        let client = try makeAuthService(tokenStore: token).apiClient
        defer { MockURLProtocol.requestHandler = nil }
        MockURLProtocol.requestHandler = { request in
            try token.save("new-session")
            return (try Self.emptyResponse(for: request, status: 202), Data("not decoded".utf8))
        }
        do {
            _ = try await client.uploadLibraryImport(data: Data("Title\nSynthetic".utf8), response: LibraryImportSnapshot.self)
            XCTFail("A previous account's accepted job cannot publish")
        } catch is CancellationError {} catch { XCTFail("Expected session cancellation, got \(error)") }
        XCTAssertEqual(try token.read(), "new-session")
    }
    func testImportedPrivateReviewDecodesWithoutContentLengthOrTruncation() async throws {
        let text = String(repeating: "Full private review \"\\\n💜", count: 1000)
        let payload: [String: Any] = ["items": [["annotationId": "review", "ownerUserBookId": "book", "text": text,
            "visibility": "private", "clubBookIds": [], "createdAt": "2026-10-25T00:00:00Z", "updatedAt": "2026-10-25T00:00:00Z", "kind": "review"]],
            "page": 1, "limit": 1000, "hasNextPage": false]
        let data = try JSONSerialization.data(withJSONObject: payload)
        let client = try makeAuthService().apiClient
        defer { MockURLProtocol.requestHandler = nil }
        MockURLProtocol.requestHandler = { request in
            let response = try Self.emptyResponse(for: request, status: 200)
            XCTAssertNil(response.value(forHTTPHeaderField: "Content-Length"))
            return (response, data)
        }
        let annotations = try await UserBookService(client: client).listAnnotations(userBookId: "book")
        XCTAssertEqual(annotations.first?.text, text)
        XCTAssertEqual(annotations.first?.visibility, "private")
        XCTAssertEqual(annotations.first?.clubBookIds, [])
    }

}
