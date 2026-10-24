import XCTest
@testable import Bookclub

@MainActor
final class AgeGateTests: XCTestCase {
    private func decodeAge(_ json: String) throws -> AccountAge {
        try JSONDecoder().decode(AccountAgeEnvelope.self, from: Data(#"{"age":\#(json)}"#.utf8)).age
    }

    func testAgeDecodesRequiredAndComplete() throws {
        let required = try decodeAge(#"{"ageStatus":"required","ageBand":"unknown","ageAssurance":null,"canPurchase":false,"purchaseBlockReason":"age_required"}"#)
        XCTAssertTrue(required.requiresBirthDate)
        XCTAssertFalse(required.isMinor)
        XCTAssertNil(required.ageAssurance)

        let minor = try decodeAge(#"{"ageStatus":"complete","ageBand":"16_17","ageAssurance":"self_declared","canPurchase":false,"purchaseBlockReason":"not_adult"}"#)
        XCTAssertFalse(minor.requiresBirthDate)
        XCTAssertTrue(minor.isMinor)
        XCTAssertEqual(minor.purchaseBlockReason, "not_adult")
    }

    private func signUp(year: Int?, month: Int?) throws -> [String: Any] {
        let request = SignUpRequest(
            name: "A", email: "a@b.co", password: "x", confirmPassword: "x",
            acceptedTerms: true, acceptedTermsVersion: "1", termsSource: "ios",
            termsAppVersion: nil, termsBuildNumber: nil, termsLocale: "en-US",
            birthYear: year, birthMonth: month
        )
        let data = try JSONEncoder().encode(request)
        return try XCTUnwrap(JSONSerialization.jsonObject(with: data) as? [String: Any])
    }

    func testSignUpSendsBirthMonthOnlyAsAPair() throws {
        let both = try signUp(year: 2000, month: 5)
        XCTAssertEqual(both["birthYear"] as? Int, 2000)
        XCTAssertEqual(both["birthMonth"] as? Int, 5)
        XCTAssertNil(try signUp(year: 2000, month: nil)["birthYear"])
        XCTAssertNil(try signUp(year: nil, month: nil)["birthMonth"])
    }

    func testEngagementSettingsDefaultToAdultValuesWhenFieldsAreAbsent() throws {
        let json = #"{"timeZone":"UTC","streakReminderEnabled":true,"streakReminderLocalHour":20,"newClubBookNotificationsEnabled":true,"lastPresentedChangelogSequence":0}"#
        let settings = try JSONDecoder().decode(EngagementSettings.self, from: Data(json.utf8))
        XCTAssertTrue(settings.leaderboardParticipationEnabled)
        XCTAssertFalse(settings.quietHoursEnabled)
    }

    func testEngagementSettingsReadServerProtections() throws {
        let json = #"{"timeZone":"UTC","streakReminderEnabled":true,"streakReminderLocalHour":20,"newClubBookNotificationsEnabled":true,"lastPresentedChangelogSequence":0,"leaderboardParticipationEnabled":false,"quietHoursEnabled":true}"#
        let settings = try JSONDecoder().decode(EngagementSettings.self, from: Data(json.utf8))
        XCTAssertFalse(settings.leaderboardParticipationEnabled)
        XCTAssertTrue(settings.quietHoursEnabled)
    }

    func testSignalIsAskedOnlyForSelfDeclaredAdults() {
        let coordinator = AgeSignalCoordinator(provider: StubProvider(result: nil))
        func age(_ status: String, _ band: String, _ assurance: String?) -> AccountAge {
            AccountAge(ageStatus: status, ageBand: band, ageAssurance: assurance, canPurchase: false, purchaseBlockReason: nil)
        }
        XCTAssertTrue(coordinator.shouldAsk(age: age("complete", "18_plus", "self_declared"), accountID: "u1"))
        XCTAssertFalse(coordinator.shouldAsk(age: age("complete", "18_plus", "store_signal_adult"), accountID: "u1"))
        XCTAssertFalse(coordinator.shouldAsk(age: age("complete", "16_17", "self_declared"), accountID: "u1"))
        XCTAssertFalse(coordinator.shouldAsk(age: age("required", "unknown", nil), accountID: "u1"))
        XCTAssertFalse(coordinator.shouldAsk(age: nil, accountID: "u1"))
        XCTAssertFalse(coordinator.shouldAsk(age: age("complete", "18_plus", "self_declared"), accountID: nil))
    }

    func testUnavailableProviderReportsNoSignal() async {
        let result = await StubProvider(result: nil).requestAdultSignal()
        XCTAssertNil(result)
    }

    func testBirthStepNeedsBothValuesAndClearsOnReset() {
        let model = AccountViewModel(authService: nil)
        model.birthMonth = 3
        model.completeBirthStep()
        XCTAssertFalse(model.birthStepCompleted)
        model.birthYear = 1990
        model.completeBirthStep()
        XCTAssertTrue(model.birthStepCompleted)
        model.reset()
        XCTAssertNil(model.birthMonth)
        XCTAssertNil(model.birthYear)
        XCTAssertFalse(model.birthStepCompleted)
    }
}

private struct StubProvider: AgeSignalProviding {
    let result: AgeSignalResult?
    func requestAdultSignal() async -> AgeSignalResult? { result }
}
