import Foundation
import OSLog
import Security

struct PendingMutationIntentDescriptor: Equatable, Sendable {
    let operation: String
    let target: String
    let payload: String?
    let classification: PendingMutationFieldClassification

    init(
        operation: String,
        target: String,
        payload: String? = nil,
        classification: PendingMutationFieldClassification = .safe
    ) {
        self.operation = operation
        self.target = target
        self.payload = payload
        self.classification = classification
    }

    static func sensitive(operation: String, target: String, payload: String? = nil) -> Self {
        Self(operation: operation, target: target, payload: payload, classification: .sensitive)
    }

    /// The Library's legacy key format is deliberately classified here, at the persistence
    /// boundary. Free-form notes are sensitive; identifiers, enum actions, pages, and numeric
    /// ratings are safe and are retained exactly for a restartable retry.
    static func library(key: String) -> Self? {
        let parts = key.split(separator: ":", maxSplits: 2, omittingEmptySubsequences: false)
        guard parts.count >= 2 else { return nil }
        switch parts[0] {
        case "reading-start":
            guard parts.count == 2 || parts.count == 3 else { return nil }
            return Self(
                operation: "reading.start",
                target: String(parts[1]),
                payload: parts.count == 3 ? String(parts[2]) : nil
            )
        case "reading-progress":
            guard parts.count == 3 else { return nil }
            return Self(operation: "reading.progress", target: String(parts[1]), payload: String(parts[2]))
        case "reading-transition":
            guard parts.count == 3 else { return nil }
            return Self(operation: "reading.transition", target: String(parts[1]), payload: String(parts[2]))
        case "reading-delete":
            return Self(operation: "reading.delete", target: String(parts[1]))
        case "user-book-rating":
            guard parts.count == 3 else { return nil }
            return Self(operation: "user-book.rating", target: String(parts[1]), payload: String(parts[2]))
        case "user-book-planned-year":
            guard parts.count == 3 else { return nil }
            return Self(operation: "user-book.planned-year", target: String(parts[1]), payload: String(parts[2]))
        case "user-book-notes":
            guard parts.count == 3 else { return nil }
            return Self.sensitive(operation: "user-book.notes", target: String(parts[1]), payload: String(parts[2]))
        case "user-book-annotation-create":
            guard parts.count == 3 else { return nil }
            return Self.sensitive(
                operation: "user-book.annotation.create",
                target: String(parts[1]),
                payload: String(parts[2])
            )
        case "user-book-annotation-update":
            guard parts.count == 3 else { return nil }
            return Self.sensitive(
                operation: "user-book.annotation.update",
                target: String(parts[1]),
                payload: String(parts[2])
            )
        case "user-book-annotation-delete":
            guard parts.count == 3 else { return nil }
            return Self(
                operation: "user-book.annotation.delete",
                target: String(parts[1]),
                payload: String(parts[2])
            )
        case "user-book-page-reaction-create":
            guard parts.count == 3 else { return nil }
            return Self.sensitive(
                operation: "user-book.page-reaction.create",
                target: String(parts[1]),
                payload: String(parts[2])
            )
        case "user-book-page-reaction-update":
            guard parts.count == 3 else { return nil }
            return Self.sensitive(
                operation: "user-book.page-reaction.update",
                target: String(parts[1]),
                payload: String(parts[2])
            )
        case "user-book-page-reaction-delete":
            guard parts.count == 3 else { return nil }
            return Self(
                operation: "user-book.page-reaction.delete",
                target: String(parts[1]),
                payload: String(parts[2])
            )
        case "club-page-reaction-create":
            guard parts.count == 3 else { return nil }
            return Self.sensitive(
                operation: "club.page-reaction.create",
                target: String(parts[1]),
                payload: String(parts[2])
            )
        case "club-page-reaction-update":
            guard parts.count == 3 else { return nil }
            return Self.sensitive(
                operation: "club.page-reaction.update",
                target: String(parts[1]),
                payload: String(parts[2])
            )
        case "club-page-reaction-delete":
            guard parts.count == 3 else { return nil }
            return Self(
                operation: "club.page-reaction.delete",
                target: String(parts[1]),
                payload: String(parts[2])
            )
        case "user-book-delete":
            return Self(operation: "user-book.delete", target: String(parts[1]))
        default:
            return nil
        }
    }

    static func searchAdd(itemID: String, externalID: String) -> Self {
        Self(operation: "user-book.add", target: itemID, payload: externalID)
    }
}
