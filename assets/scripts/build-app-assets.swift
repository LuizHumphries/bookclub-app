#!/usr/bin/env swift
//
// Regenerates every platform's image assets from the masters in `assets/`.
//
//   swift assets/scripts/build-app-assets.swift
//
// Run it from the repo root after replacing a master. Nothing here is hand-maintained:
// if a generated file and a master disagree, re-run this and commit the result.

import AppKit
import Foundation

// MARK: - Paths

let repoRoot = URL(fileURLWithPath: FileManager.default.currentDirectoryPath)
let assets = repoRoot.appendingPathComponent("assets")
let iosCatalog = repoRoot.appendingPathComponent(
    "app-ios/Bookclub/Resources/Assets.xcassets"
)
// Written only when the Android project exists, so this script stays runnable
// before that tree is scaffolded.
let androidRes = repoRoot.appendingPathComponent("app-android/app/src/main/res")

let readerIcon = assets.appendingPathComponent("brand/app-icon-reader.png")
let roomIcon = assets.appendingPathComponent("brand/app-icon-room.png")
let readingRoom = assets.appendingPathComponent("illustration/reading-room.png")
let clubReadingBook = assets.appendingPathComponent("illustration/club-reading-book.png")
/// The four reading scenes, in the order the app names them. Each is a hexagonal room on
/// a black ground, so they ship as opaque squares and the app frames them as panels
/// rather than trying to knock the ground out.
let readingScenes = (1...4).compactMap { index -> URL? in
    let url = assets.appendingPathComponent("illustration/reading_\(index).png")
    return FileManager.default.fileExists(atPath: url.path) ? url : nil
}
let fontsMaster = assets.appendingPathComponent("fonts")
let iosFonts = repoRoot.appendingPathComponent("app-ios/Bookclub/Resources/Fonts")
let androidFonts = androidRes.appendingPathComponent("font")

// MARK: - Image helpers

func load(_ url: URL) -> NSImage {
    guard let image = NSImage(contentsOf: url) else {
        fatalError("missing master: \(url.path)")
    }
    return image
}

/// Cover-and-crop into `size`: fills the frame and trims the overflow, so nothing
/// is letterboxed and nothing is stretched.
func render(_ image: NSImage, size: CGSize, opaque: Bool = true) -> Data {
    let bitmap = NSBitmapImageRep(
        bitmapDataPlanes: nil,
        pixelsWide: Int(size.width),
        pixelsHigh: Int(size.height),
        bitsPerSample: 8,
        samplesPerPixel: 4,
        hasAlpha: true,
        isPlanar: false,
        colorSpaceName: .deviceRGB,
        bytesPerRow: 0,
        bitsPerPixel: 0
    )!

    NSGraphicsContext.saveGraphicsState()
    NSGraphicsContext.current = NSGraphicsContext(bitmapImageRep: bitmap)

    let frame = CGRect(origin: .zero, size: size)
    if opaque {
        NSColor.white.setFill()
        frame.fill()
    }

    let source = image.size
    let scale = max(size.width / source.width, size.height / source.height)
    let scaled = CGSize(width: source.width * scale, height: source.height * scale)
    image.draw(
        in: CGRect(
            x: (size.width - scaled.width) / 2,
            y: (size.height - scaled.height) / 2,
            width: scaled.width,
            height: scaled.height
        ),
        from: .zero,
        operation: .sourceOver,
        fraction: 1
    )

    NSGraphicsContext.restoreGraphicsState()
    return bitmap.representation(using: .png, properties: [:])!
}

var written: [String] = []

func write(_ data: Data, to url: URL) {
    try! FileManager.default.createDirectory(
        at: url.deletingLastPathComponent(),
        withIntermediateDirectories: true
    )
    try! data.write(to: url, options: .atomic)
    written.append(url.path.replacingOccurrences(of: repoRoot.path + "/", with: ""))
}

func writeJSON(_ json: String, to url: URL) {
    write(Data(json.utf8), to: url)
}

// MARK: - iOS

/// An asset catalog imageset: one file per scale, plus the `Contents.json` that names them.
func iosImageSet(_ name: String, _ image: NSImage, base: CGSize) {
    let directory = iosCatalog.appendingPathComponent("\(name).imageset")
    var entries: [String] = []

    for scale in 1...3 {
        let suffix = scale == 1 ? "" : "@\(scale)x"
        let file = "\(name)\(suffix).png"
        let size = CGSize(
            width: base.width * CGFloat(scale),
            height: base.height * CGFloat(scale)
        )
        write(render(image, size: size), to: directory.appendingPathComponent(file))
        entries.append(
            """
                {
                  "filename" : "\(file)",
                  "idiom" : "universal",
                  "scale" : "\(scale)x"
                }
            """
        )
    }

    writeJSON(
        """
        {
          "images" : [
        \(entries.joined(separator: ",\n"))
          ],
          "info" : {
            "author" : "assets/scripts/build-app-assets.swift",
            "version" : 1
          }
        }

        """,
        to: directory.appendingPathComponent("Contents.json")
    )
}

