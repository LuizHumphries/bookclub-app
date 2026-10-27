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

struct AppIconMaster {
    let source: URL
    let iosName: String
    let previewName: String
    let androidName: String
}

let appIconMasters: [AppIconMaster] = (1...6).map { index in
    AppIconMaster(
        source: assets.appendingPathComponent("brand/app-icon-nookling-a\(index).png"),
        iosName: index == 1 ? "AppIcon" : "AppIconA\(index)",
        previewName: "AppIconPreviewA\(index)",
        androidName: "app_icon_a\(index)"
    )
}
let readingRoom = assets.appendingPathComponent("illustration/reading-room.png")
let libraryEmpty = assets.appendingPathComponent("illustration/library-empty.png")
let clubReadingBook = assets.appendingPathComponent("illustration/club-reading-book.png")
let clubLimitComingSoon = assets.appendingPathComponent("illustration/club-limit-coming-soon.png")
let clubBookLimitComingSoon = assets.appendingPathComponent("illustration/club-book-limit-coming-soon.png")
let clubReactionsCard = assets.appendingPathComponent("illustration/club-reactions-card.png")
let homeEmptyClub = assets.appendingPathComponent("illustration/home-empty-club.png")
let homeEmptyReading = assets.appendingPathComponent("illustration/home-empty-reading.png")

// The v2 "What's new" release-note artwork: five text-free, locale-neutral 2:1 masters, one
// per tour step. The native modal owns the localized kicker, title, and body, so a single
// asset serves both languages (unlike the v1 update art, which baked text into the image).
struct WhatsNewMaster {
    let step: String
    let source: URL
}
let whatsNewMasters: [WhatsNewMaster] = [
    WhatsNewMaster(step: "intro", source: assets.appendingPathComponent("illustration/update-v3/intro.png")),
    WhatsNewMaster(step: "calendar", source: assets.appendingPathComponent("illustration/update-v3/calendar.png")),
    WhatsNewMaster(step: "flame", source: assets.appendingPathComponent("illustration/update-v3/flame.png")),
    WhatsNewMaster(step: "backdate", source: assets.appendingPathComponent("illustration/update-v3/backdate.png")),
    WhatsNewMaster(step: "badges", source: assets.appendingPathComponent("illustration/update-v3/badges.png")),
]
let pageBackdrops: [(source: String, iosName: String, androidName: String)] = [
    (
        "illustration/review-nook-light.png",
        "ReviewNookLight",
        "review_nook_light"
    ),
    (
        "illustration/review-nook-dark.png",
        "ReviewNookDark",
        "review_nook_dark"
    ),
    (
        "illustration/page-backdrop-home-light.png",
        "PageBackdropHomeLight",
        "page_backdrop_home_light"
    ),
    (
        "illustration/page-backdrop-home-dark.png",
        "PageBackdropHomeDark",
        "page_backdrop_home_dark"
    ),
    (
        "illustration/page-backdrop-club-detail-light.png",
        "PageBackdropClubDetailLight",
        "page_backdrop_club_detail_light"
    ),
    (
        "illustration/page-backdrop-club-detail-dark.png",
        "PageBackdropClubDetailDark",
        "page_backdrop_club_detail_dark"
    ),
    (
        "illustration/page-backdrop-literary-light.png",
        "PageBackdropLiteraryLight",
        "page_backdrop_literary_light"
    ),
    (
        "illustration/page-backdrop-achievements-light.png",
        "PageBackdropAchievementsLight",
        "page_backdrop_achievements_light"
    ),
    (
        "illustration/page-backdrop-literary-dark.png",
        "PageBackdropLiteraryDark",
        "page_backdrop_literary_dark"
    ),
    (
        "illustration/page-backdrop-achievements-dark.png",
        "PageBackdropAchievementsDark",
        "page_backdrop_achievements_dark"
    ),
    (
        "illustration/page-backdrop-reactions-light.png",
        "PageBackdropReactionsLight",
        "page_backdrop_reactions_light"
    ),
    (
        "illustration/page-backdrop-reactions-dark.png",
        "PageBackdropReactionsDark",
        "page_backdrop_reactions_dark"
    )
]
/// The four reading scenes, in the order the app names them. Each is a hexagonal room on
/// a black ground, so they ship as opaque squares and the app frames them as panels
/// rather than trying to knock the ground out.
let readingScenes = (1...4).compactMap { index -> URL? in
    let url = assets.appendingPathComponent("illustration/reading_\(index).png")
    return FileManager.default.fileExists(atPath: url.path) ? url : nil
}
/// Badge artwork is an immutable catalogue seam. These IDs mirror the supplied README and
/// are copied byte-for-byte; no platform renderer is allowed to resample or re-encode them.
let badgeIDs = [
    "alpha_tester",
    "first_reading_goal", "first_book_added", "first_club_created", "first_club_joined", "first_book_completed", "first_club_book_completed", "first_reaction", "first_annotation",
    "library_books_2", "library_books_5", "library_books_10", "library_books_15", "library_books_25", "library_books_50", "library_books_100", "library_books_150", "library_books_200", "library_books_250", "library_books_500", "library_books_1000",
    "reading_books_2", "reading_books_5", "reading_books_10", "reading_books_15", "reading_books_25", "reading_books_50", "reading_books_100", "reading_books_150", "reading_books_200", "reading_books_250", "reading_books_500", "reading_books_1000",
    "duration_under_1_day", "duration_under_2_days", "duration_under_7_days", "duration_under_30_days", "duration_over_100_through_200_days", "duration_over_200_through_365_days", "duration_over_365_days"
]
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

