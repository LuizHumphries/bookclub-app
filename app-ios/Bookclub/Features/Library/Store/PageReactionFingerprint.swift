import CryptoKit
import Foundation

// MARK: - Presentation models
//
// What the screens draw. The API keeps a reader's copy of a book (rating, annotations) apart
// from their progress through it (status, page); every screen here wants one thing. The
// join happens once, in the store, and LibraryBook is the result.

func pageReactionFingerprint(_ content: PageReactionContent?) -> String {
    guard let content, let data = try? JSONEncoder().encode(content) else { return "none" }
    return Data(SHA256.hash(data: data)).map { String(format: "%02x", $0) }.joined()
}
