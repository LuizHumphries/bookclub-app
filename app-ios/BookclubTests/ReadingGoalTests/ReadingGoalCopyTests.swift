import XCTest
@testable import Bookclub

final class ReadingGoalCopyTests: XCTestCase {
    private let english = BookclubCopy(language: .englishUS)
    private let portuguese = BookclubCopy(language: .portugueseBR)

    func testPaceIsAPlainFactInBothLanguages() {
        XCTAssertEqual(english.readingGoalPace(difference: 3, expected: 9), "3 ahead of pace")
        XCTAssertEqual(portuguese.readingGoalPace(difference: 3, expected: 9), "3 à frente do ritmo")
        XCTAssertEqual(english.readingGoalPace(difference: 0, expected: 9), "On pace")
        XCTAssertEqual(portuguese.readingGoalPace(difference: 0, expected: 9), "No ritmo")
    }

    func testBelowPaceNeverUsesLossOrShameWords() {
        let sentence = english.readingGoalPace(difference: -4, expected: 9)
        XCTAssertEqual(sentence, "Pace so far: 9 books")
        for word in ["behind", "late", "miss", "fail", "lag"] {
            XCTAssertFalse(sentence.lowercased().contains(word))
        }
        XCTAssertFalse(portuguese.readingGoalPace(difference: -4, expected: 9).lowercased().contains("atras"))
    }

    func testReachedStateIsCalm() {
        XCTAssertEqual(english.readingGoalReached, "Goal reached")
        XCTAssertEqual(portuguese.readingGoalReached, "Meta alcançada")
        XCTAssertFalse(english.readingGoalReached.contains("!"))
    }

    func testPlannedYearCopyExistsInBothLanguages() {
        XCTAssertEqual(english.plannedYearAction, "Read in…")
        XCTAssertEqual(portuguese.plannedYearAction, "Ler em…")
    }
}
