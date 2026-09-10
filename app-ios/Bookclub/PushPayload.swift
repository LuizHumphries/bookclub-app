import Foundation

/// The allow-listed deep-link carried by a visible Firebase notification. The server's
/// current notification functions still emit their original event names, so those names
/// are normalized here into the app's stable destinations.
enum PushDestination: Equatable, Sendable {
    case home
    case club(clubID: String)
    case clubBook(clubID: String, clubBookID: String)
    case userBook(userBookID: String)
}

struct PushPayload: Equatable, Sendable {
    let schemaVersion: Int
    let type: String
    let destination: PushDestination

    private static let allowedKeys: Set<String> = [
        "schemaVersion", "type", "clubId", "clubBookId", "userBookId",
        "personalAtRisk", "clubsAtRisk", "localDate"
    ]

    /// Parses both the versioned client envelope and the exact data envelopes currently
    /// emitted by the API's Inngest functions. Unknown fields, types, versions, and
    /// identifiers fail closed before any navigation is considered.
    static func parse(_ data: [String: String]) -> PushPayload? {
        guard allowedKeys.isSuperset(of: data.keys) else { return nil }

        if let rawVersion = data["schemaVersion"] {
            guard let version = Int(rawVersion), version == 1,
                  data.keys.contains("type") else { return nil }
            return parseVersioned(version: version, data: data)
        }

        switch data["type"] {
        case "new_club_book":
            guard Set(data.keys) == Set(["type", "clubId", "clubBookId"]),
                  let clubID = uuid(data["clubId"]),
                  let clubBookID = uuid(data["clubBookId"]) else {
                return nil
            }
            return PushPayload(schemaVersion: 1, type: "clubBook", destination: .clubBook(clubID: clubID, clubBookID: clubBookID))
        case "streak_at_risk":
            guard Set(data.keys) == Set(["type", "personalAtRisk", "clubsAtRisk", "localDate"]),
                  data["personalAtRisk"] == "true" || data["personalAtRisk"] == "false",
                  let clubCount = data["clubsAtRisk"],
                  !clubCount.isEmpty,
                  clubCount.allSatisfy(\.isNumber),
                  Int(clubCount) != nil,
                  validLocalDate(data["localDate"]) else {
                return nil
            }
            return PushPayload(schemaVersion: 1, type: "home", destination: .home)
        default:
            return nil
        }
    }

    private static func parseVersioned(version: Int, data: [String: String]) -> PushPayload? {
        switch data["type"] {
        case "home":
            guard Set(data.keys) == Set(["schemaVersion", "type"]) else { return nil }
            return PushPayload(schemaVersion: version, type: "home", destination: .home)
        case "club":
            guard Set(data.keys) == Set(["schemaVersion", "type", "clubId"]),
                  let clubID = uuid(data["clubId"]) else { return nil }
            return PushPayload(schemaVersion: version, type: "club", destination: .club(clubID: clubID))
        case "clubBook":
            guard Set(data.keys) == Set(["schemaVersion", "type", "clubId", "clubBookId"]),
                  let clubID = uuid(data["clubId"]),
                  let clubBookID = uuid(data["clubBookId"]) else { return nil }
            return PushPayload(schemaVersion: version, type: "clubBook", destination: .clubBook(clubID: clubID, clubBookID: clubBookID))
        case "userBook":
            guard Set(data.keys) == Set(["schemaVersion", "type", "userBookId"]),
                  let userBookID = uuid(data["userBookId"]) else { return nil }
            return PushPayload(schemaVersion: version, type: "userBook", destination: .userBook(userBookID: userBookID))
        default:
            return nil
        }
    }

    /// Firebase includes platform-owned keys beside the custom data. They are removed
    /// before the same strict parser handles a notification opened from the tray.
    static func parse(userInfo: [AnyHashable: Any]) -> PushPayload? {
        let customData = userInfo.reduce(into: [String: String]()) { result, entry in
            guard let key = entry.key as? String else { return }
            if isSystemKey(key) { return }
            guard let value = stringValue(entry.value) else {
                result[key] = "\u{0}"
                return
            }
            result[key] = value
        }
        return parse(customData)
    }

    private static func uuid(_ value: String?) -> String? {
        guard let value, UUID(uuidString: value) != nil else { return nil }
        return value
    }

    private static func validLocalDate(_ value: String?) -> Bool {
        guard let value, value.count == 10,
              value.enumerated().allSatisfy({ index, character in
                  index == 4 || index == 7 ? character == "-" : character.isNumber
              }) else { return false }
        let parts = value.split(separator: "-")
        guard parts.count == 3,
              let year = Int(parts[0]), let month = Int(parts[1]), let day = Int(parts[2]) else {
            return false
        }
        var components = DateComponents()
        components.calendar = Calendar(identifier: .gregorian)
        components.year = year
        components.month = month
        components.day = day
        guard let date = components.calendar?.date(from: components) else { return false }
        let resolved = components.calendar?.dateComponents([.year, .month, .day], from: date)
        return resolved?.year == year && resolved?.month == month && resolved?.day == day
    }

    private static func stringValue(_ value: Any) -> String? {
        switch value {
        case let string as String: return string
        case let number as NSNumber: return number.stringValue
        default: return nil
        }
    }

    private static func isSystemKey(_ key: String) -> Bool {
        key == "aps" || key == "from" || key == "collapse_key" || key == "message_type" ||
            key == "fcm_options" || key.hasPrefix("gcm.") || key.hasPrefix("google.")
    }
}
