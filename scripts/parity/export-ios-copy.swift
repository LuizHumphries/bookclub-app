#!/usr/bin/env swift

import Foundation

private struct Catalog: Encodable {
    let schemaVersion: Int
    let sourceOfTruth: String
    let generatedFrom: String
    let languages: [String]
    let count: Int
    let entries: [Entry]
}

private struct Entry: Encodable {
    let key: String
    let member: String
    let variant: Int
    let section: String
    let enUS: String
    let ptBR: String
    let sourceLine: Int
}

private struct RawEntry {
    let member: String
    let section: String
    let english: String
    let portuguese: String
    let sourceLine: Int
}

private enum ExportError: Error, CustomStringConvertible {
    case usage
    case malformed(String, Int)
    case noCopy

    var description: String {
        switch self {
        case .usage:
            return "usage: export-ios-copy.swift <BookclubCopy.swift> [output.json]"
        case let .malformed(message, line):
            return "line \(line): \(message)"
        case .noCopy:
            return "no BookclubCopy.localized calls were found"
        }
    }
}

private let declarationPattern = try! NSRegularExpression(
    pattern: #"^\s*(?:private\s+)?(?:var|func)\s+([A-Za-z_][A-Za-z0-9_]*)"#
)

private func capture(_ expression: NSRegularExpression, in line: String) -> String? {
    let range = NSRange(line.startIndex..<line.endIndex, in: line)
    guard let match = expression.firstMatch(in: line, range: range),
          let captured = Range(match.range(at: 1), in: line) else {
        return nil
    }
    return String(line[captured])
}

private func asciiWhitespace(_ byte: UInt8) -> Bool {
    byte == 0x20 || byte == 0x09 || byte == 0x0a || byte == 0x0d
}

private func decodedString(
    in bytes: [UInt8],
    startingAt start: Int,
    lineAtOffset: [Int]
) throws -> (String, Int) {
    guard start < bytes.count, bytes[start] == 0x22 else {
        throw ExportError.malformed("expected a Swift string literal", lineAtOffset[min(start, bytes.count - 1)])
    }

    var output: [UInt8] = []
    var index = start + 1

    while index < bytes.count {
        let byte = bytes[index]
        if byte == 0x22 {
            guard let value = String(bytes: output, encoding: .utf8) else {
                throw ExportError.malformed("copy is not valid UTF-8", lineAtOffset[index])
            }
            return (value, index + 1)
        }

        if byte != 0x5c {
            output.append(byte)
            index += 1
            continue
        }

        guard index + 1 < bytes.count else {
            throw ExportError.malformed("unterminated escape", lineAtOffset[index])
        }

        let escaped = bytes[index + 1]
        if escaped == 0x28 { // Swift interpolation: \(...)
            output.append(0x7b) // {
            index += 2
            var depth = 1
            var insideString = false
            var stringEscaped = false

            while index < bytes.count, depth > 0 {
                let expressionByte = bytes[index]
                if insideString {
                    if stringEscaped {
                        stringEscaped = false
                    } else if expressionByte == 0x5c {
                        stringEscaped = true
                    } else if expressionByte == 0x22 {
                        insideString = false
                    }
                } else if expressionByte == 0x22 {
                    insideString = true
                } else if expressionByte == 0x28 {
                    depth += 1
                } else if expressionByte == 0x29 {
                    depth -= 1
                    if depth == 0 {
                        break
                    }
                }

                output.append(expressionByte)
                index += 1
            }

            guard depth == 0 else {
                throw ExportError.malformed("unterminated Swift interpolation", lineAtOffset[index - 1])
            }
            output.append(0x7d) // }
            index += 1
            continue
        }

        switch escaped {
        case 0x22: output.append(0x22)
        case 0x5c: output.append(0x5c)
        case 0x6e: output.append(0x0a)
        case 0x72: output.append(0x0d)
        case 0x74: output.append(0x09)
        case 0x30: output.append(0x00)
        default:
            // Preserve an uncommon Swift escape rather than silently changing product copy.
            output.append(0x5c)
            output.append(escaped)
        }
        index += 2
    }

    throw ExportError.malformed("unterminated Swift string literal", lineAtOffset[start])
}

