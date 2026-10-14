import Foundation
import UIKit

/// Pure text and media rules of the composer: scalar limits, single-emoji detection, MIME
/// sniffing and photo normalization to an API-accepted payload (<= 1 MB).
enum PageReactionComposerMedia {
    static func limitedToUnicodeScalars(_ value: String, limit: Int) -> String {
        var result = ""
        var count = 0
        for character in value {
            let scalarCount = character.unicodeScalars.count
            guard count + scalarCount <= limit else { break }
            result.append(character)
            count += scalarCount
        }
        return result
    }
    static func isSingleRGIEmoji(_ value: String) -> Bool {
        guard value.count == 1, let character = value.first else { return false }
        let scalars = character.unicodeScalars
        guard scalars.contains(where: { $0.properties.isEmoji }) else { return false }
        return scalars.count > 1 || scalars.first?.properties.isEmojiPresentation == true
    }

    static func normalizedPhoto(_ data: Data) -> (data: Data, mime: String, kind: PageReactionComposerMediaKind)? {
        let detectedMIME = detectedImageMIME(data)
        if detectedMIME == "image/gif" {
            return data.count <= 1_000_000 ? (data, "image/gif", .gif) : nil
        }
        if data.count <= 1_000_000,
           let detectedMIME,
           detectedMIME == "image/jpeg" || detectedMIME == "image/png" || detectedMIME == "image/webp" {
            return (data, detectedMIME, .image)
        }
        // The API accepts jpeg/png/webp/gif. PhotosPicker commonly supplies HEIC, so normalize
        // that valid image to JPEG instead of sending bytes with a misleading MIME type. Large
        // JPEG/PNG selections follow this path too, so the size limit is applied to the final
        // encoded payload rather than rejecting an otherwise usable camera photo up front.
        guard let image = UIImage(data: data),
              let jpeg = boundedJPEGData(image) else { return nil }
        return jpeg.count <= 1_000_000 ? (jpeg, "image/jpeg", .image) : nil
    }

    static func detectedImageMIME(_ data: Data) -> String? {
        if data.count >= 6 {
            let header = String(decoding: data.prefix(6), as: UTF8.self)
            if header == "GIF87a" || header == "GIF89a" { return "image/gif" }
        }
        if data.starts(with: [0xFF, 0xD8, 0xFF]) { return "image/jpeg" }
        if data.starts(with: [0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A]) { return "image/png" }
        if data.count >= 12,
           String(decoding: data.prefix(4), as: UTF8.self) == "RIFF",
           String(decoding: data[8..<12], as: UTF8.self) == "WEBP" {
            return "image/webp"
        }
        return nil
    }

    private static func boundedJPEGData(_ image: UIImage) -> Data? {
        var candidate = image
        let maximumDimension: CGFloat = 2048
        let largestSide = max(image.size.width, image.size.height)
        if largestSide > maximumDimension {
            let scale = maximumDimension / largestSide
            let size = CGSize(width: image.size.width * scale, height: image.size.height * scale)
            candidate = UIGraphicsImageRenderer(size: size).image { _ in
                image.draw(in: CGRect(origin: .zero, size: size))
            }
        }
        var quality: CGFloat = 0.82
        while quality >= 0.36 {
            if let data = candidate.jpegData(compressionQuality: quality), data.count <= 1_000_000 {
                return data
            }
            quality -= 0.08
        }
        return candidate.jpegData(compressionQuality: 0.30)
    }
}