/// Derive the quiet Reactions page compositions from the shared card master. Keeping this
/// in the asset builder prevents platform-specific hand edits while retaining the same
/// illustration language on the card and the destination backdrop.
func renderReactionBackdrop(_ image: NSImage, surface: NSColor) -> Data {
    let size = CGSize(width: 853, height: 1844)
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
    surface.setFill()
    CGRect(origin: .zero, size: size).fill()

    // Keep the complete landscape artwork in the title-safe upper region and use a
    // restrained fraction so dense reaction rows remain readable in both appearances.
    // The 2:1 source is aspect-fit here: cropping it to the old portrait frame would
    // remove the book, window, and mug that establish the shared Reactions language.
    let artFrame = CGRect(x: 0, y: size.height * 0.60, width: size.width, height: size.height * 0.40)
    let source = image.size
    let scale = min(artFrame.width / source.width, artFrame.height / source.height)
    let scaled = CGSize(width: source.width * scale, height: source.height * scale)
    let drawRect = CGRect(
        x: artFrame.midX - scaled.width / 2,
        y: artFrame.midY - scaled.height / 2,
        width: scaled.width,
        height: scaled.height
    )
    image.draw(
        in: drawRect,
        from: .zero,
        operation: .sourceOver,
        fraction: 0.08
    )

    // The contained landscape image is shorter than the title-safe frame. Feather its
    // actual top and bottom edges so the low-opacity art dissolves into the surface at
    // both boundaries; fading only the frame boundary leaves a visible horizontal seam.
    let edgeFeather: CGFloat = min(80, drawRect.height * 0.20)
    let stripHeight: CGFloat = 2
    var y = drawRect.minY
    while y < drawRect.minY + edgeFeather {
        let progress = min(1, max(0, (y - drawRect.minY) / edgeFeather))
        surface.withAlphaComponent(1 - progress).setFill()
        CGRect(x: 0, y: y, width: size.width, height: stripHeight).fill()
        y += stripHeight
    }
    y = drawRect.maxY - edgeFeather
    while y < drawRect.maxY {
        let progress = min(1, max(0, (y - (drawRect.maxY - edgeFeather)) / edgeFeather))
        surface.withAlphaComponent(progress).setFill()
        CGRect(x: 0, y: y, width: size.width, height: stripHeight).fill()
        y += stripHeight
    }

    // AppKit's origin is bottom-left while the runtime displays the top 40% of this
    // phone composition. Paint the terminal surface at that boundary and feather it
    // upward, so the clipped edge cannot expose a seam.
    let fadeStart = size.height * 0.60
    let fadeEnd = size.height * 0.72
    surface.setFill()
    CGRect(x: 0, y: 0, width: size.width, height: fadeStart).fill()
    y = fadeStart
    while y < fadeEnd {
        let progress = min(1, max(0, (y - fadeStart) / (fadeEnd - fadeStart)))
        surface.withAlphaComponent(1 - progress).setFill()
        CGRect(x: 0, y: y, width: size.width, height: stripHeight).fill()
        y += stripHeight
    }
    NSGraphicsContext.restoreGraphicsState()
    return bitmap.representation(using: .png, properties: [:])!
}