private func export(sourcePath: String) throws -> Catalog {
    let source = try String(contentsOfFile: sourcePath, encoding: .utf8)
    guard let copyStart = source.range(of: "struct BookclubCopy {")?.lowerBound,
          let localizedHelper = source.range(of: "private func localized(", range: copyStart..<source.endIndex)?.lowerBound else {
        throw ExportError.noCopy
    }

    let prefix = source[..<copyStart]
    let scopedSource = String(source[copyStart..<localizedHelper])
    let firstScopedLine = prefix.reduce(into: 1) { count, character in
        if character == "\n" { count += 1 }
    }

    var memberAtLine: [Int: String] = [:]
    var sectionAtLine: [Int: String] = [:]
    var currentMember = ""
    var currentSection = "Unsectioned"
    for (offset, lineSlice) in scopedSource.split(separator: "\n", omittingEmptySubsequences: false).enumerated() {
        let line = String(lineSlice)
        if let marker = line.range(of: "// MARK:") {
            currentSection = line[marker.upperBound...].trimmingCharacters(in: .whitespaces)
        }
        if let declaration = capture(declarationPattern, in: line), declaration != "localized" {
            currentMember = declaration
        }
        let absoluteLine = firstScopedLine + offset
        memberAtLine[absoluteLine] = currentMember
        sectionAtLine[absoluteLine] = currentSection
    }

    let bytes = Array(scopedSource.utf8)
    var lineAtOffset = Array(repeating: firstScopedLine, count: max(bytes.count, 1))
    var line = firstScopedLine
    for index in bytes.indices {
        lineAtOffset[index] = line
        if bytes[index] == 0x0a { line += 1 }
    }

    let needle = Array("localized(".utf8)
    var index = 0
    var rawEntries: [RawEntry] = []

    while index + needle.count <= bytes.count {
        guard Array(bytes[index..<(index + needle.count)]) == needle else {
            index += 1
            continue
        }

        let sourceLine = lineAtOffset[index]
        guard let member = memberAtLine[sourceLine], !member.isEmpty else {
            throw ExportError.malformed("localized copy is not owned by a BookclubCopy member", sourceLine)
        }

        var cursor = index + needle.count
        while cursor < bytes.count, asciiWhitespace(bytes[cursor]) { cursor += 1 }
        let (english, afterEnglish) = try decodedString(
            in: bytes,
            startingAt: cursor,
            lineAtOffset: lineAtOffset
        )

        cursor = afterEnglish
        while cursor < bytes.count, asciiWhitespace(bytes[cursor]) { cursor += 1 }
        guard cursor < bytes.count, bytes[cursor] == 0x2c else {
            throw ExportError.malformed("expected a comma between localized variants", sourceLine)
        }
        cursor += 1
        while cursor < bytes.count, asciiWhitespace(bytes[cursor]) { cursor += 1 }

        let (portuguese, afterPortuguese) = try decodedString(
            in: bytes,
            startingAt: cursor,
            lineAtOffset: lineAtOffset
        )

        rawEntries.append(
            RawEntry(
                member: member,
                section: sectionAtLine[sourceLine] ?? "Unsectioned",
                english: english,
                portuguese: portuguese,
                sourceLine: sourceLine
            )
        )
        index = afterPortuguese
    }

    guard !rawEntries.isEmpty else { throw ExportError.noCopy }

    let totals = Dictionary(grouping: rawEntries, by: \RawEntry.member).mapValues(\.count)
    var seen: [String: Int] = [:]
    let entries = rawEntries.map { raw -> Entry in
        let variant = (seen[raw.member] ?? 0) + 1
        seen[raw.member] = variant
        let key = totals[raw.member] == 1 ? raw.member : "\(raw.member).\(variant)"
        return Entry(
            key: key,
            member: raw.member,
            variant: variant,
            section: raw.section,
            enUS: raw.english,
            ptBR: raw.portuguese,
            sourceLine: raw.sourceLine
        )
    }

    return Catalog(
        schemaVersion: 1,
        sourceOfTruth: "app-ios/Bookclub/BookclubCopy",
        generatedFrom: "app-ios/Bookclub/BookclubCopy.swift",
        languages: ["en-US", "pt-BR"],
        count: entries.count,
        entries: entries
    )
}

do {
    let arguments = Array(CommandLine.arguments.dropFirst())
    guard (1...2).contains(arguments.count) else { throw ExportError.usage }

    let catalog = try export(sourcePath: arguments[0])
    let encoder = JSONEncoder()
    encoder.outputFormatting = [.prettyPrinted, .sortedKeys, .withoutEscapingSlashes]
    var data = try encoder.encode(catalog)
    data.append(0x0a)

    if arguments.count == 2 {
        try data.write(to: URL(fileURLWithPath: arguments[1]), options: .atomic)
    } else {
        FileHandle.standardOutput.write(data)
    }
} catch {
    FileHandle.standardError.write(Data("copy export failed: \(error)\n".utf8))
    exit(1)
}
