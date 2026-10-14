import SwiftUI

internal func homeGreetingText(copy: BookclubCopy, readings: [LibraryBook], hour: Int) -> String {
    if let activeReading = readings.first(where: { $0.status == .reading || $0.status == .paused }) {
        return copy.homeGreetingResume(activeReading.title)
    }
    return copy.homeGreeting(at: hour)
}