var written: [String] = []
var removed: [String] = []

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

func removeGeneratedAsset(_ url: URL) {
    guard FileManager.default.fileExists(atPath: url.path) else { return }
    try! FileManager.default.removeItem(at: url)
    removed.append(url.path.replacingOccurrences(of: repoRoot.path + "/", with: ""))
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

/// Preserve an already phone-sized composition byte for byte. Page backdrops include their
/// terminal surface and approved low-opacity linework, so resampling them into synthetic density
/// variants only increases the bundle without adding source detail.
func iosOriginalImageSet(_ name: String, source: URL, scale: String = "2x") {
    let directory = iosCatalog.appendingPathComponent("\(name).imageset")
    try? FileManager.default.removeItem(at: directory)
    let file = "\(name).png"
    guard let data = try? Data(contentsOf: source) else {
        fatalError("missing master: \(source.path)")
    }
    write(data, to: directory.appendingPathComponent(file))
    writeJSON(
        """
        {
          "images" : [
            {
              "filename" : "\(file)",
              "idiom" : "universal",
              "scale" : "\(scale)"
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

/// A vector (SVG) imageset that preserves its vector representation. Used for the streak-frame
/// accents and reading-volume markers, whose root SVG files are the masters.
func iosVectorImageSet(_ name: String, source: URL) {
    let directory = iosCatalog.appendingPathComponent("\(name).imageset")
    try? FileManager.default.removeItem(at: directory)
    let file = "\(name).svg"
    guard let data = try? Data(contentsOf: source) else {
        fatalError("missing master: \(source.path)")
    }
    write(data, to: directory.appendingPathComponent(file))
    writeJSON(
        """
        {
          "images" : [
            {
              "filename" : "\(file)",
              "idiom" : "universal"
            }
          ],
          "info" : {
            "author" : "assets/scripts/build-app-assets.swift",
            "version" : 1
          },
          "properties" : {
            "preserves-vector-representation" : true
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
let androidFontNames = [
    "Fraunces-Variable.ttf": "fraunces_variable.ttf",
    "PlusJakartaSans-Variable.ttf": "plus_jakarta_sans_variable.ttf"
]

func copyFonts() {
    for name in fontFiles {
        let source = fontsMaster.appendingPathComponent(name)
        guard let data = try? Data(contentsOf: source) else {
            fatalError("missing font master: \(source.path)")
        }
        write(data, to: iosFonts.appendingPathComponent(name))

        if FileManager.default.fileExists(atPath: androidRes.deletingLastPathComponent().path),
           let androidName = androidFontNames[name] {
            write(data, to: androidFonts.appendingPathComponent(androidName))
        }
    }
}

// MARK: - Android

/// Preserve source pixels in the Android resource directory selected by the caller.
func androidOriginalDrawable(_ name: String, source: URL, directory: String = "drawable-nodpi") {
    guard let data = try? Data(contentsOf: source) else {
        fatalError("missing master: \(source.path)")
    }
    write(
        data,
        to: androidRes.appendingPathComponent(directory).appendingPathComponent("\(name).png")
    )
}

func androidRenderedDrawable(
    _ name: String,
    _ image: NSImage,
    pixels: CGSize,
    directory: String = "drawable"
) {
    write(
        render(image, size: pixels),
        to: androidRes.appendingPathComponent(directory).appendingPathComponent("\(name).png")
    )
}

/// Android 12 treats a plain bitmap launcher icon as a legacy icon and places it
/// inside a white compatibility plate. Keep the opaque artwork's square framing
/// by putting its corner colour in the adaptive background and insetting the full
/// bitmap into the 72dp visible mask (the adaptive icon layer is 108dp).
func androidAdaptiveIcon(_ name: String, source: NSImage) {
    guard
        let data = source.tiffRepresentation,
        let bitmap = NSBitmapImageRep(data: data),
        let corner = bitmap.colorAt(x: 0, y: 0)?.usingColorSpace(.deviceRGB)
    else {
        fatalError("unable to sample icon background: \(name)")
    }

    var red: CGFloat = 0
    var green: CGFloat = 0
    var blue: CGFloat = 0
    var alpha: CGFloat = 0
    corner.getRed(&red, green: &green, blue: &blue, alpha: &alpha)
    let hex = String(
        format: "#%02X%02X%02X",
        Int((red * 255).rounded()),
        Int((green * 255).rounded()),
        Int((blue * 255).rounded())
    )

    write(
        Data(
            """
            <?xml version="1.0" encoding="utf-8"?>
            <shape xmlns:android="http://schemas.android.com/apk/res/android" android:shape="rectangle">
                <solid android:color="\(hex)" />
            </shape>

            """.utf8
        ),
        to: androidRes.appendingPathComponent("drawable/\(name)_background.xml")
    )
    write(
        Data(
            """
            <?xml version="1.0" encoding="utf-8"?>
            <inset xmlns:android="http://schemas.android.com/apk/res/android"
                android:inset="16.6667%"
                android:drawable="@drawable/\(name)" />

            """.utf8
        ),
        to: androidRes.appendingPathComponent("drawable/\(name)_foreground.xml")
    )
    write(
        Data(
            """
            <?xml version="1.0" encoding="utf-8"?>
            <adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
                <background android:drawable="@drawable/\(name)_background" />
                <foreground android:drawable="@drawable/\(name)_foreground" />
            </adaptive-icon>

            """.utf8
        ),
        to: androidRes.appendingPathComponent("mipmap-anydpi-v26/\(name).xml")
    )
}

// MARK: - Run

let appIcons = appIconMasters.map { master in (master, load(master.source)) }
let illustration = load(readingRoom)
let libraryEmptyArt = load(libraryEmpty)

copyFonts()

// These were generated by the previous two-icon system. Removing them here prevents
// Xcode's include-all-app-icons setting from silently publishing an unlisted seventh choice.
removeGeneratedAsset(iosCatalog.appendingPathComponent("AppIconRoom.appiconset"))
removeGeneratedAsset(iosCatalog.appendingPathComponent("RoomMark.imageset"))

// 1024 is the only size Xcode still needs; it downsamples the rest at build time.
// A1 is the primary icon. A2–A6 are alternate icons selected in Account.
for (master, image) in appIcons {
    iosAppIcon(master.iosName, image)
    iosImageSet(master.previewName, image, base: CGSize(width: 128, height: 128))
}

// Keep the shared brand-mark name stable for any non-settings surface that needs the mascot.
iosImageSet("BrandMark", appIcons[0].1, base: CGSize(width: 128, height: 128))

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

// The Library empty state uses the shared 160pt illustration slot. Keep the master
// larger than the largest iOS density so the generated imageset remains crisp.
iosImageSet("LibraryEmpty", libraryEmptyArt, base: CGSize(width: 160, height: 160))

// A wide, text-free illustration used as a quiet right-edge treatment on the
// most active book in a Club. It is intentionally wide so the crop keeps the
// open book readable while leaving darker negative space for the card content.
let clubBook = load(clubReadingBook)
iosImageSet(
    "ClubReadingBook",
    clubBook,
    base: CGSize(width: 360, height: 360 * clubBook.size.height / clubBook.size.width)
)

// A text-free, wide illustration for the Free-tier Club-limit sheet. The native
// sheet owns its localized tag and copy so this master remains language-neutral.
let clubLimitArt = load(clubLimitComingSoon)
iosImageSet(
    "ClubLimitComingSoon",
    clubLimitArt,
    base: CGSize(width: 360, height: 360 * clubLimitArt.size.height / clubLimitArt.size.width)
)
let clubBookLimitArt = load(clubBookLimitComingSoon)
iosImageSet(
    "ClubBookLimitComingSoon",
    clubBookLimitArt,
    base: CGSize(width: 360, height: 360 * clubBookLimitArt.size.height / clubBookLimitArt.size.width)
)
iosOriginalImageSet("ClubReactionsCard", source: clubReactionsCard)

// The Home empty-state side art: 3:2 masters shown on the trailing side of the empty club and
// empty reading cards. 360pt wide covers the card at @3x (1080 px) without shipping the masters.
let homeEmptyClubArt = load(homeEmptyClub)
let homeEmptyReadingArt = load(homeEmptyReading)
iosImageSet("HomeEmptyClub", homeEmptyClubArt, base: CGSize(width: 360, height: 240))
iosImageSet("HomeEmptyReading", homeEmptyReadingArt, base: CGSize(width: 360, height: 240))

// The v3 release-note artwork. Displayed at the card's full width as a quiet 2:1 band, so a
// 380pt base covers the widest iPhone at @3x while staying well inside the 2048px masters.
for master in whatsNewMasters {
    let art = load(master.source)
    iosImageSet(
        "bookclub-update-v3-\(master.step)",
        art,
        base: CGSize(width: 380, height: 380 * art.size.height / art.size.width)
    )
}

// The Reactions destination intentionally has its own backdrop: the card master is
// transformed into quiet, paired phone compositions rather than borrowing Literary art
// from Account or Shared Reading.
let reactionBackdropLight = assets.appendingPathComponent("illustration/page-backdrop-reactions-light.png")
let reactionBackdropDark = assets.appendingPathComponent("illustration/page-backdrop-reactions-dark.png")
write(
    renderReactionBackdrop(
        load(clubReactionsCard),
        surface: NSColor(
            calibratedRed: 248.0 / 255.0,
            green: 249.0 / 255.0,
            blue: 250.0 / 255.0,
            alpha: 1
        )
    ),
    to: reactionBackdropLight
)
write(
    renderReactionBackdrop(
        load(clubReactionsCard),
        surface: NSColor(
            calibratedRed: 18.0 / 255.0,
            green: 20.0 / 255.0,
            blue: 22.0 / 255.0,
            alpha: 1
        )
    ),
    to: reactionBackdropDark
)

// Page backdrops are approved shared masters. Keep the generated names stable so a
// PageBackdrop mode can select a light/dark variant without embedding a path in either app.
// The masters own the approved fade and perceived opacity; the runtime owns top alignment,
// viewport clipping, noninteraction, and accessibility hiding.
for backdrop in pageBackdrops {
    iosOriginalImageSet(
        backdrop.iosName,
        source: assets.appendingPathComponent(backdrop.source)
    )
}

// Achievement medallions retain their 1254² RGBA master on both platforms. iOS uses a
// single 2x image because the runtime scales the artwork independently of its hit target.
for badgeID in badgeIDs {
    let source = assets.appendingPathComponent("illustration/badges/\(badgeID).png")
    iosOriginalImageSet(badgeID, source: source)
}

if FileManager.default.fileExists(atPath: androidRes.deletingLastPathComponent().path) {
    // Android currently keeps these source-resolution images in the ordinary drawable bucket;
    // the app sizes them explicitly in Compose.
    for (master, image) in appIcons {
        androidOriginalDrawable(master.androidName, source: master.source, directory: "drawable")
        androidAdaptiveIcon(master.androidName, source: image)
    }
    for (index, entry) in appIcons.enumerated() {
        androidRenderedDrawable(
            "app_icon_preview_a\(index + 1)",
            entry.1,
            pixels: CGSize(width: 384, height: 384),
            directory: "drawable-nodpi"
        )
    }
    // Retain the old resource name as a primary-icon compatibility alias.
    androidOriginalDrawable("app_icon", source: appIconMasters[0].source, directory: "drawable")
    androidOriginalDrawable("reading_room", source: readingRoom, directory: "drawable")
    androidOriginalDrawable("library_empty", source: libraryEmpty, directory: "drawable-nodpi")
    androidRenderedDrawable(
        "club_reading_book",
        clubBook,
        pixels: CGSize(width: 1080, height: 1080 * clubBook.size.height / clubBook.size.width)
    )
    androidRenderedDrawable(
        "club_limit_coming_soon",
        clubLimitArt,
        pixels: CGSize(width: 1080, height: 1080 * clubLimitArt.size.height / clubLimitArt.size.width)
    )
    androidRenderedDrawable(
        "club_book_limit_coming_soon",
        clubBookLimitArt,
        pixels: CGSize(width: 1080, height: 1080 * clubBookLimitArt.size.height / clubBookLimitArt.size.width)
    )
    androidOriginalDrawable("club_reactions_card", source: clubReactionsCard, directory: "drawable-nodpi")
    androidRenderedDrawable(
        "home_empty_club",
        homeEmptyClubArt,
        pixels: CGSize(width: 1080, height: 720),
        directory: "drawable-nodpi"
    )
    androidRenderedDrawable(
        "home_empty_reading",
        homeEmptyReadingArt,
        pixels: CGSize(width: 1080, height: 720),
        directory: "drawable-nodpi"
    )
    // The v3 release-note artwork, rendered to a 1080-wide 2:1 band to match the modal's
    // display width without shipping the full 2048px masters.
    for master in whatsNewMasters {
        let art = load(master.source)
        androidRenderedDrawable(
            "bookclub_update_v3_\(master.step)",
            art,
            pixels: CGSize(width: 1080, height: 1080 * art.size.height / art.size.width)
        )
    }
    for backdrop in pageBackdrops {
        androidOriginalDrawable(
            backdrop.androidName,
            source: assets.appendingPathComponent(backdrop.source)
        )
    }
    for badgeID in badgeIDs {
        androidOriginalDrawable(
            badgeID,
            source: assets.appendingPathComponent("illustration/badges/\(badgeID).png"),
            directory: "drawable-nodpi"
        )
    }
} else {
    print("skipped Android: \(androidRes.path) has no project yet\n")
}

// Vector artwork whose root SVGs are the masters: streak-frame accents and reading markers.
for accent in ["drop", "flame", "flame-large", "curl", "cluster", "laurel-flame", "corner-bracket"] {
    iosVectorImageSet(
        "streak-frame-\(accent)",
        source: assets.appendingPathComponent("illustration/streak-frame/\(accent).svg")
    )
}
for volume in ["some", "few", "lots"] {
    for suffix in ["", "-dark"] {
        iosVectorImageSet(
            "book-\(volume)\(suffix)",
            source: assets.appendingPathComponent("illustration/reading-markers/book-\(volume)\(suffix).svg")
        )
    }
}

print("wrote \(written.count) files:")
for path in written.sorted() { print("  \(path)") }
if !removed.isEmpty {
    print("removed \(removed.count) obsolete generated assets:")
    for path in removed.sorted() { print("  \(path)") }
}