/// A single-size iOS app icon. Opaque by contract — the App Store rejects alpha.
func iosAppIcon(_ name: String, _ image: NSImage) {
    let directory = iosCatalog.appendingPathComponent("\(name).appiconset")
    write(
        render(image, size: CGSize(width: 1024, height: 1024)),
        to: directory.appendingPathComponent("\(name).png")
    )
    writeJSON(
        """
        {
          "images" : [
            {
              "filename" : "\(name).png",
              "idiom" : "universal",
              "platform" : "ios",
              "size" : "1024x1024"
            }
          ],
          "info" : {
            "author" : "assets/scripts/build-app-assets.swift",
            "version" : 1
          }
        }

        """,
        to: directory.appendingPathComponent("Contents.json")
    )
}

// MARK: - Fonts
//
// Fonts are copied byte for byte: unlike images there is no per-platform size to
// render. Android lowercases and underscores resource names, so the same file lands
// under two names.

let fontFiles = ["Fraunces-Variable.ttf", "PlusJakartaSans-Variable.ttf"]

func copyFonts() {
    for name in fontFiles {
        let source = fontsMaster.appendingPathComponent(name)
        guard let data = try? Data(contentsOf: source) else {
            fatalError("missing font master: \(source.path)")
        }
        write(data, to: iosFonts.appendingPathComponent(name))

        if FileManager.default.fileExists(atPath: androidRes.deletingLastPathComponent().path) {
            let androidName = name
                .replacingOccurrences(of: "-Variable", with: "")
                .replacingOccurrences(of: ".ttf", with: "")
            var snake = ""
            for character in androidName {
                if character.isUppercase, !snake.isEmpty { snake.append("_") }
                snake.append(Character(character.lowercased()))
            }
            write(data, to: androidFonts.appendingPathComponent("\(snake).ttf"))
        }
    }
}

// MARK: - Android

/// Android has no `@2x` convention: density lives in the directory name.
let androidDensities: [(String, CGFloat)] = [
    ("mdpi", 1), ("hdpi", 1.5), ("xhdpi", 2), ("xxhdpi", 3), ("xxxhdpi", 4)
]

func androidDrawable(_ name: String, _ image: NSImage, base: CGSize) {
    for (density, factor) in androidDensities {
        let size = CGSize(width: base.width * factor, height: base.height * factor)
        write(
            render(image, size: size),
            to: androidRes
                .appendingPathComponent("drawable-\(density)")
                .appendingPathComponent("\(name).png")
        )
    }
}

// MARK: - Run

let reader = load(readerIcon)
let room = load(roomIcon)
let illustration = load(readingRoom)

copyFonts()

// 1024 is the only size Xcode still needs; it downsamples the rest at build time.
iosAppIcon("AppIcon", reader)
iosAppIcon("AppIconRoom", room)

// Icon previews in Account. 64pt tile, so 128 covers @2x with headroom.
iosImageSet("BrandMark", reader, base: CGSize(width: 128, height: 128))
iosImageSet("RoomMark", room, base: CGSize(width: 128, height: 128))

// The reading scenes. 180pt square: the masters are 512px, so @3x asks for 540 and
// upscales by 5% — anything larger starts to look soft.
for (index, scene) in readingScenes.enumerated() {
    iosImageSet("Reading\(index + 1)", load(scene), base: CGSize(width: 180, height: 180))
}

// The auth artwork. 440pt wide covers the widest iPhone at @3x.
iosImageSet(
    "ReadingRoom",
    illustration,
    base: CGSize(width: 440, height: 440 * illustration.size.height / illustration.size.width)
)

// A wide, text-free illustration used as a quiet right-edge treatment on the
// most active book in a Club. It is intentionally wide so the crop keeps the
// open book readable while leaving darker negative space for the card content.
let clubBook = load(clubReadingBook)
iosImageSet(
    "ClubReadingBook",
    clubBook,
    base: CGSize(width: 360, height: 360 * clubBook.size.height / clubBook.size.width)
)

if FileManager.default.fileExists(atPath: androidRes.deletingLastPathComponent().path) {
    androidDrawable("brand_mark", reader, base: CGSize(width: 128, height: 128))
    androidDrawable("room_mark", room, base: CGSize(width: 128, height: 128))
    androidDrawable(
        "reading_room",
        illustration,
        base: CGSize(width: 440, height: 440 * illustration.size.height / illustration.size.width)
    )
    androidDrawable(
        "club_reading_book",
        clubBook,
        base: CGSize(width: 360, height: 360 * clubBook.size.height / clubBook.size.width)
    )
    for (index, scene) in readingScenes.enumerated() {
        androidDrawable("reading_\(index + 1)", load(scene), base: CGSize(width: 180, height: 180))
    }
} else {
    print("skipped Android: \(androidRes.path) has no project yet\n")
}

print("wrote \(written.count) files:")
for path in written.sorted() { print("  \(path)") }
