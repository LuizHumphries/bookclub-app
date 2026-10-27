import Foundation
import XCTest
@testable import Bookclub

@MainActor
final class ReadingGoalServiceTests: XCTestCase {
    func testGoalRequestsUseYearPagingAndTargetBooksContract() async throws {
        let configuration = URLSessionConfiguration.ephemeral
        configuration.protocolClasses = [MockURLProtocol.self]
        let tokens = InMemoryTokenStore()
        try tokens.save("reading-goal-test-token")
        let client = APIClient(
            baseURL: URL(string: "https://bookclub-api-staging.vercel.app")!,
            session: URLSession(configuration: configuration),
            tokenStore: tokens
        )
        let service = ReadingGoalService(client: client)
        var requests: [URLRequest] = []
        MockURLProtocol.asyncRequestHandler = nil
        MockURLProtocol.requestHandler = { request in
            requests.append(request)
            let response = HTTPURLResponse(
                url: request.url!,
                statusCode: 200,
                httpVersion: nil,
                headerFields: ["Content-Type": "application/json"]
            )!
            return (
                response,
                Data(#"{"year":2026,"targetBooks":24,"finishedCount":0,"pace":null,"reachedAt":null,"plannedAndFinished":0,"goalBooks":[{"userBookId":"u1","bookId":"b1","title":"A","coverImageUrl":null,"finishedInGoalYear":true}],"finishedBooks":{"items":[],"page":1,"limit":20,"hasNextPage":false},"plannedBooks":{"items":[],"page":1,"limit":20,"hasNextPage":false}}"#.utf8)
            )
        }
        defer { MockURLProtocol.requestHandler = nil }

        let firstPage = try await service.getGoal(year: 2026, page: 1)
        let nextPage = try await service.getGoal(year: 2026, page: 2)
        let saved = try await service.putGoal(year: 2026, targetBooks: 24, selectedBookIds: nil)
        let selected = try await service.putGoal(year: 2026, targetBooks: 24, selectedBookIds: ["u1"])

        XCTAssertEqual(firstPage.targetBooks, 24)
        XCTAssertEqual(nextPage.targetBooks, 24)
        XCTAssertEqual(saved.targetBooks, 24)
        XCTAssertEqual(selected.goalBooks?.first?.userBookId, "u1")
        XCTAssertEqual(selected.goalBooks?.first?.finishedInGoalYear, true)
        XCTAssertEqual(requests.count, 4)
        XCTAssertEqual(requests[0].httpMethod, "GET")
        XCTAssertEqual(requests[0].url?.path, "/v1/reading-goals/2026")
        XCTAssertNil(requests[0].url?.query)
        XCTAssertEqual(requests[1].httpMethod, "GET")
        XCTAssertEqual(requests[1].url?.path, "/v1/reading-goals/2026")
        XCTAssertEqual(requests[1].url?.query, "page=2")
        XCTAssertEqual(requests[2].httpMethod, "PUT")
        XCTAssertEqual(requests[2].url?.path, "/v1/reading-goals/2026")
        let body = try XCTUnwrap(MockURLProtocol.bodyData(for: requests[2]))
        let object = try XCTUnwrap(JSONSerialization.jsonObject(with: body) as? [String: Any])
        XCTAssertEqual(Set(object.keys), ["targetBooks"])
        XCTAssertEqual(object["targetBooks"] as? Int, 24)
        let selectedBody = try XCTUnwrap(MockURLProtocol.bodyData(for: requests[3]))
        let selectedObject = try XCTUnwrap(JSONSerialization.jsonObject(with: selectedBody) as? [String: Any])
        XCTAssertEqual(Set(selectedObject.keys), ["selectedBookIds"])
        XCTAssertEqual(selectedObject["selectedBookIds"] as? [String], ["u1"])
    }
}
