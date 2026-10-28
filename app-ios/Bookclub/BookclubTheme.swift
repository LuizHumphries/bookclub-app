import SwiftUI
import UIKit

// MARK: - Tokens
//
// `design-system/foundations.md` mirrors these live iOS values. Values are literal on purpose:
// they are auditable line by line across platforms. Nothing outside this file may hardcode a
// colour, radius, spacing, shadow, or type size.

extension Color {
    /// Hex as written in `foundations.md`, so the two can be diffed by eye.
    fileprivate init(hex: UInt32) {
        self.init(
            red: Double((hex >> 16) & 0xff) / 255,
            green: Double((hex >> 8) & 0xff) / 255,
            blue: Double(hex & 0xff) / 255
        )
    }

    /// Resolves against the trait environment, so a single `.preferredColorScheme`
    /// at the root repaints every token without a call site knowing about themes.
    fileprivate static func bookclub(light: UInt32, dark: UInt32) -> Color {
        Color(UIColor { traits in
            UIColor(Color(hex: traits.userInterfaceStyle == .dark ? dark : light))
        })
    }
}

/// Colour source of truth. `design-system/foundations.md` and Android copy both columns hex for
/// hex; a mirror that disagrees with this implementation is the defect.
///
/// All roles used by a view are defined here, including the extended surface and tertiary ramps.
enum BookclubColor {
    // Semantic roles
    static let primary = Color.bookclub(light: 0x2447e0, dark: 0xb3c5ff)   // Electric Cobalt
    static let onPrimary = Color.bookclub(light: 0xffffff, dark: 0x00256e)
    static let primaryContainer = Color.bookclub(light: 0x3f63ff, dark: 0x0d3392)
    static let primaryFixed = Color.bookclub(light: 0xdde1ff, dark: 0x0d3392)
    static let onPrimaryFixedVariant = Color.bookclub(light: 0x0a2bb3, dark: 0xc8d3ff)

    static let secondary = Color.bookclub(light: 0xa53b22, dark: 0xffb59f)  // Sunset Orange
    static let secondaryContainer = Color.bookclub(light: 0xfe7d5e, dark: 0x7a2c14)

    static let tertiary = Color.bookclub(light: 0x00685c, dark: 0x62fae3)   // Neon Mint
    static let onTertiary = Color.bookclub(light: 0xffffff, dark: 0x003731)
    static let tertiaryContainer = Color.bookclub(light: 0x008375, dark: 0x008375)

    static let error = Color.bookclub(light: 0xba1a1a, dark: 0xffb4ab)
    static let errorContainer = Color.bookclub(light: 0xffdad6, dark: 0x5c0f0c)
    static let onErrorContainer = Color.bookclub(light: 0x410002, dark: 0xffdad6)

    // Surfaces
    //
    // The dark ramp inverts the light one's ordering on purpose: in light, a card is
    // `surfaceContainerLowest` because white *lifts* off the page. Dark reverses the
    // physics — a raised surface is lighter than the page it sits on — so the same
    // role keeps meaning "the card" instead of keeping its position in the ramp.
    static let surface = Color.bookclub(light: 0xf8f9fa, dark: 0x121416)
    static let surfaceContainerLowest = Color.bookclub(light: 0xffffff, dark: 0x1c1f21)
    static let surfaceContainerLow = Color.bookclub(light: 0xf3f4f5, dark: 0x17191b)
    static let surfaceContainer = Color.bookclub(light: 0xedeeef, dark: 0x212426)
    static let surfaceContainerHigh = Color.bookclub(light: 0xe1e3e4, dark: 0x2b2f31)

    static let onSurface = Color.bookclub(light: 0x191c1d, dark: 0xe3e2e6)
    static let onSurfaceVariant = Color.bookclub(light: 0x414755, dark: 0xc3c7cf)
    static let outline = Color.bookclub(light: 0x757a8a, dark: 0x8d91a0)
    static let outlineVariant = Color.bookclub(light: 0xc6cad8, dark: 0x43474e)

    /// The hype gradient is a brand asset, not a surface role: it keeps its cobalt →
    /// sunset hues in both themes, so the text on top of it is always white.
    static let gradientStart = Color(hex: 0x2447e0)
    static let gradientEnd = Color(hex: 0xfe7d5e)
    static let onGradient = Color(hex: 0xffffff)

    // Tints — progress tracks, highlight backgrounds, focus glows
    static let primaryTint08 = primary.opacity(0.08)
    static let primaryTint10 = primary.opacity(0.10)
    static let primaryTint16Opacity: Double = 0.16
    static let primaryTint16 = primary.opacity(primaryTint16Opacity)
    /// Personal-note surfaces use their audience accent at a restrained edge and action tint.
    static let noteSurfaceBorderOpacity: Double = 0.28
    static let noteActionTintOpacity: Double = 0.12
    /// Mint grounds. Mint is reserved for reading progress, so these are too: the row
    /// that asks for a page, and the track behind a progress ring.
    static let tertiaryTint10 = tertiary.opacity(0.10)
    static let tertiaryTint16 = tertiary.opacity(0.16)
    /// A leaderboard rank is structural, not a status. It stays behind the avatar at low contrast.
    static let leaderboardRank = onSurfaceVariant.opacity(0.18)
    /// First place is the same kind of atmospheric mark as the leaderboard artwork.
    static let leaderboardFirstRank = primary.opacity(0.24)
    /// Modal scrim shared by native sheets and the badge award celebration.
    static let sheetScrim = Color.black.opacity(0.32)

    /// Native material stays visible in the tab bar while the surface role keeps its
    /// light/dark tint. This is a chrome treatment, never a content-surface alpha.
    static let navigationChromeSurfaceOpacity: Double = 0.72
}

/// State emphasis that changes how an existing colour is perceived without inventing a
/// second palette. Inactive content keeps its semantic accent or color, but uses the
/// shared emphasis tokens to feel quiet rather than disabled.
enum BookclubEmphasis {
    static let clubTapeInactiveSaturation = 0.45
    /// Global notification consent quiets subordinate rows without hiding their values.
    static let notificationCategoriesDisabledOpacity = 0.70
    /// Subordinate section-header counts use the shared sectionHeaderCount opacity.
    static let sectionHeaderCountOpacity: Double = 0.60
    /// Inactive Home carousel dots keep the muted label color at 90% opacity.
    static let homeCarouselInactiveDotOpacity: Double = 0.90
    /// Empty-state illustration backdrop opacity (design-tokens `primitives.opacity.emptyIllustration`).
    static let emptyIllustrationOpacity: Double = 0.60
    /// Empty-state side-art opacity (design-tokens `primitives.opacity.emptySideArt` / `emptySideArtDark`).
    static let emptySideArtOpacity: Double = 0.55
    static let emptySideArtOpacityDark: Double = 0.55
    /// Shared disabled-state opacity from the design-system interaction token.
    static let disabledOpacity = 0.38
}

/// The approved neutral artwork and localized label treatment for the Club-book
/// Club reactions card. These colors intentionally do not use Hype or cobalt.
enum BookclubClubReactionCardColor {
    static let fallback = Color(hex: 0xf8f9fa)
    static let overlay = Color(hex: 0x181614)
    static let veilOpacity: Double = 0
    static let fadeStartOpacity: Double = 0
    static let fadeEndOpacity: Double = 0
    static let labelFill = Color(hex: 0xf8f9fa)
    static let labelInk = Color(hex: 0x242321)
    static let labelOpacity: Double = 0.96
    static let opaqueLabelOpacity: Double = 1
    static let cardShadowOpacity: Double = 0.12
    static let labelShadowOpacity: Double = 0.22
}

/// Flame-tier treatment for the Home reading calendar (design-tokens `components.streakCalendar`).
/// The tier colour tints the flame icon and badge medallions; the frame uses one constant border
/// width with a per-tier gradient stroke and decorative accents. Nothing animates.
enum BookclubFlameTierStyle {
    static let emberColor = Color.bookclub(light: 0x8f5b3f, dark: 0xd9a98a)
    static let flameColor = Color.bookclub(light: 0xb8501a, dark: 0xffa566)
    static let blazeColor = Color.bookclub(light: 0xcc4a0c, dark: 0xff8040)
    static let infernoColor = Color.bookclub(light: 0xba2410, dark: 0xff6347)
    static let legendColor = Color.bookclub(light: 0x8f6500, dark: 0xffd24d)
    /// Calendar cell (`components.streakCalendar.calendarCell`).
    static let calendarLabelMinScale: CGFloat = 0.6
    static let stackedCoverOpacity: Double = 0.7
    /// Streak badge medallion geometry, as fractions of the medallion side.
    static let medallionBorderWidthRatio: CGFloat = 0.04
    static let medallionMinBorderWidth: CGFloat = 2
    static let medallionSpacingRatio: CGFloat = 0.02
    static let medallionFlameSizeRatio: CGFloat = 0.42
    static let medallionNumberSizeRatio: CGFloat = 0.2
    static let medallionNumberMinScale: CGFloat = 0.5
}

/// Decorative accent artwork under `assets/illustration/streak-frame` (catalog name
/// `streak-frame-<rawValue>`); sizes are `components.streakCalendar.frame.accentSizes`.
enum BookclubStreakFrameAccent: String, CaseIterable, Sendable {
    case drop
    case flame
    case flameLarge = "flame-large"
    case curl
    case cluster
    case laurelFlame = "laurel-flame"
    case cornerBracket = "corner-bracket"

    var assetName: String { "streak-frame-\(rawValue)" }

    var size: CGFloat {
        switch self {
        case .drop: 20
        case .flame: 26
        case .flameLarge: 32
        case .curl: 24
        case .cluster: 32
        case .laurelFlame: 40
        case .cornerBracket: 28
        }
    }
}

/// The calendar frame for one flame tier. Every tier shares `borderWidth`, so the frame never
/// changes the layout of its content.
struct BookclubStreakFrameStyle {
    let gradientStart: Color
    let gradientEnd: Color
    let topTrailing: BookclubStreakFrameAccent?
    let bottomLeading: BookclubStreakFrameAccent?
    /// Legend only: gold brackets at the top-leading and bottom-trailing corners.
    let hasCornerBrackets: Bool

    static let borderWidth: CGFloat = 2
    static let accentOffset: CGFloat = -6

    init(
        _ start: Color,
        _ end: Color,
        topTrailing: BookclubStreakFrameAccent? = nil,
        bottomLeading: BookclubStreakFrameAccent? = nil,
        hasCornerBrackets: Bool = false
    ) {
        gradientStart = start
        gradientEnd = end
        self.topTrailing = topTrailing
        self.bottomLeading = bottomLeading
        self.hasCornerBrackets = hasCornerBrackets
    }

    static func style(for tier: FlameTier) -> BookclubStreakFrameStyle {
        switch tier {
        case .none:
            BookclubStreakFrameStyle(BookclubColor.outlineVariant, BookclubColor.outlineVariant)
        case .ember:
            BookclubStreakFrameStyle(
                .bookclub(light: 0xf2a58a, dark: 0xf0b29b), .bookclub(light: 0xe8806a, dark: 0xe39280),
                topTrailing: .drop
            )
        case .flame:
            BookclubStreakFrameStyle(
                .bookclub(light: 0xf08a1c, dark: 0xffa040), .bookclub(light: 0xe24b3a, dark: 0xff6b57),
                topTrailing: .flame
            )
        case .blaze:
            BookclubStreakFrameStyle(
                .bookclub(light: 0xf5a00a, dark: 0xffb02e), .bookclub(light: 0xe5372a, dark: 0xff5240),
                topTrailing: .flame, bottomLeading: .curl
            )
        case .inferno:
            BookclubStreakFrameStyle(
                .bookclub(light: 0xe8541a, dark: 0xff7a3d), .bookclub(light: 0xc4161c, dark: 0xff4a3a),
                topTrailing: .flameLarge, bottomLeading: .cluster
            )
        case .legend:
            BookclubStreakFrameStyle(
                .bookclub(light: 0xe0a526, dark: 0xffd24d), .bookclub(light: 0xb8801a, dark: 0xe8a930),
                topTrailing: .laurelFlame, hasCornerBrackets: true
            )
        }
    }
}

/// Reading-volume day marker (`components.streakCalendar.readingVolumeMarker`). The marker
/// replaces the cover/count in a calendar day; zero pages shows no marker.
enum BookclubReadingVolumeMarker: String, CaseIterable, Sendable {
    case some, few, lots

    static let sizePoints: CGFloat = 30
    static let someMinPages = 1
    static let fewMinPages = 21
    static let lotsMinPages = 51

    /// Nil for zero (or fewer) pages: no marker.
    init?(pagesAdvanced: Int) {
        switch pagesAdvanced {
        case ..<Self.someMinPages: return nil
        case ..<Self.fewMinPages: self = .some
        case ..<Self.lotsMinPages: self = .few
        default: self = .lots
        }
    }

    /// Inclusive page range this marker stands for, derived from the thresholds above.
    var minPages: Int {
        switch self {
        case .some: Self.someMinPages
        case .few: Self.fewMinPages
        case .lots: Self.lotsMinPages
        }
    }
    var maxPages: Int? {
        switch self {
        case .some: Self.fewMinPages - 1
        case .few: Self.lotsMinPages - 1
        case .lots: nil
        }
    }

    /// Master names under `assets/illustration/reading-markers`.
    var lightAssetName: String { "book-\(rawValue)" }
    var darkAssetName: String { "book-\(rawValue)-dark" }
}

/// Reading milestones reuse the existing palette in both appearances.
enum BookclubReadingProgress {
    static func color(for fraction: Double) -> Color {
        switch min(1, max(0, fraction)) {
        case ..<0.25: BookclubColor.secondary
        case ..<0.50: BookclubAccent.amber.ink
        case ..<0.75: BookclubColor.primary
        default: BookclubColor.tertiary
        }
    }
}

extension LinearGradient {
    /// `--gradient-hype` — 45°, cobalt → sunset orange. Means *shared journeys*.
    /// Max one gradient surface per viewport; never behind body copy.
    static let bookclubHype = LinearGradient(
        colors: [BookclubColor.gradientStart, BookclubColor.gradientEnd],
        startPoint: .bottomLeading,
        endPoint: .topTrailing
    )
}

/// `design-system/foundations.md` — Accents.
///
/// Six pairs used to colour the things a reader owns: the typeset cover of a book with
/// no art, an avatar with no photo. The pair is picked from the book's title or the
/// reader's name, so the same book keeps the same colour on every screen and across
/// launches — a shelf of grey rectangles is the thing this palette exists to prevent.
///
/// Neon mint is deliberately absent: `tertiary` means reading progress and nothing else.
struct BookclubAccent: Hashable, Sendable {
    let fill: Color
    let messageFill: Color
    let ink: Color

    static let cobalt = BookclubAccent(
        fill: .bookclub(light: 0xdde3ff, dark: 0x1d2c62),
        messageFill: .bookclub(light: 0xeef1ff, dark: 0x1d2c62),
        ink: .bookclub(light: 0x1636b8, dark: 0xc7d3ff)
    )
    static let sunset = BookclubAccent(
        fill: .bookclub(light: 0xffdcd0, dark: 0x5b2416),
        messageFill: .bookclub(light: 0xffeee8, dark: 0x5b2416),
        ink: .bookclub(light: 0x9c3418, dark: 0xffcbb8)
    )
    static let amber = BookclubAccent(
        fill: .bookclub(light: 0xffe5b3, dark: 0x4d3200),
        messageFill: .bookclub(light: 0xfff2d9, dark: 0x4d3200),
        ink: .bookclub(light: 0x744c00, dark: 0xffd591)
    )
    static let clay = BookclubAccent(
        fill: .bookclub(light: 0xffd9de, dark: 0x5c1f2c),
        messageFill: .bookclub(light: 0xffedef, dark: 0x5c1f2c),
        ink: .bookclub(light: 0x9d2f48, dark: 0xffc9d1)
    )
    static let lagoon = BookclubAccent(
        fill: .bookclub(light: 0xc9e7f5, dark: 0x0d3c51),
        messageFill: .bookclub(light: 0xe4f3fa, dark: 0x0d3c51),
        ink: .bookclub(light: 0x0d4f6c, dark: 0xb6dff2)
    )
    static let moss = BookclubAccent(
        fill: .bookclub(light: 0xdcecc4, dark: 0x2c3d16),
        messageFill: .bookclub(light: 0xedf6e2, dark: 0x2c3d16),
        ink: .bookclub(light: 0x3e5a1e, dark: 0xcfe3b3)
    )

    static let all: [BookclubAccent] = [cobalt, sunset, amber, clay, lagoon, moss]

    static func forKey(_ key: String) -> BookclubAccent {
        all[index(forKey: key)]
    }

    /// For a surface that sits *behind* a typeset cover of the same book: one step along
    /// the palette, so the cover cannot come out the same colour as the card it is on.
    static func behind(_ key: String) -> BookclubAccent {
        all[(index(forKey: key) + 1) % all.count]
    }

    /// Hashed by hand on purpose: `String.hashValue` is seeded per process, so it would
    /// repaint every cover in the library on the next launch.
    private static func index(forKey key: String) -> Int {
        var hash: UInt64 = 5381
        for scalar in key.lowercased().unicodeScalars {
            hash = (hash &* 33) &+ UInt64(scalar.value)
        }
        return Int(hash % UInt64(all.count))
    }
}

/// The five rungs a rating can land on. Warm the whole way up and unmistakably gold at
/// the top: a five is the loudest thing a reader ever says about a book, and it should
/// look like it. The documentation and Android mirrors copy this ramp from here.
enum BookclubGrade {
    static let one = Color.bookclub(light: 0x8f6b52, dark: 0xd2ab8d)
    static let two = Color.bookclub(light: 0xa87a2c, dark: 0xe2b76a)
    static let three = Color.bookclub(light: 0xbb8a12, dark: 0xf0c64a)
    static let four = Color.bookclub(light: 0xc99404, dark: 0xf8d045)
    /// Five gets a sheen rather than a flat fill.
    static let goldDeep = Color.bookclub(light: 0xc98f00, dark: 0xf5c020)
    static let goldLight = Color.bookclub(light: 0xf3c53f, dark: 0xffe392)

    /// Each star gets its own warm gradient. The first star stays earthy; only the fifth
    /// reaches the gold end of the scale.
    static func style(forStar star: Int) -> AnyShapeStyle {
        switch star {
        case 1: ramp(from: one, to: two)
        case 2: ramp(from: two, to: three)
        case 3: ramp(from: three, to: four)
        case 4: ramp(from: four, to: goldDeep)
        default: ramp(from: goldLight, to: goldDeep)
        }
    }

    private static func ramp(from start: Color, to end: Color) -> AnyShapeStyle {
        AnyShapeStyle(
            LinearGradient(
                colors: [start, end],
                startPoint: .topLeading,
                endPoint: .bottomTrailing
            )
        )
    }
}

/// `design-system/foundations.md` — Space. 8pt base.
enum BookclubSpace {
    /// Primitive values are the only place where visible geometry is literal.
    /// Semantic values below describe why a primitive is being used.
    enum Primitive {
        static let zero: CGFloat = 0
        /// Optical separation inside compact metadata.
        static let tightGap: CGFloat = 2
        /// Inseparable icon-to-label or text-to-text rhythm.
        static let micro: CGFloat = 4
        static let s1: CGFloat = 8
        /// Compact separation between bounded page adjustment controls.
        static let pageJumpGap: CGFloat = 7
        /// Compact stack where 8 is too tight and 12 is too loose.
        static let stackXs: CGFloat = 10
        static let stackSm: CGFloat = 12
        static let s2: CGFloat = 16
        static let s3: CGFloat = 24
        static let s4: CGFloat = 32
        static let s5: CGFloat = 40
        static let s6: CGFloat = 48
        /// Outside page margin on mobile.
        static let containerMargin: CGFloat = 20
    }

    /// Role-based spacing keeps feature code expressive and prevents a near-match
    /// literal from silently becoming a new rhythm.
    enum Semantic {
        static let metadataOptical: CGFloat = Primitive.tightGap
        static let inlineIconLabel: CGFloat = Primitive.micro
        static let pageJumpGap: CGFloat = Primitive.pageJumpGap
        static let labelControl: CGFloat = Primitive.s1
        static let sectionContent: CGFloat = Primitive.stackSm
        static let relatedSiblings: CGFloat = Primitive.s2
        static let pageHorizontalInset: CGFloat = Primitive.containerMargin
        static let cardInset: CGFloat = Primitive.s3
        static let fieldGroup: CGFloat = Primitive.s3
        static let pageSection: CGFloat = Primitive.s5
        static let pageEnd: CGFloat = Primitive.s6
    }

    // Flat names remain the shared component vocabulary used throughout the app. They
    // resolve through the primitive/semantic layers above, so components do not own values.
    static let zero = Primitive.zero
    static let tightGap = Primitive.tightGap
    static let micro = Primitive.micro
    static let s1 = Primitive.s1
    static let pageJumpGap = Semantic.pageJumpGap
    static let stackXs = Primitive.stackXs
    static let stackSm = Primitive.stackSm
    static let s2 = Primitive.s2
    static let s3 = Primitive.s3
    static let s4 = Primitive.s4
    static let s5 = Primitive.s5
    static let s6 = Primitive.s6
    static let containerMargin = Primitive.containerMargin
    static let metadataOptical = Semantic.metadataOptical
    static let inlineIconLabel = Semantic.inlineIconLabel
    static let gutter = Semantic.relatedSiblings
    static let stackMd = Semantic.fieldGroup
    static let stackLg = Semantic.pageSection
    static let fieldGroup = Semantic.fieldGroup
    static let pageSection = Semantic.pageSection
    static let pageEnd = Semantic.pageEnd
    static let pageHorizontalInset = Semantic.pageHorizontalInset
    static let labelControl = Semantic.labelControl
    static let sectionContent = Semantic.sectionContent
    static let relatedSiblings = Semantic.relatedSiblings
    static let cardInset = Semantic.cardInset

    static let cardPadding: CGFloat = Primitive.s2
    static let cardPaddingLg: CGFloat = Semantic.cardInset
    /// Profile identity avatar; list avatars use the default size below.
    static let avatarProfile: CGFloat = 84
    static let avatarDefault: CGFloat = 44
    /// Home's compact progress dial.
    static let readingDial: CGFloat = 56
    /// Width of the atmospheric illustration that sits at the trailing edge of the first-place
    /// leaderboard row.
    static let clubArtworkWidth: CGFloat = 180
    /// Compact, standard and prominent bottom-right floating actions. Compact is about 10%
    /// smaller than the 56pt standard action.
    static let floatingActionCompact: CGFloat = 50
    static let floatingAction: CGFloat = 56
    static let floatingActionProminent: CGFloat = 64
    static let controlHeight: CGFloat = 56
    static let controlHeightSm: CGFloat = 40
    /// `components.md` — Chip is 32/28 and a Badge borrows the short one. It is not a
    /// control height: a badge is never tappable, so it is not held to `tapTarget`.
    static let badgeHeight: CGFloat = 28
    static let tapTarget: CGFloat = 44
    static let actionMenuWidth: CGFloat = 208
    /// Initial height for the short member-action drawer. The medium detent remains
    /// available for accessibility text sizes and unusually large action sets.
    static let memberActionsSheetHeight: CGFloat = 360
    static let completionCardWidth: CGFloat = 320
}

/// Primitive component sizes that are not part of the spacing rhythm.
enum BookclubSize {
    /// Compact Library list progress width; wider than the base spacing scale for readable progress.
    static let libraryCompactProgressWidth: CGFloat = 56
    /// Height of the optional empty-state illustration band at the top of the card.
    static let emptyIllustration: CGFloat = 160
}

/// `components.bookCover` — a cover's slot owns geometry before any image resolves.
enum BookclubCoverMetric {
    static let heightToWidthRatio: CGFloat = 1.5
    static let widthToHeightRatio: CGFloat = 1 / heightToWidthRatio
    static let largeWidth: CGFloat = 136
    static let heroWidth: CGFloat = 116
    static let mediumWidth: CGFloat = 84
    static let smallWidth: CGFloat = 56
    static let titleInset: CGFloat = 10
    static let compactTitleInset: CGFloat = 6
}

/// `components.readingGoalSelection` — a chosen book and its bookmark.
enum BookclubReadingGoalSelectionMetric {
    static let coverTiltDegrees: Double = -3
    static let bookmarkNotchFraction: CGFloat = 0.25
    static let bookmarkWidth = BookclubSpace.s4
    static let bookmarkHeight = BookclubSpace.s5
}

/// `components.progressBar` — every reading track has one measurable thickness.
enum BookclubProgressBarMetric {
    static let trackHeight: CGFloat = 8
    static let minimumVisibleFillWidth = trackHeight
}

/// `components.readingGoalRing` — the goal's progress ring on Home and on its screen.
enum BookclubReadingGoalRingMetric {
    static let diameter: CGFloat = 132
    static let diameterCompact: CGFloat = 56
    static let stroke: CGFloat = 12
    static let strokeCompact: CGFloat = 6
}

/// `components.libraryBookCard` — one anatomy for loaded, fallback, and loading cards.
enum BookclubLibraryCardMetric {
    static let gridColumnCount = 2
    static let gridGap = BookclubSpace.stackSm
    static let cardInset = BookclubSpace.stackSm
    static let contentGap = BookclubSpace.stackSm
    static let coverInlineInset = BookclubSpace.stackSm
    static let metadataGap = BookclubSpace.micro
    static let titleLineCount = 2
    static let authorLineCount = 1
    static let footerBaseHeight: CGFloat = 18
    static let compactStatusMaxWidth = BookclubSize.libraryCompactProgressWidth
}

/// `components.appIconPicker` — one token-driven layout for the Account icon choices.
enum BookclubAppIconPickerMetric {
    static let standardColumnCount = 3
    static let accessibilityColumnCount = 2
    static let gridGap = BookclubSpace.stackSm
    static let itemGap = BookclubSpace.labelControl
    static let selectionInset = BookclubSpace.micro
    static let previewRadius = BookclubRadius.sm
}

/// `components.partialDatePicker` — spacing and bounds shared by every partial-date field.
enum BookclubPartialDatePickerMetric {
    static let gap = BookclubSpace.stackSm
    static let labelControlGap = BookclubSpace.labelControl
    static let minimumTarget = BookclubSpace.tapTarget
    static let earliestYear = PartialDate.earliestYear
}

/// `components.statCard` — one number over its label, in a strip or a two-column reflow.
enum BookclubStatCardMetric {
    static let valueLabelGap = BookclubSpace.s1
    static let stripGap = BookclubSpace.stackSm
    static let reflowGap = BookclubSpace.relatedSiblings
    static let minimumTarget = BookclubSpace.tapTarget
    static let pressScale = BookclubMotion.pressScale
}

/// `design-system/foundations.md` — Shape.
enum BookclubRadius {
    /// Checkbox — the single non-pill control.
    static let sm: CGFloat = 8
    static let card: CGFloat = 24
    static let input: CGFloat = 32
    /// Reactions message cards keep the compact 12pt member-card radius.
    static let reactionMessage: CGFloat = 12
    /// Icon-only floating actions use a continuous squircle rather than a circle.
    static let floatingAction: CGFloat = 20
    /// Book covers stay deliberately sharp to protect cover art integrity.
    static let cover: CGFloat = 4
    static let pill: CGFloat = 999

    static let ghostBorder: CGFloat = 2
    /// The oversized corner that makes the release-note card read as a squircle, not a box.
    static let squircle: CGFloat = 36
    static let hairline: CGFloat = 1
    static let avatarRing: CGFloat = 2
}

/// `components.nookArt` — the blurred writing-nook wash at the top of the note and review sheets.
enum BookclubNookArtMetric {
    static let height: CGFloat = 240
    static let blurRadius: CGFloat = 10
    static let opacity: Double = 0.3
}

/// `components.reviewPreview` — the clamped review on the book page.
enum BookclubReviewMetric {
    static let previewMaxHeight: CGFloat = 132
    static let previewFadeHeight: CGFloat = 48
    static let clubClampLines = 6
    static let clubClampCharacters = 320
    static let clubPreviewLines = 9
    static let clubPreviewCharacters = 325
}

/// `components.clubReactionCard` — image crop, card geometry, and capsule metrics.
enum BookclubClubReactionCardMetric {
    static let minimumHeight: CGFloat = 120
    static let artworkWidthToHeight: CGFloat = 2.0
    static let artworkFocalX: CGFloat = 0.50
    static let artworkFocalY: CGFloat = 0.50
    static let fadeStartLocation: CGFloat = 0.20
    static let fadeEndLocation: CGFloat = 1
    static let labelHorizontalPadding: CGFloat = 21
    static let labelMinimumHeight: CGFloat = 48
    static let labelInset: CGFloat = 14
    static let cardShadowRadius: CGFloat = 8
    static let cardShadowY: CGFloat = 6
    static let labelShadowRadius: CGFloat = 6
    static let labelShadowY: CGFloat = 4
}

/// `components.reactionsPage` — page-grouped reaction geometry. These are minimums;
/// Dynamic Type and localized copy may grow them, but feature code never substitutes
/// a near-match screen literal.
enum BookclubReactionsPageMetric {
    static let groupHeaderMinHeight: CGFloat = 84
    static let reactionGlyphBox: CGFloat = 56
    static let reactionGlyphMark: CGFloat = 32
    static let yoursRowMinHeight: CGFloat = 96
    static let clubRowMinHeight: CGFloat = 140
    static let rowActionBox: CGFloat = 48
    static let rowActionPaint: CGFloat = 44
    static let minimumTextColumn: CGFloat = 120
    /// The message card uses the existing 8pt compact component inset.
    static let messageCardInset: CGFloat = BookclubSpace.s1
}

/// `components.changelogModal` — a compact, raised release-note surface. The shell owns
/// the scrim and presentation gate; this metric set owns the card's shared geometry.
enum BookclubChangelogMetric {
    static let modalWidthFraction: CGFloat = 0.92
    static let modalHeightFraction: CGFloat = 0.62
    static let modalRadius: CGFloat = BookclubRadius.squircle
    static let modalElevation: CGFloat = 24
    static let underEdgeStroke: CGFloat = BookclubRadius.hairline
    static let underEdgeOffset: CGFloat = 3
    static let underEdgeOpacity: Double = 0.20
    static let topHighlightOpacity: Double = 0.50

    /// The v2 page art is authored text-free at 2048x1024 (2:1) and bleeds off the card's
    /// top corners. The wider aspect keeps the art a quiet band so the modal stays compact.
    static let artworkAspect: CGFloat = 2048.0 / 1024.0

    static let progressHeight: CGFloat = 4
    static let progressGap: CGFloat = BookclubSpace.micro

    static let footerGap: CGFloat = BookclubSpace.s2
    static let secondaryWeight: CGFloat = 1
    static let primaryWeight: CGFloat = 1.35
    static let trailingIconWell: CGFloat = 32
    static let trailingIconInset: CGFloat = BookclubSpace.micro
    static let trailingIconWellOpacity: Double = 0.18

    /// The staged arrival. `foundations.md` grants this surface one entrance because a reader
    /// meets it once per release: the card rises under a fading scrim, the art drifts into
    /// focus a beat later, and the copy and footer follow in even steps.
    static let entranceCardScale: CGFloat = 0.94
    static let entranceCardRise: CGFloat = 32
    static let entranceArtScale: CGFloat = 1.07
    static let entranceArtRise: CGFloat = 18
    static let entranceCopyRise: CGFloat = 16
    static let entranceFooterRise: CGFloat = 12
    static let entranceArtStep: Double = 2
    static let entranceCopyStep: Double = 3
    static let entranceFooterStep: Double = 6
}


/// `design-system/foundations.md` — Icons.
///
/// The ramp is 12 / 14 / 18 / 20 / 24 and nothing else. It exists because rule 3 covers
/// type size and a glyph size is a type size: SF Symbols are drawn by `Font`, so every
/// `.font(.system(size:))` on an icon was a hardcoded value in a screen.
///
/// SF Symbols themselves remain a **substitution** — no icon set was ever delivered.
/// See `PROVENANCE.md`.
enum BookclubIcon {
    /// Inside a label or a chip.
    static let xs: CGFloat = 12
    /// Beside body text.
    static let sm: CGFloat = 14
    /// The default: a glyph standing on its own in a row.
    static let md: CGFloat = 18
    /// Inside a tile or an avatar-sized mark.
    static let lg: CGFloat = 20
    /// An empty-state or hero glyph.
    static let xl: CGFloat = 24
    /// The Create floating action glyph — 25% larger than the standard 24pt glyph.
    static let floatingAction: CGFloat = 30
}

enum BookclubTypeScale {
    /// Leaderboard numerals are oversized background marks, not foreground labels.
    static let leaderboardRank: CGFloat = 1.20
}

enum BookclubNoteComposerMetric {
    /// The circular send affordance. The visible disc sits inside the standard
    /// `tapTarget`, so the fill can be compact without shrinking the touch area.
    static let sendDiameter: CGFloat = 36
}

extension View {
    /// Icons are outline-only and inherit their colour, so weight is the only other
    /// axis and it is fixed globally — `foundations.md` pins stroke width for the set.
    func bookclubIcon(_ size: CGFloat = BookclubIcon.md) -> some View {
        font(.system(size: size, weight: .medium))
    }
}

/// `design-system/foundations.md` — Elevation.
///
/// Shadows are cobalt-tinted, never neutral black — that tint is what keeps them
/// "vibrant". CSS blur maps to roughly half its value as a SwiftUI shadow radius.
struct BookclubShadow {
    let color: Color
    let radius: CGFloat
    let y: CGFloat

    private static func cobalt(_ opacity: Double) -> Color {
        BookclubColor.primary.opacity(opacity)
    }

    /// Cards — `0 10px 30px rgba(36,71,224,.08)`
    static let level1 = BookclubShadow(color: cobalt(0.08), radius: 15, y: 10)
    /// Sheets — `0 14px 40px rgba(36,71,224,.12)`
    static let level2 = BookclubShadow(color: cobalt(0.12), radius: 20, y: 14)
    /// Modals — `0 20px 56px rgba(36,71,224,.16)`
    static let level3 = BookclubShadow(color: cobalt(0.16), radius: 28, y: 20)
    /// Gradient CTAs — `0 12px 28px rgba(36,71,224,.32)`
    static let cta = BookclubShadow(color: cobalt(0.32), radius: 14, y: 12)
    /// Pressed — blur *reduces* while the element scales down. A tactile push.
    static let press = BookclubShadow(color: cobalt(0.10), radius: 6, y: 4)
    /// The Club reactions artwork uses the handoff's neutral, tighter card elevation.
    static let clubReactionCard = BookclubShadow(
        color: BookclubClubReactionCardColor.overlay.opacity(BookclubClubReactionCardColor.cardShadowOpacity),
        radius: BookclubClubReactionCardMetric.cardShadowRadius,
        y: BookclubClubReactionCardMetric.cardShadowY
    )
    static let clubReactionLabel = BookclubShadow(
        color: BookclubClubReactionCardColor.overlay.opacity(BookclubClubReactionCardColor.labelShadowOpacity),
        radius: BookclubClubReactionCardMetric.labelShadowRadius,
        y: BookclubClubReactionCardMetric.labelShadowY
    )
}

extension View {
    func bookclubShadow(_ shadow: BookclubShadow) -> some View {
        self.shadow(color: shadow.color, radius: shadow.radius, y: shadow.y)
    }
}

/// `design-system/foundations.md` — Motion. Fast and springy, never floaty.
enum BookclubMotion {
    static let durationFast: Double = 0.120
    static let durationBase: Double = 0.200
    static let durationSlow: Double = 0.360
    static let durationBurst: Double = 0.600
    static let durationWaiting: Double = 2.400
    static let durationDraw: Double = 4.800
    static let durationDrawEntrance: Double = 0.420
    static let durationChangelogEntrance: Double = 0.900
    static let durationChangelogArtSettle: Double = 0.620
    static let durationChangelogStagger: Double = 0.080
    static let clubJoinInitialScale: CGFloat = 0.96

    static let pressScale: CGFloat = 0.98

    /// `cubic-bezier(.2,0,0,1)`
    static let standard = Animation.timingCurve(0.2, 0, 0, 1, duration: durationBase)
    /// `cubic-bezier(.05,.7,.1,1)` — expressive entrances.
    static let expressive = Animation.timingCurve(0.05, 0.7, 0.1, 1, duration: durationSlow)
    /// `cubic-bezier(.34,1.56,.64,1)` — toggles and thumbs. `foundations.md`: 360ms.
    static let spring = Animation.timingCurve(0.34, 1.56, 0.64, 1, duration: durationSlow)
    /// A deliberately slow tape pass. The repeated content makes the reset invisible.
    static let tape = Animation.timingCurve(0.37, 0, 0.63, 1, duration: 18)
        .repeatForever(autoreverses: false)
    /// A patient half-turn for the empty Shared Reading gate. The movement communicates
    /// that selection is pending, and Reduce Motion removes it at the call site.
    static let waiting = Animation.timingCurve(
        0.37,
        0,
        0.63,
        1,
        duration: durationWaiting
    )
    .repeatForever(autoreverses: false)
    /// Press feedback.
    static let press = Animation.timingCurve(0.2, 0, 0, 1, duration: durationFast)
    /// Exits are deliberately faster than entrances — `cubic-bezier(.2,0,0,1)`, 200ms.
    static let exit = Animation.timingCurve(0.2, 0, 0, 1, duration: durationBase)
    /// The finish-celebration spark burst — expressive, but slower, since it is the one
    /// moment on the whole screen that is meant to be watched rather than glanced past.
    static let burst = Animation.timingCurve(0.05, 0.7, 0.1, 1, duration: durationBurst)
    /// The What's new modal's one staged arrival. `foundations.md` grants it as a bounded
    /// exception to "no entrance animation": the surface appears once per release, not daily.
    static let changelogEntrance = Animation.timingCurve(
        0.05,
        0.7,
        0.1,
        1,
        duration: durationChangelogEntrance
    )
    /// The page art's focus-pull, replayed on every step so each feature arrives rather than snaps.
    static let changelogArtSettle = Animation.timingCurve(
        0.05,
        0.7,
        0.1,
        1,
        duration: durationChangelogArtSettle
    )
    /// One continuous carousel pass: a quiet start, acceleration, then a long landing.
    static let draw = Animation.timingCurve(0.76, 0, 0.18, 1, duration: durationDraw)
    /// Badges use one bounded vertical-axis turn when a detail card opens. The final
    /// front-facing state is retained under Reduce Motion.
    static let badgeTurnDuration: Double = 0.600
    static let badgeContinuousTurnDuration: Double = 16.000
    static let badgePreviewPauseDuration: Double = 3.200
    static let badgeArt: CGFloat = 72
    static let homeBadgeArt: CGFloat = 96
    static let badgeExpandedArt: CGFloat = 200
    static let badgeLightOpacity: Double = 0.16
    static let badgeSecondaryLightOpacity: Double = 0.088
    static let badgeInProgressSaturation: Double = 0.30
    static let badgeInProgressOpacity: Double = 0.80
    static let badgeLockedOpacity: Double = 0.64
    static let badgeDragSensitivity: CGFloat = 2
    static let badgeHapticThreshold: CGFloat = 24
    static let badgePerspective: CGFloat = 0.24
    static let badgeTurn = Animation.timingCurve(0.20, 0.80, 0.20, 1, duration: badgeTurnDuration)
    static let badgeContinuousTurn = Animation.linear(duration: badgeContinuousTurnDuration)
    static let badgeExpansion = Animation.timingCurve(0.20, 0, 0, 1, duration: durationBase)
    /// The award modal rises, grows past its resting size, and completes one turn.
    static let badgeAwardInitialScale: CGFloat = 0.64
    static let badgeAwardZoomOvershoot: CGFloat = 0.08
    static let badgeAwardRiseDistance: CGFloat = 144
    static let badgeAwardEntrance = Animation.timingCurve(0.05, 0.7, 0.1, 1, duration: durationBurst)
    static let badgeAwardSparkles = Animation.timingCurve(0.20, 0.80, 0.20, 1, duration: durationBurst)
    static let badgeAwardSparklesDelay: Double = 0.120
}

/// Compact Badges geometry; artwork and hit targets are intentionally independent.
enum BookclubBadgeMetric {
    static let standardColumnCount = 4
    static let narrowColumnCount = 3
    static let accessibilityColumnCount = 3
    static let narrowWidthThreshold: CGFloat = 360
    static let gridGap = BookclubSpace.s1
    static let art = BookclubMotion.badgeArt
    static let expandedArt = BookclubMotion.badgeExpandedArt
    static let progressStroke: CGFloat = 2
    static let awardMaxWidth: CGFloat = 420
}

/// `components.sheet.maxHeightFraction` — content-sized sheets leave a small amount
/// of the active window visible so their scroll view remains the overflow boundary.
enum BookclubSheetMetric {
    static let maxHeightFraction: CGFloat = 0.9
    /// The floor for a sheet whose subject is a piece of artwork: the art itself, one
    /// control, and the page rhythm around them.
    static let artMinimumHeight = BookclubMotion.badgeExpandedArt
        + BookclubSpace.controlHeight
        + BookclubSpace.stackLg
        + BookclubSpace.pageSection
    /// The floor for a short form sheet: a title, two rows of controls, and one action.
    static let formMinimumHeight = BookclubSpace.controlHeight * 4
    /// The inline navigation bar and grabber that sit above a measured list sheet.
    static let historyChromeHeight = BookclubSpace.controlHeight + BookclubSpace.stackSm
    /// The floor for the progress-history sheet: its bar and one row.
    static let historyMinimumHeight = BookclubSpace.controlHeight * 3
}

enum BookclubSelection {
    static let shellInset: CGFloat = 4
    static let innerRadius: CGFloat = 28
    static let rowHeight: CGFloat = 88
    static let carouselHeight: CGFloat = 272
    static let carouselSpacing: CGFloat = 24
    static let carouselScale: CGFloat = 0.92
    static let calendarHeight: CGFloat = 32
    static let calendarColumns = 7
    static let calendarRows = 4
    static let calendarGap: CGFloat = 3
    static let calendarDotRadius: CGFloat = 1.5
    static let sparkInitialScale: CGFloat = 0.2
    static let sparkCount = 12
    static let sparkRadius: CGFloat = 112
    static let sparkSize: CGFloat = 8
    static let sparkRotation: Double = 120
    static let quietOpacity: Double = 0.18
    static let iconWeight: Font.Weight = .light
}

/// A single burst with a complete flight and fade. The linear value is a clock for
/// the curved trajectory, not a repeating or abruptly stopped movement.
struct BookclubCompletionBurst: View {
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @State private var progress = 0.0

    var body: some View {
        ZStack {
            if !reduceMotion {
                ForEach(0..<12) { index in
                    Capsule()
                        .fill([BookclubColor.primary, BookclubColor.secondary, BookclubColor.tertiary][index % 3])
                        .frame(width: BookclubSpace.s1, height: BookclubSpace.micro)
                        .modifier(Flight(index: index, progress: progress))
                }
            }
        }
        .allowsHitTesting(false)
        .accessibilityHidden(true)
        .task(id: reduceMotion) {
            progress = 0
            guard !reduceMotion else { return }
            do {
                try await Task.sleep(for: .seconds(BookclubMotion.durationFast))
            } catch { return }
            withAnimation(.linear(duration: BookclubMotion.durationBurst * 2)) {
                progress = 1
            }
        }
    }

    nonisolated private struct Flight: AnimatableModifier {
        let index: Int
        var progress: Double

        var animatableData: Double {
            get { progress }
            set { progress = newValue }
        }

        func body(content: Content) -> some View {
            let travel = min(1, max(0, progress))
            let spread = (Double(index) / 11 - 0.5) * 2
            let rise = BookclubSpace.s6 * (1.5 + Double((index * 7) % 11) / 10)
            content
                .rotationEffect(.degrees(spread * 180 * travel))
                .offset(
                    x: spread * BookclubSpace.s6 * 2.5 * travel,
                    y: -sin(.pi * travel) * rise + BookclubSpace.s6 * 2 * travel * travel
                )
                .opacity(min(1, travel * 10) * pow(1 - travel, 0.65))
        }
    }
}

/// A softly inset tray for the book-selection controls. Cover art keeps its own edges.
struct BookclubSelectionSurface<Content: View>: View {
    var fill: Color = BookclubColor.surfaceContainerLowest
    var rim: Color = BookclubColor.surfaceContainerLow
    @ViewBuilder let content: () -> Content

    var body: some View {
        content()
            .background(fill)
            .clipShape(RoundedRectangle(cornerRadius: BookclubSelection.innerRadius, style: .continuous))
            .padding(BookclubSelection.shellInset)
            .background(rim)
            .clipShape(RoundedRectangle(cornerRadius: BookclubRadius.input, style: .continuous))
    }
}

/// The selected Club book uses unframed artwork that fades into a neutral surface.
enum BookclubSelectedBook {
    static let textTrailingInset: CGFloat = 124
    static let coverWidthFraction: CGFloat = 0.60
    static let accessibleCoverHeight: CGFloat = 180

    static let leadingFade = LinearGradient(
        stops: [
            .init(color: .clear, location: 0),
            .init(color: .black.opacity(0.12), location: 0.25),
            .init(color: .black, location: 0.78)
        ],
        startPoint: .leading,
        endPoint: .trailing
    )
    static let bottomFade = LinearGradient(
        stops: [
            .init(color: .black, location: 0),
            .init(color: .black, location: 0.72),
            .init(color: .clear, location: 1)
        ],
        startPoint: .top,
        endPoint: .bottom
    )
}

/// Geometry for the Club book drawer button. Every cover grows from the bottom edge.
/// Odd counts rise toward the middle; four covers share emphasis across the inner pair.
enum BookclubBookDeck {
    static let cardHeight: CGFloat = 214
    static let blendHeight: CGFloat = 132
    /// Where the drawer's covers dissolve into the card. The mask ramp fades the
    /// material scrim; the surface ramp lands the labels on an opaque base.
    static let blendMaskMidStop: CGFloat = 0.52
    static let blendMaskMidAlpha: Double = 0.72
    static let blendSurfaceSoftStop: CGFloat = 0.55
    static let blendSurfaceSoftAlpha: Double = 0.9
    static let blendSurfaceSolidStop: CGFloat = 0.8
    static let collectionSpread: CGFloat = 108
    static let threeCoverSpread: CGFloat = 88
    static let twoCoverSpread: CGFloat = 64
    static let baseScale: CGFloat = 0.9
    static let sideRotation: Double = 6

    static func horizontalOffset(index: Int, count: Int) -> CGFloat {
        guard count > 1 else { return 0 }

        let spread = spread(for: count)
        let step = (spread * 2) / CGFloat(count - 1)
        return -spread + (CGFloat(index) * step)
    }

    static func scale(index: Int, count: Int) -> CGFloat {
        if count == 4 {
            return index == 1 || index == 2 ? 0.95 : baseScale
        }
        guard count >= 3, !count.isMultiple(of: 2) else { return baseScale }
        let center = count / 2
        let emphasis = CGFloat(center - abs(index - center)) / CGFloat(center)
        return baseScale + ((1 - baseScale) * emphasis)
    }

    static func rotation(index: Int, count: Int) -> Angle {
        guard count > 1 else { return .zero }
        if count == 2 {
            return .degrees(index == 0 ? -sideRotation : sideRotation)
        }
        if count == 4 {
            switch index {
            case 0: return .degrees(-8)
            case 1: return .degrees(-4)
            case 2: return .degrees(4)
            default: return .degrees(8)
            }
        }

        if count.isMultiple(of: 2) {
            let half = count / 2
            if index == half - 1 || index == half {
                return .zero
            }
            if index < half {
                let distance = Double(half - 1 - index) / Double(half - 1)
                return .degrees(-sideRotation * distance)
            }
            let distance = Double(index - half) / Double(half - 1)
            return .degrees(sideRotation * distance)
        }

        let center = count / 2
        let normalizedPosition = Double(index - center) / Double(center)
        return .degrees(sideRotation * normalizedPosition)
    }

    static func zIndex(index: Int, count: Int) -> Double {
        if count.isMultiple(of: 2) {
            let leftCenter = (count / 2) - 1
            let rightCenter = count / 2
            return Double(count - min(abs(index - leftCenter), abs(index - rightCenter)))
        }
        return Double(count - abs(index - (count / 2)))
    }

    private static func spread(for count: Int) -> CGFloat {
        switch count {
        case 2: return twoCoverSpread
        case 3: return threeCoverSpread
        default: return collectionSpread
        }
    }
}

extension View {
    /// The standard Bookclub sheet chrome: card radius on the top corners, the spec
    /// scrim colour, and a visible grabber — so a sheet reads as part of this app
    /// rather than as the system's own default presentation. Apply to every sheet's
    /// content view, choosing detents by what the sheet holds: `[.medium]` for a
    /// short single-decision sheet, `[.medium, .large]` for a form or a list.
    func bookclubSheet(_ detents: Set<PresentationDetent> = [.medium]) -> some View {
        self
            .presentationDetents(detents)
            .presentationDragIndicator(.visible)
            .presentationCornerRadius(BookclubRadius.card)
            .presentationBackground(BookclubColor.surface)
    }

    /// The same sheet chrome for content whose ideal height changes while the
    /// sheet is open, such as an invitation that reveals its share payload.
    func bookclubSheet(
        _ detents: Set<PresentationDetent>,
        selection: Binding<PresentationDetent>
    ) -> some View {
        self
            .presentationDetents(detents, selection: selection)
            .presentationDragIndicator(.visible)
            .presentationCornerRadius(BookclubRadius.card)
            .presentationBackground(BookclubColor.surface)
    }

    /// A short detail surface uses a measured height, capped below the window edge so
    /// its own scroll view remains the overflow boundary for accessibility text and
    /// unusually long server copy. `minimumHeight` is the floor a surface needs before
    /// it has anything to show: an artwork sheet needs the art, a short form needs its
    /// fields, and neither should be forced to the other's size.
    func bookclubContentSizedSheet(
        contentHeight: CGFloat,
        minimumHeight: CGFloat = BookclubSheetMetric.artMinimumHeight
    ) -> some View {
        let maximumHeight = max(
            minimumHeight,
            BookclubWindow.height * BookclubSheetMetric.maxHeightFraction
        )
        let measuredHeight = min(max(contentHeight, minimumHeight), maximumHeight)
        return self
            .presentationDetents([.height(measuredHeight)])
            .presentationContentInteraction(.scrolls)
            .presentationDragIndicator(.visible)
            .presentationCornerRadius(BookclubRadius.card)
            .presentationBackground(BookclubColor.surface)
    }
}

/// A moving highlight over a `.redacted(reason: .placeholder)` block, so a loading
/// state reads as "in progress" rather than as a dead grey rectangle. Transform and
/// opacity only; the sweep stops entirely under Reduce Motion, leaving a static block.
private struct BookclubShimmer: ViewModifier {
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @State private var phase: CGFloat = -1

    func body(content: Content) -> some View {
        content
            .overlay {
                if !reduceMotion {
                    GeometryReader { proxy in
                        LinearGradient(
                            colors: [.clear, BookclubColor.surface.opacity(0.28), .clear],
                            startPoint: .leading, endPoint: .trailing
                        )
                        .frame(width: proxy.size.width * 0.6)
                        .offset(x: phase * proxy.size.width)
                    }
                    .mask(content)
                    .allowsHitTesting(false)
                }
            }
            .onAppear {
                guard !reduceMotion else { return }
                withAnimation(.linear(duration: 1.2).repeatForever(autoreverses: false)) {
                    phase = 1
                }
            }
    }
}

extension View {
    /// The standard Bookclub skeleton: `.redacted(.placeholder)` plus a shimmer sweep.
    func bookclubSkeleton() -> some View {
        self.redacted(reason: .placeholder).modifier(BookclubShimmer())
    }

    func bookclubSkeleton(label: String) -> some View {
        bookclubSkeleton()
            .allowsHitTesting(false)
            .accessibilityElement(children: .ignore)
            .accessibilityLabel(label)
    }
}

/// Reserve the same line box as the text that will replace this placeholder.
struct BookclubSkeletonLine: View {
    private let width: CGFloat?
    @ScaledMetric private var lineHeight: CGFloat
    @ScaledMetric private var inkHeight: CGFloat

    init(_ style: BookclubTextStyle, width: CGFloat? = nil) {
        self.width = width
        _lineHeight = ScaledMetric(wrappedValue: style.lineHeight, relativeTo: style.relativeTo)
        _inkHeight = ScaledMetric(wrappedValue: style.size * 0.65, relativeTo: style.relativeTo)
    }

    var body: some View {
        RoundedRectangle(cornerRadius: BookclubRadius.cover, style: .continuous)
            .fill(BookclubColor.surfaceContainerHigh)
            .frame(height: inkHeight)
            .frame(height: lineHeight)
            .frame(width: width)
            .accessibilityHidden(true)
    }
}

struct BookclubSkeletonCover: View {
    var size: BookclubCover.Size = .sm

    var body: some View {
        RoundedRectangle(cornerRadius: BookclubRadius.cover, style: .continuous)
            .fill(BookclubColor.surfaceContainerHigh)
            .frame(width: size.width, height: size.height)
            .accessibilityHidden(true)
    }
}

/// Search and the Club book picker share a cover, bibliographic text and an add action.
struct BookclubSearchLoadingRows: View {
    let label: String
    var showsDetails: Bool = true

    var body: some View {
        VStack(spacing: BookclubSpace.gutter) {
            ForEach(0..<3, id: \.self) { _ in
                BookclubCard(padding: BookclubSpace.cardPadding) {
                    HStack(alignment: .top, spacing: BookclubSpace.gutter) {
                        BookclubSkeletonCover()
                        VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                            HStack(alignment: .top, spacing: BookclubSpace.stackSm) {
                                VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                                    BookclubSkeletonLine(.headlineSm)
                                    BookclubSkeletonLine(.labelSm, width: BookclubSpace.s6 * 2)
                                    if showsDetails {
                                        BookclubSkeletonLine(.labelSm, width: BookclubSpace.s6)
                                    }
                                }
                                if showsDetails {
                                    Circle().fill(BookclubColor.surfaceContainerHigh)
                                        .frame(width: BookclubIcon.md, height: BookclubIcon.md)
                                        .frame(width: BookclubSpace.tapTarget, height: BookclubSpace.tapTarget)
                                }
                            }
                            HStack {
                                if showsDetails { Spacer(minLength: 0) }
                                RoundedRectangle(cornerRadius: BookclubRadius.pill, style: .continuous)
                                    .fill(BookclubColor.surfaceContainerHigh)
                                    .frame(width: BookclubSpace.s6 * 2, height: BookclubSpace.controlHeightSm)
                            }
                            .padding(.top, showsDetails ? 0 : BookclubSpace.s1)
                        }
                        .frame(maxWidth: .infinity, alignment: .leading)
                    }
                }
            }
        }
        .bookclubSkeleton(label: label)
    }
}

// MARK: - Typography
//
// `design-system/foundations.md` — Type.
//
// Both brand faces are bundled from `/assets/fonts` as single **variable** TTFs, so a
// weight is a coordinate on the `wght` axis rather than a separate file. Named
// instances are not usable here — Fraunces registers its default as
// `Fraunces-9ptBlack` and Plus Jakarta Sans as `PlusJakartaSans-Regular_Bold` — so
// every style states its axes outright. Fraunces also defaults to `wght 900, WONK 1`,
// which means an unset axis is not a neutral fallback but the loudest possible face.

enum BookclubFontFamily {
    /// Fraunces — display and headlines. Variable: `wght` 100–900, `opsz` 9–144,
    /// `SOFT` 0–100, `WONK` 0–1.
    static let display = "Fraunces"
    /// Plus Jakarta Sans — body, labels and every control. Variable: `wght` 200–800.
    static let body = "Plus Jakarta Sans"
}

/// OpenType axis tags as the four-byte integers CoreText wants.
enum BookclubFontAxis {
    static let weight: Int = 0x77676874        // 'wght'
    static let opticalSize: Int = 0x6f70737a   // 'opsz'
    static let softness: Int = 0x534f4654      // 'SOFT'
    static let wonk: Int = 0x574f4e4b          // 'WONK'
}

struct BookclubTextStyle {
    let family: String
    let size: CGFloat
    /// `wght` coordinate. Also the fallback weight if the face is missing.
    let weight: CGFloat
    let lineHeight: CGFloat
    let tracking: CGFloat
    let relativeTo: Font.TextStyle
    /// Extra axes beyond `wght`. Fraunces gets `opsz`, `SOFT` and `WONK`.
    let axes: [Int: CGFloat]

    private init(
        family: String,
        size: CGFloat,
        weight: CGFloat,
        lineHeight: CGFloat,
        tracking: CGFloat,
        relativeTo: Font.TextStyle,
        axes: [Int: CGFloat] = [:]
    ) {
        self.family = family
        self.size = size
        self.weight = weight
        self.lineHeight = lineHeight
        self.tracking = tracking
        self.relativeTo = relativeTo
        self.axes = axes
    }

    /// Fraunces at a display size. `opsz` tracks the point size — that is the axis's
    /// whole purpose — and `WONK` is only ever on here: its angled terminals and
    /// single-storey letterforms are charm at 48pt and noise at 24.
    private static func display(
        size: CGFloat,
        weight: CGFloat,
        lineHeight: CGFloat,
        tracking: CGFloat,
        relativeTo: Font.TextStyle,
        wonk: CGFloat = 0
    ) -> BookclubTextStyle {
        BookclubTextStyle(
            family: BookclubFontFamily.display,
            size: size,
            weight: weight,
            lineHeight: lineHeight,
            tracking: tracking,
            relativeTo: relativeTo,
            axes: [
                BookclubFontAxis.opticalSize: size,
                // A little softness off the corners. Fraunces at SOFT 0 is a sharp
                // Victorian face; this is a reading app for teenagers.
                BookclubFontAxis.softness: 22,
                BookclubFontAxis.wonk: wonk
            ]
        )
    }

    /// display-lg 48/56, Fraunces 900, -0.02em
    static let displayLg = display(
        size: 48, weight: 900, lineHeight: 56, tracking: -0.02 * 48,
        relativeTo: .largeTitle, wonk: 1
    )
    /// headline-lg 32/40 (28/34 mobile), Fraunces 800, -0.01em
    static let headlineLg = display(
        size: 28, weight: 800, lineHeight: 34, tracking: -0.01 * 28, relativeTo: .title
    )
    /// headline-md 24/32, Fraunces 700
    static let headlineMd = display(
        size: 24, weight: 700, lineHeight: 32, tracking: 0, relativeTo: .title2
    )
    /// headline-sm 20/28, Fraunces 700 — card and row titles.
    static let headlineSm = display(
        size: 20, weight: 700, lineHeight: 28, tracking: 0, relativeTo: .title3
    )
    /// body-lg 18/28, Plus Jakarta Sans 400
    static let bodyLg = BookclubTextStyle(
        family: BookclubFontFamily.body, size: 18, weight: 400,
        lineHeight: 28, tracking: 0, relativeTo: .body
    )
    /// body-md 16/24, Plus Jakarta Sans 400
    static let bodyMd = BookclubTextStyle(
        family: BookclubFontFamily.body, size: 16, weight: 400,
        lineHeight: 24, tracking: 0, relativeTo: .body
    )
    /// body-md-strong 16/24, Plus Jakarta Sans 700 — inline topic labels in body copy.
    static let bodyMdStrong = BookclubTextStyle(
        family: BookclubFontFamily.body, size: 16, weight: 700,
        lineHeight: 24, tracking: 0, relativeTo: .body
    )
    /// label-bold 14/20, Plus Jakarta Sans 700 — labels are always 700.
    static let labelBold = BookclubTextStyle(
        family: BookclubFontFamily.body, size: 14, weight: 700,
        lineHeight: 20, tracking: 0, relativeTo: .subheadline
    )
    /// `components.clubReactionCard` — Plus Jakarta Sans 14/20 at the supplied 650 weight.
    static let clubReactionAction = BookclubTextStyle(
        family: BookclubFontFamily.body, size: 14, weight: 650,
        lineHeight: 20, tracking: 0, relativeTo: .subheadline
    )
    /// label-sm 12/16, Plus Jakarta Sans 500
    static let labelSm = BookclubTextStyle(
        family: BookclubFontFamily.body, size: 12, weight: 500,
        lineHeight: 16, tracking: 0, relativeTo: .caption
    )

    /// The face at this style's axes, already scaled for the reader's text size.
    func resolved(for dynamicTypeSize: DynamicTypeSize) -> UIFont {
        var coordinates = axes
        coordinates[BookclubFontAxis.weight] = weight

        let descriptor = UIFontDescriptor(fontAttributes: [
            .family: family,
            UIFontDescriptor.AttributeName(rawValue: kCTFontVariationAttribute as String): coordinates
        ])

        // `UIFont(descriptor:size:)` never fails: an unregistered family quietly
        // resolves to the system face at the right size. Comparing the family back is
        // the only way to know whether the brand face actually loaded.
        var base = UIFont(descriptor: descriptor, size: size)
        if base.familyName != family {
            base = .systemFont(ofSize: size, weight: fallbackWeight)
        }
        return UIFontMetrics(forTextStyle: relativeTo.uiKit).scaledFont(
            for: base,
            compatibleWith: UITraitCollection(preferredContentSizeCategory: dynamicTypeSize.uiKit)
        )
    }

    /// Nearest system weight, for the one case where the brand face is unavailable.
    private var fallbackWeight: UIFont.Weight {
        switch weight {
        case 900...: return .black
        case 800..<900: return .heavy
        case 700..<800: return .bold
        case 600..<700: return .semibold
        case 500..<600: return .medium
        default: return .regular
        }
    }

}

extension DynamicTypeSize {
    /// Accessibility sizes get a distinct identity treatment so names can grow
    /// vertically instead of being squeezed or clipped into a display lockup.
    var isBookclubAccessibilitySize: Bool {
        switch self {
        case .accessibility1, .accessibility2, .accessibility3, .accessibility4, .accessibility5:
            true
        default:
            false
        }
    }

    var uiKit: UIContentSizeCategory {
        switch self {
        case .xSmall: .extraSmall
        case .small: .small
        case .medium: .medium
        case .large: .large
        case .xLarge: .extraLarge
        case .xxLarge: .extraExtraLarge
        case .xxxLarge: .extraExtraExtraLarge
        case .accessibility1: .accessibilityMedium
        case .accessibility2: .accessibilityLarge
        case .accessibility3: .accessibilityExtraLarge
        case .accessibility4: .accessibilityExtraExtraLarge
        case .accessibility5: .accessibilityExtraExtraExtraLarge
        @unknown default: .large
        }
    }
}

extension Font.TextStyle {
    fileprivate var uiKit: UIFont.TextStyle {
        switch self {
        case .largeTitle: return .largeTitle
        case .title: return .title1
        case .title2: return .title2
        case .title3: return .title3
        case .headline: return .headline
        case .subheadline: return .subheadline
        case .callout: return .callout
        case .footnote: return .footnote
        case .caption: return .caption1
        case .caption2: return .caption2
        default: return .body
        }
    }
}

extension View {
    func bookclubText(_ style: BookclubTextStyle) -> some View {
        modifier(BookclubTextModifier(style: style))
    }
}

private struct BookclubTextModifier: ViewModifier {
    let style: BookclubTextStyle
    @Environment(\.dynamicTypeSize) private var dynamicTypeSize

    func body(content: Content) -> some View {
        let face = style.resolved(for: dynamicTypeSize)
        let lineHeight = style.lineHeight * (face.pointSize / style.size)
        content.font(Font(face))
            .tracking(style.tracking)
            .lineSpacing(max(0, lineHeight - face.lineHeight))
    }
}

// MARK: - Components
//
// The contracts in `design-system/components.md`, drawn natively. Geometry and
// states are binding; the code is ours.

/// The only action affordance. Pill, always.
///
/// `solid` is the default and carries the main action. The brand gradient lives on
/// `hype` alone — see rule 4 in `design-system/CLAUDE.md`.
struct BookclubButtonStyle: ButtonStyle {
    enum Variant {
        case solid
        case ghost
        case tonal
        case text
        /// The error roles on tonal geometry: sign out, leave a club, delete an account.
        case danger
        /// The one gradient surface in the system. Not yet used — the Hype action is unbuilt.
        case hype
    }

    enum Size {
        case lg, md, sm

        var height: CGFloat {
            switch self {
            case .lg: return 56
            case .md: return 48
            case .sm: return 40
            }
        }

        /// Inline buttons pad instead of stretching.
        var horizontalPadding: CGFloat {
            switch self {
            case .lg: return 28
            case .md: return 24
            case .sm: return 18
            }
        }
    }

    var variant: Variant = .solid
    var size: Size = .lg
    var fullWidth: Bool = true
    /// Optional semantic foreground/border tint for bounded controls such as page jumps.
    /// Geometry, ghost treatment, and native hit targets remain unchanged.
    var accent: Color? = nil
    /// When true the label is held in the layout at zero opacity and a spinner is
    /// crossfaded over it, so the button never changes width mid-press.
    var isLoading: Bool = false

    // Read from the environment so `.disabled(…)` actually does something.
    @Environment(\.isEnabled) private var isEnabled

    func makeBody(configuration: Configuration) -> some View {
        let interactive = isEnabled && !isLoading
        let pressed = configuration.isPressed && interactive

        ZStack {
            configuration.label
                .opacity(isLoading ? 0 : 1)

            if isLoading {
                ProgressView()
                    .tint(foreground)
                    .accessibilityHidden(true)
            }
        }
        .bookclubText(size == .lg ? .bodyMd : .labelBold)
        .fontWeight(.bold)
        .foregroundStyle(foreground)
        .padding(.horizontal, fullWidth ? 0 : size.horizontalPadding)
        .frame(maxWidth: fullWidth ? .infinity : nil)
        .padding(.vertical, BookclubSpace.micro)
        .frame(minHeight: size.height)
        .background(background)
        .overlay {
            if variant == .ghost {
                Capsule().stroke(accent ?? BookclubColor.primary, lineWidth: BookclubRadius.ghostBorder)
            }
        }
        .clipShape(Capsule())
        .bookclubShadow(pressed ? BookclubShadow.press : (interactive ? restingShadow : BookclubShadow(color: .clear, radius: 0, y: 0)))
        .opacity(isEnabled ? 1 : 0.38)
        .scaleEffect(pressed ? BookclubMotion.pressScale : 1)
        .animation(BookclubMotion.press, value: configuration.isPressed)
        .animation(BookclubMotion.standard, value: isLoading)
    }

    @ViewBuilder
    private var background: some View {
        switch variant {
        case .solid: BookclubColor.primary
        case .tonal: BookclubColor.primaryFixed
        case .danger: BookclubColor.errorContainer
        case .hype: LinearGradient.bookclubHype
        case .ghost, .text: Color.clear
        }
    }

    private var foreground: Color {
        switch variant {
        case .solid: return BookclubColor.onPrimary
        case .tonal: return BookclubColor.onPrimaryFixedVariant
        case .danger: return BookclubColor.onErrorContainer
        case .hype: return BookclubColor.onGradient
        case .ghost, .text: return accent ?? BookclubColor.primary
        }
    }

    private var restingShadow: BookclubShadow {
        switch variant {
        case .solid: return .level1
        case .hype: return .cta
        case .ghost, .tonal, .text, .danger: return BookclubShadow(color: .clear, radius: 0, y: 0)
        }
    }
}

/// Every group of pill buttons on a page, card or sheet: one column, every button the full
/// width of its container, `stackSm` apart, main action first (solid, then ghost or tonal,
/// then text). Buttons in a group never sit side by side and never choose their own
/// alignment, so a screen cannot drift left, right or centre button by button.
///
/// Put buttons in the group with their default full-width `BookclubButtonStyle`; use
/// `fullWidth: false` only for a bounded control outside a group (page jumps, chips).
struct BookclubActionGroup<Content: View>: View {
    @ViewBuilder var content: Content

    var body: some View {
        VStack(spacing: BookclubSpace.stackSm) {
            content
        }
        .frame(maxWidth: .infinity)
    }
}

/// A bottom-right creation or addition action. The squircle label is also exposed so a
/// NavigationLink can use the same geometry without nesting a Button inside a link.
struct BookclubFloatingActionLabel: View {
    enum Size {
        case compact
        case standard
        case prominent

        var side: CGFloat {
            switch self {
            case .compact: return BookclubSpace.floatingActionCompact
            case .standard: return BookclubSpace.floatingAction
            case .prominent: return BookclubSpace.floatingActionProminent
            }
        }

        var iconSize: CGFloat {
            switch self {
            case .compact: return BookclubIcon.lg
            case .standard: return BookclubIcon.xl
            case .prominent: return BookclubIcon.floatingAction
            }
        }
    }

    enum Tone {
        case primary
        case tonal

        var fill: Color {
            switch self {
            case .primary: return BookclubColor.primary
            case .tonal: return BookclubColor.primaryFixed
            }
        }

        var icon: Color {
            switch self {
            case .primary: return BookclubColor.onPrimary
            case .tonal: return BookclubColor.onPrimaryFixedVariant
            }
        }
    }

    let systemImage: String
    var size: Size = .standard
    var tone: Tone = .primary

    private var actionShape: RoundedRectangle {
        RoundedRectangle(cornerRadius: BookclubRadius.floatingAction, style: .continuous)
    }

    var body: some View {
        Image(systemName: systemImage)
            .bookclubIcon(size.iconSize)
            .foregroundStyle(tone.icon)
            .frame(width: size.side, height: size.side)
            .background { actionShape.fill(tone.fill) }
            .clipShape(actionShape)
            .contentShape(actionShape)
            .accessibilityHidden(true)
    }
}

struct BookclubFloatingActionStyle: ButtonStyle {
    let size: BookclubFloatingActionLabel.Size
    @Environment(\.isEnabled) private var isEnabled

    func makeBody(configuration: Configuration) -> some View {
        Group {
            if isEnabled {
                configuration.label
                    .bookclubShadow(
                        configuration.isPressed ? BookclubShadow.press : BookclubShadow.level2
                    )
                    .scaleEffect(configuration.isPressed ? BookclubMotion.pressScale : 1)
            } else {
                configuration.label
                    .opacity(0.38)
            }
        }
            .frame(minWidth: size.side, minHeight: size.side)
            .animation(BookclubMotion.press, value: configuration.isPressed)
    }
}

struct BookclubFloatingAction: View {
    let systemImage: String
    let label: String
    var size: BookclubFloatingActionLabel.Size = .standard
    var tone: BookclubFloatingActionLabel.Tone = .primary
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            BookclubFloatingActionLabel(systemImage: systemImage, size: size, tone: tone)
        }
        .buttonStyle(BookclubFloatingActionStyle(size: size))
        .accessibilityLabel(label)
    }
}

/// A group of things that belong together and are separable from the page.
/// 24pt radius, no border, cobalt ambient shadow. Status signals belong in the content,
/// not on a card outline.
struct BookclubCard<Content: View>: View {
    var padding: CGFloat = 0
    /// Almost always the default. One card is allowed to carry a `BookclubAccent.fill`:
    /// the reading card on Home, which takes the colour of the book it is about.
    var fill: Color = BookclubColor.surfaceContainerLowest
    @ViewBuilder let content: () -> Content

    var body: some View {
        VStack(spacing: 0, content: content)
            .padding(padding)
            .background(fill)
            .clipShape(RoundedRectangle(cornerRadius: BookclubRadius.card, style: .continuous))
            .bookclubShadow(.level1)
    }
}

/// Text input, standing on the page rather than inside a card.
///
/// Labels and inputs stay 8pt apart. Errors take space only when present; the parent
/// owns the 24pt gap to the next field rather than inheriting an invisible helper row.
struct BookclubField: View {
    let label: String
    let placeholder: String
    @Binding var text: String
    var inputAccessibilityIdentifier: String? = nil
    var isFocused = false
    var errorMessage: String?
    var isSecure = false
    var isRevealed: Binding<Bool> = .constant(false)
    var showsVisibilityToggle = false
    var keyboardType: UIKeyboardType = .default
    var textContentType: UITextContentType?
    var submitLabel: SubmitLabel = .next
    var inputAutocapitalization: TextInputAutocapitalization = .never
    var revealLabel: String = "Show password"
    var hideLabel: String = "Hide password"
    var onSubmit: () -> Void = {}
    /// Multiline fields keep the same label, border and focus/error treatment as
    /// single-line fields while allowing the caller to choose the text geometry.
    var axis: Axis = .horizontal
    var lineLimit: ClosedRange<Int> = 1...1
    var minHeight: CGFloat = BookclubSpace.controlHeight
    var fieldAlignment: Alignment = .center

    private var hasError: Bool { errorMessage != nil }

    private var verticalPadding: CGFloat {
        switch axis {
        case .horizontal: return 0
        case .vertical: return BookclubSpace.stackMd
        }
    }

    private var border: Color {
        if hasError { return BookclubColor.error }
        return isFocused ? BookclubColor.primary : BookclubColor.outlineVariant
    }

    private var borderWidth: CGFloat {
        hasError || isFocused ? BookclubRadius.ghostBorder : BookclubRadius.hairline
    }

    var body: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.s1) {
            Text(label)
                .bookclubText(.labelBold)
                .foregroundStyle(BookclubColor.onSurfaceVariant)

            HStack(spacing: BookclubSpace.stackSm) {
                Group {
                    if isSecure && !isRevealed.wrappedValue {
                        SecureField(placeholder, text: $text, prompt: Text(placeholder).foregroundColor(BookclubColor.onSurfaceVariant))
                    } else {
                        TextField(placeholder, text: $text, prompt: Text(placeholder).foregroundColor(BookclubColor.onSurfaceVariant), axis: axis)
                    }
                }
                .bookclubText(.bodyMd)
                .foregroundStyle(BookclubColor.onSurface)
                .textInputAutocapitalization(inputAutocapitalization)
                .textContentType(textContentType)
                .autocorrectionDisabled()
                .keyboardType(keyboardType)
                .submitLabel(submitLabel)
                .lineLimit(lineLimit)
                .onSubmit(onSubmit)
                .accessibilityLabel(label)
                .modifier(BookclubOptionalAccessibilityIdentifier(identifier: inputAccessibilityIdentifier))

                if showsVisibilityToggle {
                    Button {
                        isRevealed.wrappedValue.toggle()
                    } label: {
                        Image(systemName: isRevealed.wrappedValue ? "eye.slash" : "eye")
                            .font(.system(size: 18, weight: .medium))
                            .foregroundStyle(BookclubColor.onSurfaceVariant)
                            .frame(width: BookclubSpace.tapTarget, height: BookclubSpace.tapTarget)
                            .contentShape(Rectangle())
                    }
                    .buttonStyle(.plain)
                    .accessibilityLabel(isRevealed.wrappedValue ? hideLabel : revealLabel)
                }
            }
            .padding(.leading, 20)
            .padding(.trailing, showsVisibilityToggle ? 6 : 20)
            .padding(.vertical, verticalPadding)
            .frame(minHeight: minHeight, alignment: fieldAlignment)
            .background(BookclubColor.surfaceContainerLowest)
            .clipShape(RoundedRectangle(cornerRadius: BookclubRadius.input, style: .continuous))
            .overlay {
                RoundedRectangle(cornerRadius: BookclubRadius.input, style: .continuous)
                    .stroke(border, lineWidth: borderWidth)
            }

            if let errorMessage {
                Label(errorMessage, systemImage: "exclamationmark.circle.fill")
                    .bookclubText(.labelSm)
                    .foregroundStyle(BookclubColor.error)
                    .fixedSize(horizontal: false, vertical: true)
            }
        }
        .animation(BookclubMotion.press, value: isFocused)
        .animation(BookclubMotion.press, value: hasError)
    }
}

private struct BookclubOptionalAccessibilityIdentifier: ViewModifier {
    let identifier: String?

    @ViewBuilder
    func body(content: Content) -> some View {
        if let identifier {
            content.accessibilityIdentifier(identifier)
        } else {
            content
        }
    }
}

enum BookclubNoticeTone: String, Equatable, Sendable {
    case info
    case error
    case success
}

enum BookclubNoticeLeading: String, Equatable, Sendable {
    case automatic
    case progress
    case none
}

enum BookclubNoticeSurfaceRole: String, Equatable, Sendable {
    case primaryFixed
    case errorContainer
    case tertiaryContainer
}

enum BookclubNoticeForegroundRole: String, Equatable, Sendable {
    case onPrimaryFixedVariant
    case onErrorContainer
    case onTertiary
}

struct BookclubNoticePresentation: Equatable, Sendable {
    let tone: BookclubNoticeTone
    let leading: BookclubNoticeLeading
    let surfaceRole: BookclubNoticeSurfaceRole
    let foregroundRole: BookclubNoticeForegroundRole
    let iconName: String?
    let usesProgressIndicator: Bool
    let accessibilityLabelUsesText: Bool

    static func resolve(
        tone: BookclubNoticeTone,
        leading: BookclubNoticeLeading
    ) -> BookclubNoticePresentation {
        if leading == .progress {
            return BookclubNoticePresentation(
                tone: .info,
                leading: .progress,
                surfaceRole: .primaryFixed,
                foregroundRole: .onPrimaryFixedVariant,
                iconName: nil,
                usesProgressIndicator: true,
                accessibilityLabelUsesText: true
            )
        }

        switch tone {
        case .info:
            return BookclubNoticePresentation(
                tone: tone,
                leading: leading,
                surfaceRole: .primaryFixed,
                foregroundRole: .onPrimaryFixedVariant,
                iconName: leading == .none ? nil : "info.circle",
                usesProgressIndicator: false,
                accessibilityLabelUsesText: true
            )
        case .error:
            return BookclubNoticePresentation(
                tone: tone,
                leading: leading,
                surfaceRole: .errorContainer,
                foregroundRole: .onErrorContainer,
                iconName: leading == .none ? nil : "exclamationmark.circle",
                usesProgressIndicator: false,
                accessibilityLabelUsesText: true
            )
        case .success:
            return BookclubNoticePresentation(
                tone: tone,
                leading: leading,
                surfaceRole: .tertiaryContainer,
                foregroundRole: .onTertiary,
                iconName: leading == .none ? nil : "checkmark.circle",
                usesProgressIndicator: false,
                accessibilityLabelUsesText: true
            )
        }
    }
}

/// An inline message that stays on screen. Tone and leading are semantic, so an
/// informational state can never accidentally render as a success confirmation.
struct BookclubNotice: View {
    let text: String
    let tone: BookclubNoticeTone
    let leading: BookclubNoticeLeading

    var presentation: BookclubNoticePresentation {
        BookclubNoticePresentation.resolve(tone: tone, leading: leading)
    }

    init(
        text: String,
        tone: BookclubNoticeTone = .info,
        leading: BookclubNoticeLeading = .automatic
    ) {
        self.text = text
        self.tone = tone
        self.leading = leading
    }

    /// Compatibility initializer for existing callers. `false` is informational,
    /// never a success state; transient success belongs to Toast.
    init(text: String, isError: Bool) {
        self.init(text: text, tone: isError ? .error : .info)
    }

    private var foregroundColor: Color {
        switch presentation.foregroundRole {
        case .onPrimaryFixedVariant: return BookclubColor.onPrimaryFixedVariant
        case .onErrorContainer: return BookclubColor.onErrorContainer
        case .onTertiary: return BookclubColor.onTertiary
        }
    }

    private var surfaceColor: Color {
        switch presentation.surfaceRole {
        case .primaryFixed: return BookclubColor.primaryFixed
        case .errorContainer: return BookclubColor.errorContainer
        case .tertiaryContainer: return BookclubColor.tertiaryContainer
        }
    }

    @ViewBuilder
    private var leadingView: some View {
        switch presentation.leading {
        case .automatic:
            if let iconName = presentation.iconName {
                Image(systemName: iconName)
                    .bookclubIcon(BookclubIcon.md)
            }
        case .progress:
            ProgressView()
                .tint(BookclubColor.primary)
                .accessibilityHidden(true)
        case .none:
            EmptyView()
        }
    }

    var body: some View {
        HStack(alignment: .top, spacing: BookclubSpace.stackSm) {
            leadingView

            Text(text)
                .bookclubText(.bodyMd)
                .fixedSize(horizontal: false, vertical: true)
        }
        .foregroundStyle(foregroundColor)
        .padding(BookclubSpace.cardPadding)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(surfaceColor)
        .clipShape(RoundedRectangle(cornerRadius: BookclubRadius.card, style: .continuous))
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(text)
    }
}

/// The one avatar for people and clubs: a preset picture (`avatarPreset`) or, without one, initials
/// on a token colour derived from the owner's id so the same owner keeps the same colour on every
/// screen and after every relaunch. Always circular.
struct BookclubAvatar: View {
    /// A club's own screen.
    static let clubSize: CGFloat = 72

    var name: String = ""
    /// The user or club id that selects the accent. Falls back to the name while an id is unknown.
    var id: String = ""
    var preset: String? = nil
    var size: CGFloat = BookclubSpace.avatarDefault

    private var accent: BookclubAccent { BookclubAccent.forKey(id.isEmpty ? name : id) }

    /// Up to two initials, from the first and last meaningful word. Portuguese names are full of
    /// "do"/"da"/"de", which are not initials.
    private var initials: String {
        let skipped: Set<String> = ["do", "da", "de", "dos", "das", "e", "of", "the", "and"]
        let words = name
            .split(whereSeparator: { !$0.isLetter && !$0.isNumber })
            .filter { !skipped.contains($0.lowercased()) }
        guard let first = words.first else { return "?" }
        guard let last = words.last, words.count > 1 else {
            return String(first.prefix(2)).uppercased()
        }
        return (String(first.prefix(1)) + String(last.prefix(1))).uppercased()
    }

    var body: some View {
        Group {
            if let key = AvatarPreset.resolved(preset) {
                Image(key)
                    .resizable()
                    .scaledToFill()
            } else {
                initialsView
            }
        }
        .frame(width: size, height: size)
        .clipShape(Circle())
        .accessibilityHidden(true)
    }

    private var initialsView: some View {
        Text(initials)
            .font(.system(size: size * 0.36, weight: .heavy))
            .foregroundStyle(accent.ink)
            .frame(maxWidth: .infinity, maxHeight: .infinity)
            .background(accent.fill)
    }
}

/// A small in-memory image pipeline for repeated book covers and avatars.
///
/// `AsyncImage` owns a task per view identity. Product screens redraw often enough that
/// this can briefly show its empty phase again, even when the same URL was just visible.
/// The cache keeps the fixed image slot populated across redraws and across screens in
/// the same launch. It deliberately stays in memory: the API has no cache invalidation
/// contract for image URLs yet.
@MainActor
final class BookclubImageCache {
    static let shared = BookclubImageCache()

    private let storage = NSCache<NSURL, UIImage>()

    private init() {
        storage.countLimit = 80
    }

    func image(for url: URL) -> UIImage? {
        storage.object(forKey: url as NSURL)
    }

    func insert(_ image: UIImage, for url: URL) {
        storage.setObject(image, forKey: url as NSURL)
    }
}

@MainActor
struct BookclubCachedRemoteImage<Content: View, Placeholder: View, Failure: View>: View {
    let url: URL
    @ViewBuilder let content: (UIImage) -> Content
    @ViewBuilder let placeholder: () -> Placeholder
    @ViewBuilder let failure: () -> Failure

    @State private var image: UIImage?
    @State private var loadedURL: URL?
    @State private var hasFailed = false
    @State private var activeRequestID: UUID?

    init(
        url: URL,
        @ViewBuilder content: @escaping (UIImage) -> Content,
        @ViewBuilder placeholder: @escaping () -> Placeholder,
        @ViewBuilder failure: @escaping () -> Failure
    ) {
        self.url = url
        self.content = content
        self.placeholder = placeholder
        self.failure = failure

        let cachedImage = BookclubImageCache.shared.image(for: url)
        _image = State(initialValue: cachedImage)
        _loadedURL = State(initialValue: cachedImage == nil ? nil : url)
        _activeRequestID = State(initialValue: nil)
    }

    var body: some View {
        Group {
            // `@State` survives a view's URL change. Only use that state for the
            // URL that produced it; a cached replacement can still render in the
            // first body pass before the new task starts.
            if let image = displayedImage {
                content(image)
            } else if hasFailed && loadedURL == url {
                failure()
            } else {
                placeholder()
            }
        }
        .task(id: url) {
            let requestID = UUID()
            activeRequestID = requestID
            await load(for: url, requestID: requestID)
        }
    }

    private var displayedImage: UIImage? {
        if loadedURL == url {
            return image
        }
        return BookclubImageCache.shared.image(for: url)
    }

    private func load(for requestedURL: URL, requestID: UUID) async {
        if let cached = BookclubImageCache.shared.image(for: requestedURL) {
            guard isCurrent(requestID) else { return }
            image = cached
            loadedURL = requestedURL
            hasFailed = false
            return
        }

        // Clear the previous URL before awaiting. `loadedURL` also fences any
        // completion from an obsolete task from becoming the current failure or
        // image if SwiftUI has already started a replacement task.
        image = nil
        loadedURL = nil
        hasFailed = false

        do {
            let (data, response) = try await URLSession.shared.data(from: requestedURL)
            guard isCurrent(requestID),
                  let http = response as? HTTPURLResponse,
                  200..<300 ~= http.statusCode,
                  let decoded = UIImage(data: data) else {
                guard isCurrent(requestID) else { return }
                loadedURL = requestedURL
                hasFailed = true
                return
            }

            guard isCurrent(requestID) else { return }
            BookclubImageCache.shared.insert(decoded, for: requestedURL)
            image = decoded
            loadedURL = requestedURL
        } catch is CancellationError {
            return
        } catch {
            guard isCurrent(requestID) else { return }
            loadedURL = requestedURL
            hasFailed = true
        }
    }

    private func isCurrent(_ requestID: UUID) -> Bool {
        !Task.isCancelled && activeRequestID == requestID
    }
}

/// A chip used as a single-choice option rather than a
/// filter.
///
/// The pill paints at the spec's 36pt but takes a 44pt hit area, and the label keeps
/// one weight in both states so selecting never reflows the row.
struct BookclubChip: View {
    let label: String
    var isSelected: Bool
    var action: () -> Void
    var allowsMultiline = false
    var fillsWidth = false
    var unselectedAccent: BookclubAccent? = nil

    var body: some View {
        let unselectedForeground = unselectedAccent?.ink ?? BookclubColor.onSurfaceVariant
        let unselectedFill = unselectedAccent?.fill.opacity(BookclubColor.primaryTint16Opacity)
            ?? BookclubColor.surfaceContainerLowest

        Button(action: action) {
            Text(label)
                .bookclubText(.labelBold)
                .foregroundStyle(isSelected ? BookclubColor.onPrimaryFixedVariant : unselectedForeground)
                .lineLimit(allowsMultiline ? nil : 1)
                .multilineTextAlignment(allowsMultiline ? .center : .leading)
                .fixedSize(horizontal: false, vertical: allowsMultiline)
                .padding(.horizontal, 16)
                .padding(.vertical, allowsMultiline ? 8 : 0)
                .frame(maxWidth: fillsWidth ? .infinity : nil)
                .frame(height: allowsMultiline ? nil : 36)
                .background(isSelected ? BookclubColor.primaryFixed : unselectedFill)
                .overlay {
                    if !isSelected {
                        Capsule().stroke(
                            BookclubColor.outlineVariant,
                            lineWidth: BookclubRadius.hairline
                        )
                    }
                }
                .clipShape(Capsule())
                .frame(minHeight: BookclubSpace.tapTarget)
                .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .animation(BookclubMotion.press, value: isSelected)
        .accessibilityAddTraits(isSelected ? [.isButton, .isSelected] : .isButton)
    }
}

/// A compact two-way layout switch. The selected state uses the tonal action
/// treatment; the control changes presentation only and never changes a filter.
enum BookclubViewMode: Hashable {
    case grid
    case list
}

struct BookclubViewModeToggle: View {
    @Binding var mode: BookclubViewMode
    let gridLabel: String
    let listLabel: String

    var body: some View {
        HStack(spacing: BookclubRadius.hairline) {
            button(
                mode: .grid,
                systemImage: "square.grid.2x2",
                label: gridLabel
            )

            button(
                mode: .list,
                systemImage: "list.bullet",
                label: listLabel
            )
        }
        .padding(BookclubRadius.hairline)
        .background(BookclubColor.surfaceContainerLow)
        .clipShape(Capsule())
        .animation(BookclubMotion.press, value: mode)
        .accessibilityElement(children: .contain)
    }

    private func button(
        mode buttonMode: BookclubViewMode,
        systemImage: String,
        label: String
    ) -> some View {
        Button {
            mode = buttonMode
        } label: {
            Image(systemName: systemImage)
                .bookclubIcon(BookclubIcon.md)
                .foregroundStyle(
                    mode == buttonMode
                        ? BookclubColor.onPrimaryFixedVariant
                        : BookclubColor.onSurfaceVariant
                )
                .frame(width: BookclubSpace.tapTarget, height: BookclubSpace.tapTarget)
                .background(
                    mode == buttonMode
                        ? BookclubColor.primaryFixed
                        : Color.clear
                )
                .clipShape(Capsule())
                .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .accessibilityLabel(label)
        .accessibilityAddTraits(mode == buttonMode ? [.isSelected] : [])
    }
}

/// `design-system/components.md` — Badge.
///
/// A non-interactive status mark: pill, `label-sm`, and **the tone carries the meaning**.
/// It exists because three surfaces were each drawing their own and none of them agreed:
/// the book screen typeset a 26pt capsule inline, the club member row typeset a 40pt one
/// at `controlHeightSm` — a control height on something that is not a control — and the
/// club book row drew its status as bare `label-bold` in `primary`, which gave "Reading
/// now" and "Not started" the same colour and the same weight. A reader could not tell
/// the two apart at a glance, which is the entire job of a status mark.
struct BookclubStatusBadge: View {
    /// `components.md`: tones map to the colour **roles**, or to an accent pair for a
    /// fact that is not a status. Nothing here is free to pick a colour by hand.
    enum Tone: Equatable {
        /// A settled fact with no state in it. The quietest badge there is.
        case neutral
        /// Cobalt. A role or a permission — something acted on somewhere else.
        case primary
        /// Mint, and only ever reading progress. `tertiaryContainer` is a mid-tone rather
        /// than a pale ground, so the 10% tint is the one quiet mint surface the ramp has.
        case progress
        case error
        /// A warm, non-status fact. Ratings use the amber accent pair.
        case rating
        /// A fact that is **not** a status: which club a book is being read with. Ink on
        /// its own fill at 100%, never a role colour at low opacity.
        case accent(BookclubAccent)

        var fill: Color {
            switch self {
            case .neutral: return BookclubColor.surfaceContainerHigh
            case .primary: return BookclubColor.primaryFixed
            case .progress: return BookclubColor.tertiaryTint10
            case .error: return BookclubColor.errorContainer
            case .rating: return BookclubAccent.amber.fill
            case let .accent(accent): return accent.fill
            }
        }

        var ink: Color {
            switch self {
            case .neutral: return BookclubColor.onSurfaceVariant
            case .primary: return BookclubColor.onPrimaryFixedVariant
            case .progress: return BookclubColor.tertiary
            case .error: return BookclubColor.onErrorContainer
            case .rating: return BookclubAccent.amber.ink
            case let .accent(accent): return accent.ink
            }
        }
    }

    let label: String
    var tone: Tone = .neutral
    /// Optional semantic mark. Most badges stay text-only; identity facts such as
    /// account verification may carry one small symbol without inventing a new shape.
    var systemImage: String? = nil

    private var resolvedSystemImage: String? {
        systemImage ?? (tone == .rating ? "star.fill" : nil)
    }

    var body: some View {
        HStack(spacing: BookclubSpace.inlineIconLabel) {
            if let resolvedSystemImage {
                Image(systemName: resolvedSystemImage)
                    .bookclubIcon(BookclubIcon.xs)
                    .accessibilityHidden(true)
            }

            Text(label)
                .bookclubText(.labelSm)
                .lineLimit(1)
        }
        .foregroundStyle(tone.ink)
        .padding(.horizontal, BookclubSpace.stackSm)
        .frame(minHeight: BookclubSpace.badgeHeight)
        .background(tone.fill)
        .clipShape(Capsule())
        .accessibilityAddTraits(.isStaticText)
    }
}

/// `design-system/components.md` — Community rating.
///
/// What Bookclub readers think of a book, as its own element: a cobalt-tinted rounded
/// rectangle that opens with the "BC" mark, then the star value and the voter count. It is
/// deliberately not a `BookclubStatusBadge`: that is a pill reserved for status facts and
/// the amber pill beside it is Google's rating, so a lone star here would be ambiguous.
/// The count is part of the fact, so it is always drawn with the average ("1 voter").
///
/// Drawn only when the API sent a rating; there is no zero state. One accessibility
/// element, because the label, value and count are one sentence.
struct BookclubCommunityRating: View {
    enum Style {
        /// The tinted badge used on detail screens.
        case badge
        /// Reader dots, a star and the average, on the card: no fill, so it never matches the tonal
        /// Add button. The voter count is left to the details view.
        case inline
    }

    let rating: CommunityRating
    var language: AppLanguage
    var style: Style = .badge

    private var copy: BookclubCopy { BookclubCopy(language: language) }

    @ViewBuilder
    var body: some View {
        if style == .inline {
            HStack(spacing: BookclubSpace.inlineIconLabel) {
                readerDots
                Image(systemName: "star.fill")
                    .bookclubIcon(BookclubIcon.xs)
                    .foregroundStyle(BookclubColor.primary)
                Text(copy.communityRatingAverage(rating.average))
                    .bookclubText(.labelBold)
                    .foregroundStyle(BookclubColor.onSurface)
            }
            .accessibilityElement(children: .ignore)
            .accessibilityLabel(copy.communityRatingAccessibility(average: rating.average, count: rating.count))
            .accessibilityIdentifier("community-rating")
        } else {
            badge
        }
    }

    /// Three overlapping reader dots say "other readers" without a label; the count lives on the
    /// details view and in the accessibility label.
    private var readerDots: some View {
        HStack(spacing: -BookclubSpace.inlineIconLabel) {
            ForEach(Array([BookclubColor.primaryFixed, BookclubColor.tertiaryContainer, BookclubColor.secondaryContainer].enumerated()), id: \.offset) { _, tint in
                Circle()
                    .fill(tint)
                    .frame(width: BookclubIcon.sm, height: BookclubIcon.sm)
            }
        }
        .accessibilityHidden(true)
    }

    private var badge: some View {
        (
            Text(copy.communityRatingMark).fontWeight(.bold)
            + Text("  ")
            + Text(Image(systemName: "star.fill"))
            + Text(" \(copy.communityRatingAverage(rating.average))")
            + Text(" \u{00B7} \(copy.communityRatingVoters(rating.count))")
        )
        .bookclubText(.labelSm)
        .foregroundStyle(BookclubColor.onPrimaryFixedVariant)
        .padding(.horizontal, BookclubSpace.stackSm)
        .padding(.vertical, BookclubSpace.inlineIconLabel)
        .frame(minHeight: BookclubSpace.badgeHeight)
        .background(BookclubColor.primaryFixed)
        .clipShape(RoundedRectangle(cornerRadius: BookclubRadius.sm, style: .continuous))
        .fixedSize(horizontal: false, vertical: true)
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(copy.communityRatingAccessibility(average: rating.average, count: rating.count))
        .accessibilityIdentifier("community-rating")
    }
}

private struct BookclubTapeWidthKey: PreferenceKey {
    static let defaultValue: CGFloat = 0

    static func reduce(value: inout CGFloat, nextValue: () -> CGFloat) {
        value = max(value, nextValue())
    }
}

/// A club connection marker for the book screen. It behaves like a physical strip of
/// tape across the top of the page: the club identity repeats with small star marks,
/// and the strip moves only to keep a live shared reading visible at a glance.
struct BookclubClubTape: View {
    enum Activity: Equatable {
        case reading
        case inactive

        var animates: Bool { self == .reading }
        var saturation: Double {
            self == .reading ? 1 : BookclubEmphasis.clubTapeInactiveSaturation
        }
    }

    let clubName: String
    let activity: Activity

    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @State private var offset: CGFloat = 0
    @State private var segmentWidth: CGFloat = 0

    private var accent: BookclubAccent {
        BookclubAccent.forKey(clubName)
    }

    private var shouldAnimate: Bool {
        activity.animates && !reduceMotion
    }

    var body: some View {
        GeometryReader { _ in
            HStack(spacing: 0) {
                ForEach(0..<4, id: \.self) { _ in
                    tapeSegment
                }
            }
            .offset(x: shouldAnimate ? offset : 0)
            .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .leading)
            .clipped()
            .background(accent.fill)
            .saturation(activity.saturation)
            .clipShape(Capsule())
            .onPreferenceChange(BookclubTapeWidthKey.self) { width in
                guard width > 0, abs(width - segmentWidth) > 0.5 else { return }
                segmentWidth = width
                updateMotion(for: width)
            }
            .onChange(of: reduceMotion) { _, _ in
                updateMotion(for: segmentWidth)
            }
            .onChange(of: activity) { _, _ in
                updateMotion(for: segmentWidth)
            }
        }
        .frame(height: BookclubSpace.controlHeightSm)
        .accessibilityElement(children: .combine)
    }

    private var tapeSegment: some View {
        HStack(spacing: BookclubSpace.stackSm) {
            ForEach(0..<3, id: \.self) { _ in
                Image(systemName: "star.fill")
                    .bookclubIcon(BookclubIcon.xs)
                    .foregroundStyle(accent.ink)
                    .accessibilityHidden(true)

                Text(clubName)
                    .bookclubText(.labelBold)
                    .foregroundStyle(accent.ink)
                    .lineLimit(1)
            }
        }
        // The trailing space becomes the next segment's star-to-text rhythm. Keeping it
        // equal to the stack spacing makes every star-name-star interval identical,
        // including the invisible animation seam.
        .padding(.trailing, BookclubSpace.stackSm)
        .fixedSize(horizontal: true, vertical: false)
        .background {
            GeometryReader { proxy in
                Color.clear.preference(key: BookclubTapeWidthKey.self, value: proxy.size.width)
            }
        }
    }

    private func updateMotion(for width: CGFloat) {
        guard width > 0 else { return }
        withAnimation(nil) { offset = 0 }
        guard shouldAnimate else { return }
        withAnimation(BookclubMotion.tape) {
            offset = -width
        }
    }
}

/// Pinned bottom chrome. The selected item is marked by colour, by a filled glyph *and*
/// by the indicator that slides to it — never by colour alone.
///
/// The label keeps one weight in both states on purpose: bolding the selected item
/// re-lays out the row every time a reader changes tabs.
/// The height of `BookclubTabBar`, measured rather than assumed: it grows with Dynamic
/// Type, and the pages behind it have to reserve exactly as much as it takes.
struct BookclubTabBarHeightKey: PreferenceKey {
    static let defaultValue: CGFloat = 0

    static func reduce(value: inout CGFloat, nextValue: () -> CGFloat) {
        value = max(value, nextValue())
    }
}

struct BookclubTabBar<Tab: Hashable>: View {
    struct Item: Identifiable {
        let tab: Tab
        let label: String
        let icon: String
        /// SF Symbols ship a filled twin for most glyphs; it reads as "you are here"
        /// even where colour does not survive (greyscale, low vision, sunlight).
        var selectedIcon: String?

        var id: Tab { tab }
    }

    let items: [Item]
    @Binding var selection: Tab

    @Namespace private var indicator
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @Environment(\.accessibilityReduceTransparency) private var reduceTransparency
    @Environment(\.colorSchemeContrast) private var colorSchemeContrast

    private var usesSolidChrome: Bool {
        reduceTransparency || colorSchemeContrast == .increased
    }

    var body: some View {
        HStack(spacing: BookclubSpace.tightGap) {
            ForEach(items) { item in
                let isSelected = item.tab == selection

                Button {
                    selection = item.tab
                } label: {
                    VStack(spacing: BookclubSpace.inlineIconLabel) {
                        Image(systemName: isSelected ? (item.selectedIcon ?? item.icon) : item.icon)
                            .bookclubIcon(BookclubIcon.lg)
                            .frame(height: BookclubIcon.lg)
                            .symbolEffect(.bounce, options: .speed(1.6), value: isSelected)

                        Text(item.label)
                            .bookclubText(.labelSm)
                    }
                    .foregroundStyle(isSelected ? BookclubColor.primary : BookclubColor.onSurfaceVariant)
                    .padding(.vertical, BookclubSpace.micro)
                    .frame(maxWidth: .infinity, minHeight: BookclubSpace.tapTarget)
                    .background {
                        // One capsule for the whole bar, handed from item to item — so it
                        // travels instead of blinking out and back in somewhere else.
                        if isSelected {
                            Capsule()
                                .fill(BookclubColor.primaryTint10)
                                .matchedGeometryEffect(id: "selection", in: indicator)
                        }
                    }
                    .contentShape(Rectangle())
                }
                .buttonStyle(.plain)
                .accessibilityIdentifier("tab.\(String(describing: item.tab))")
                .accessibilityAddTraits(isSelected ? [.isButton, .isSelected] : .isButton)
            }
        }
        .animation(reduceMotion ? nil : BookclubMotion.spring, value: selection)
        .sensoryFeedback(.selection, trigger: selection)
        .padding(.horizontal, BookclubSpace.s1)
        .padding(.top, BookclubSpace.stackXs)
        .padding(.bottom, BookclubSpace.s1)
        .background {
            GeometryReader { proxy in
                Color.clear.preference(key: BookclubTabBarHeightKey.self, value: proxy.size.height)
            }
        }
        .background(alignment: .top) {
            Group {
                if usesSolidChrome {
                    BookclubColor.surfaceContainerLowest
                } else {
                    Rectangle()
                        .fill(.ultraThinMaterial)
                        .overlay(
                            BookclubColor.surfaceContainerLowest.opacity(
                                BookclubColor.navigationChromeSurfaceOpacity
                            )
                        )
                }
            }
            .ignoresSafeArea(edges: .bottom)
            .overlay(alignment: .top) {
                Rectangle()
                    .fill(BookclubColor.surfaceContainerHigh)
                    .frame(height: BookclubRadius.hairline)
            }
        }
    }
}

/// Title + subtitle block used by every auth screen.
///
/// Left-aligned, always: a centred logo-over-title-over-subtitle stack is the single
/// most recognisable template layout there is.
struct BookclubAuthHeader: View {
    let title: String
    let subtitle: String

    var body: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.labelControl) {
            Text(title)
                .bookclubText(.headlineLg)
                .foregroundStyle(BookclubColor.onSurface)
                .fixedSize(horizontal: false, vertical: true)

            Text(subtitle)
                .bookclubText(.bodyMd)
                .foregroundStyle(BookclubColor.onSurfaceVariant)
                .fixedSize(horizontal: false, vertical: true)
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }
}

/// Identity names keep their screen role at standard sizes (Home uses display, Account
/// uses headline) and converge on a scaled headline at accessibility sizes. Both
/// compositions grow vertically as needed so a person's name is never ellipsized or
/// shrunk.
struct BookclubIdentityName: View {
    let name: String
    let color: Color
    let standardStyle: BookclubTextStyle

    @Environment(\.dynamicTypeSize) private var dynamicTypeSize

    init(
        name: String,
        color: Color = BookclubColor.onSurface,
        standardStyle: BookclubTextStyle = .displayLg
    ) {
        self.name = name
        self.color = color
        self.standardStyle = standardStyle
    }

    var body: some View {
        Text(name)
            .bookclubText(
                dynamicTypeSize.isBookclubAccessibilitySize
                    ? .headlineLg
                    : standardStyle
            )
            .foregroundStyle(color)
            .fixedSize(horizontal: false, vertical: true)
    }
}

/// The reading-room artwork used as an image rather than as wallpaper: it fills the
/// top of the screen and dissolves into `--surface` so the type below sits on paper,
/// not on a photograph.
///
/// `heightFraction` is of the whole screen, so the crop is the same shape on every
/// device instead of stretching with the safe area.
struct BookclubHeroArtwork: View {
    var heightFraction: CGFloat = 0.5

    var body: some View {
        GeometryReader { proxy in
            let height = proxy.size.height * heightFraction
            // The illustration sits on a black ground, so its top band is empty. Crop it
            // off rather than fading a black edge into a paper-white page.
            let topCrop = height * 0.16

            Image("ReadingRoom")
                .resizable()
                .scaledToFill()
                .frame(width: proxy.size.width, height: height + topCrop)
                .offset(y: -topCrop)
                .frame(width: proxy.size.width, height: height)
                .clipped()
                .overlay(alignment: .bottom) {
                    LinearGradient(
                        stops: [
                            .init(color: BookclubColor.surface.opacity(0), location: 0),
                            .init(color: BookclubColor.surface.opacity(0.9), location: 0.55),
                            // Opaque well before the bottom, so the image's own edge never
                            // shows as a seam against the page.
                            .init(color: BookclubColor.surface, location: 0.8),
                            .init(color: BookclubColor.surface, location: 1)
                        ],
                        startPoint: .top,
                        endPoint: .bottom
                    )
                    .frame(height: height * 0.68)
                }
                .frame(maxHeight: .infinity, alignment: .top)
        }
        .allowsHitTesting(false)
        .accessibilityHidden(true)
    }
}

/// A quiet illustration treatment for the first-place reading leaderboard row.
///
/// The artwork lives at the trailing edge and fades in from the leading edge so the
/// reader name, rank, avatar and page count stay primary. It is decorative, not a
/// replacement for book or avatar art.
struct BookclubClubBookArtwork: View {
    var body: some View {
        Image("ClubReadingBook")
            .resizable()
            .scaledToFill()
            .frame(maxWidth: .infinity, maxHeight: .infinity)
            .clipped()
            .mask {
                LinearGradient(
                    stops: [
                        .init(color: .clear, location: 0),
                        .init(color: .black, location: 0.34),
                        .init(color: .black, location: 1)
                    ],
                    startPoint: .leading,
                    endPoint: .trailing
                )
            }
            .opacity(0.24)
            .allowsHitTesting(false)
            .accessibilityHidden(true)
    }
}

/// A semantic page backdrop. `none` is the default for content whose readability or
/// interaction state should remain completely flat; the other modes select a paired
/// light/dark illustration from the generated iOS asset catalog.
enum PageBackdrop: Equatable {
    case none
    case home
    case clubDetail
    case literary
    case achievements
    case reactions

    fileprivate func assetName(for colorScheme: ColorScheme) -> String? {
        switch (self, colorScheme) {
        case (.none, _): nil
        case (.home, .light): "PageBackdropHomeLight"
        case (.home, .dark): "PageBackdropHomeDark"
        case (.clubDetail, .light): "PageBackdropClubDetailLight"
        case (.clubDetail, .dark): "PageBackdropClubDetailDark"
        case (.literary, .light): "PageBackdropLiteraryLight"
        case (.literary, .dark): "PageBackdropLiteraryDark"
        case (.achievements, .light): "PageBackdropAchievementsLight"
        case (.achievements, .dark): "PageBackdropAchievementsDark"
        case (.reactions, .light): "PageBackdropReactionsLight"
        case (.reactions, .dark): "PageBackdropReactionsDark"
        @unknown default: nil
        }
    }
}

/// Controls whether a page backdrop belongs to the viewport chrome or to the scrolling
/// content. Most pages use the viewport treatment; Home keeps the artwork present through
/// its full content surface so a short page does not trail into an empty terminal surface.
enum BookclubPageBackdropExtent: Equatable {
    case viewport
    case content
}

/// Decorative page art is normally constrained to the top of the viewport. The generated
/// masters already contain the approved artwork-to-surface fade, so runtime only clips the
/// viewport treatment at the contract's 40% fade boundary and never double-fades it.
struct BookclubPageBackdrop: View {
    let mode: PageBackdrop
    var extent: BookclubPageBackdropExtent = .viewport

    @Environment(\.colorScheme) private var colorScheme

    private enum Contract {
        static let fadeCompletion: CGFloat = 0.40
    }

    private func validatedAssetName(for colorScheme: ColorScheme) -> String? {
        let assetName = mode.assetName(for: colorScheme)
        #if DEBUG
        if let assetName {
            assert(
                UIImage(named: assetName) != nil,
                "Missing generated page backdrop asset: \(assetName)"
            )
        }
        #endif
        return assetName
    }

    var body: some View {
        Group {
            if let assetName = validatedAssetName(for: colorScheme) {
                if extent == .content {
                    Image(assetName)
                        .resizable()
                        .scaledToFill()
                        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .top)
                        .clipped()
                } else {
                    GeometryReader { proxy in
                        Image(assetName)
                            .resizable()
                            .scaledToFill()
                            // Keep the source master at the viewport's aspect ratio before
                            // clipping its top 40%. Cropping the image into the shorter clip
                            // frame would rescale a phone-shaped master and cut away its fade.
                            .frame(
                                width: proxy.size.width,
                                height: proxy.size.height,
                                alignment: .top
                            )
                            // Each generated master is already a phone-shaped composition
                            // with the approved terminal surface and fade. Clipping at 40% of
                            // the viewport preserves that source treatment without applying
                            // another alpha or mask.
                            .frame(
                                width: proxy.size.width,
                                height: proxy.size.height * Contract.fadeCompletion,
                                alignment: .top
                            )
                            .clipped()
                    }
                }
            }
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .top)
        .allowsHitTesting(false)
        .accessibilityHidden(true)
    }
}

/// Auth keeps its established animated reading-room texture, but it is an explicit
/// decoration separate from semantic page backdrops. No product page can inherit it by
/// accident, and it remains decorative to both hit testing and assistive technology.
enum BookclubPageDecoration: Equatable {
    case none
    case authPattern
}

struct BookclubAuthPatternBackground: View {
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @State private var isDrifting = false

    private static let tileRatio: CGFloat = 1122.0 / 1402.0
    private static let period: Double = 48
    private static let tint: Double = 0.06

    var body: some View {
        GeometryReader { proxy in
            let tileHeight = max(proxy.size.width * Self.tileRatio, 1)
            let count = Int((proxy.size.height / tileHeight).rounded(.up)) + 2

            VStack(spacing: BookclubSpace.zero) {
                ForEach(0..<count, id: \.self) { _ in
                    Image("ReadingRoom")
                        .resizable()
                        .scaledToFill()
                        .frame(width: proxy.size.width, height: tileHeight)
                        .clipped()
                        .mask {
                            LinearGradient(
                                stops: [
                                    .init(color: .clear, location: 0),
                                    .init(color: .black, location: 0.32),
                                    .init(color: .black, location: 0.68),
                                    .init(color: .clear, location: 1)
                                ],
                                startPoint: .top,
                                endPoint: .bottom
                            )
                        }
                }
            }
            .frame(width: proxy.size.width, alignment: .top)
            .opacity(Self.tint)
            .offset(y: isDrifting ? -tileHeight : 0)
            .animation(
                reduceMotion
                    ? nil
                    : .linear(duration: Self.period).repeatForever(autoreverses: false),
                value: isDrifting
            )
            .onAppear { isDrifting = true }
        }
        .clipped()
        .allowsHitTesting(false)
        .accessibilityHidden(true)
    }
}

/// The safe area as the window reports it. A scroll view hands its own reader an inset of
/// zero — it spends the inset on content rather than on its bounds — so anything drawn over
/// the status bar has to ask the window instead.
@MainActor
enum BookclubWindow {
    static var height: CGFloat {
        guard let scene = UIApplication.shared.connectedScenes
            .compactMap({ $0 as? UIWindowScene })
            .first(where: { $0.activationState == .foregroundActive }) else {
            return 800
        }
        return scene.windows.first(where: \.isKeyWindow)?.bounds.height
            ?? scene.screen.bounds.height
    }

    static var topInset: CGFloat {
        UIApplication.shared.connectedScenes
            .compactMap { $0 as? UIWindowScene }
            .first { $0.activationState == .foregroundActive }?
            .windows.first(where: \.isKeyWindow)?
            .safeAreaInsets.top ?? 0
    }
}

/// Semantic rhythm for the page scaffold. Page sections are deliberately looser than
/// form fields/groups, while both remain tied to the token layer rather than literals.
enum BookclubPageFlow: Equatable {
    case page
    case form

    fileprivate var sectionSpacing: CGFloat {
        switch self {
        case .page: BookclubSpace.pageSection
        case .form: BookclubSpace.fieldGroup
        }
    }
}

/// Page scaffold — flat `--surface`, 20px mobile margins, and an explicit semantic
/// flow. A page's siblings use 40px; a form's groups use 24px. Background art is opt-in
/// by semantic mode and never participates in layout or hit testing.
struct BookclubPage<Content: View>: View {
    var flow: BookclubPageFlow = .page
    var backdrop: PageBackdrop = .none
    var backdropExtent: BookclubPageBackdropExtent = .viewport
    var decoration: BookclubPageDecoration = .none
    var topPadding: CGFloat = BookclubSpace.stackMd
    var bottomPadding: CGFloat = BookclubSpace.pageEnd
    /// Full-screen pages cover the device status-bar inset while sheets already
    /// receive their own presentation safe area and must not paint that band again.
    var showsTopScrim = true
    @ViewBuilder let content: () -> Content

    @State private var topInset: CGFloat = 0
    @Environment(\.accessibilityReduceTransparency) private var reduceTransparency
    @Environment(\.colorSchemeContrast) private var colorSchemeContrast

    private var usesSolidChrome: Bool {
        reduceTransparency || colorSchemeContrast == .increased
    }

    var body: some View {
        // The background is painted behind the scroll view rather than beside it in a
        // stack: a sibling that ignores the safe area drags the whole stack past it, and
        // the last card on every page ends up parked under the tab bar, unreachable.
        ScrollView {
            VStack(alignment: .leading, spacing: flow.sectionSpacing, content: content)
                // A vertical scroll view otherwise accepts the ideal width of sparse
                // content. Pushed destinations with a short card then expose the
                // NavigationStack behind the page as two side gutters. The page
                // contract owns the viewport; content still observes the canonical
                // horizontal inset below.
                .frame(maxWidth: .infinity, alignment: .leading)
                .padding(.horizontal, BookclubSpace.pageHorizontalInset)
                .padding(.top, topPadding)
                .padding(.bottom, bottomPadding)
                .background {
                    if backdropExtent == .content {
                        BookclubPageBackdrop(mode: backdrop, extent: .content)
                    }
                }
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity)
        .scrollDismissesKeyboard(.interactively)
        // A scroll view takes the top inset as a content inset rather than a bound, so
        // whatever is scrolling passes straight under the clock and the island. The band
        // covers that strip and fades out below it — nothing is pushed down, so no page
        // loses a screenful of room to a status bar.
        .overlay(alignment: .top) {
            if showsTopScrim { topScrim }
        }
        .background {
            ZStack {
                BookclubColor.surface

                if decoration == .authPattern {
                    BookclubAuthPatternBackground()
                }

                if backdropExtent == .viewport {
                    BookclubPageBackdrop(mode: backdrop)
                }
            }
            // Paint through the bottom inset as well. This only extends the background
            // layer; the measured clear tab-bar spacer still keeps the scroll content
            // above the bar, so the page never exposes a system-white stripe at the end.
            .ignoresSafeArea(.container, edges: [.top, .horizontal, .bottom])
        }
        .onAppear {
            topInset = showsTopScrim ? BookclubWindow.topInset : 0
        }
    }

    /// The band is the device's own inset plus a short fade, so nothing here guesses at a
    /// status bar height. Flat and auth pages keep the original solid surface band; a
    /// semantic backdrop gets the same material chrome as the tab bar, unless an
    /// accessibility setting requests a solid surface.
    private var topScrim: some View {
        VStack(spacing: BookclubSpace.zero) {
            topScrimSurface
                .frame(height: topInset)

            LinearGradient(
                colors: [BookclubColor.surface, BookclubColor.surface.opacity(0)],
                startPoint: .top,
                endPoint: .bottom
            )
            .frame(height: BookclubSpace.stackSm)
        }
        .ignoresSafeArea(.container, edges: .top)
        .allowsHitTesting(false)
        .accessibilityHidden(true)
    }

    @ViewBuilder
    private var topScrimSurface: some View {
        if backdrop == .none || usesSolidChrome {
            BookclubColor.surface
        } else {
            Rectangle()
                .fill(.ultraThinMaterial)
                .overlay(
                    BookclubColor.surface.opacity(
                        BookclubColor.navigationChromeSurfaceOpacity
                    )
                )
        }
    }
}

/// Section titles share the prominent Fraunces hierarchy established on Club detail.
struct BookclubSectionHeader: View {
    let title: String
    var count: Int? = nil
    var actionLabel: String?
    var action: (() -> Void)?

    var body: some View {
        HStack(alignment: .firstTextBaseline, spacing: BookclubSpace.stackSm) {
            HStack(alignment: .firstTextBaseline, spacing: BookclubSpace.s1) {
                Text(title)
                    .bookclubText(.headlineLg)
                    .foregroundStyle(BookclubColor.onSurface)
                    .accessibilityAddTraits(.isHeader)

                if let count {
                    Text(verbatim: String(count))
                        .bookclubText(.labelSm)
                        .foregroundStyle(BookclubColor.onSurface.opacity(BookclubEmphasis.sectionHeaderCountOpacity))
                        .monospacedDigit()
                }
            }

            Spacer(minLength: 0)

            if let actionLabel, let action {
                Button(actionLabel, action: action)
                    .buttonStyle(BookclubButtonStyle(variant: .text, size: .sm, fullWidth: false))
            }
        }
    }
}

/// Reading progress, moving through existing palette milestones toward mint.
///
/// The percentage uses tabular figures and the label keeps its slot whether or not
/// there is a number in it, so counting up never nudges the row.
struct BookclubProgressBar: View {
    /// 0…1. Values outside are clamped rather than drawn past the track.
    let fraction: Double
    var label: String?
    var showsPercent = true

    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    private var clamped: Double { min(1, max(0, fraction)) }

    var body: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.inlineIconLabel) {
            if label != nil || showsPercent {
                HStack(spacing: BookclubSpace.s1) {
                    Text(label ?? "")
                        .bookclubText(.labelBold)
                        .fontWeight(.medium)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)

                    Spacer(minLength: 0)

                    if showsPercent {
                        Text("\(Int((clamped * 100).rounded()))%")
                            .bookclubText(.labelBold)
                            .monospacedDigit()
                            .foregroundStyle(BookclubReadingProgress.color(for: clamped))
                    }
                }
            }

            GeometryReader { proxy in
                ZStack(alignment: .leading) {
                    Capsule().fill(BookclubColor.surfaceContainerHigh)

                    Capsule()
                        .fill(BookclubReadingProgress.color(for: clamped))
                        .frame(
                            width: max(
                                clamped > 0 ? BookclubProgressBarMetric.minimumVisibleFillWidth : 0,
                                proxy.size.width * clamped
                            )
                        )
                }
            }
            .frame(height: BookclubProgressBarMetric.trackHeight)
            .animation(reduceMotion ? nil : BookclubMotion.expressive, value: clamped)
        }
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(label ?? "")
        .accessibilityValue("\(Int((clamped * 100).rounded()))%")
    }
}

/// Cover art, at the one radius in the system that stays nearly square: rounding
/// someone's cover crops their design.
///
/// The frame is fixed before the image loads, so a slow network never reflows a grid.
/// With no art the title is typeset on `primary-fixed` — never a gradient placeholder,
/// which is the most obviously generated surface a reading app can have.
/// The cover slot for a book that does not exist yet. It keeps a row's text on the same
/// line as its neighbours instead of letting it jump left when there is nothing to show.
struct BookclubCoverPlaceholder: View {
    var size: BookclubCover.Size = .sm

    var body: some View {
        RoundedRectangle(cornerRadius: BookclubRadius.cover, style: .continuous)
            .fill(BookclubColor.surfaceContainerHigh)
            .frame(width: size.width, height: size.height)
            .overlay {
                Image(systemName: "book.closed")
                    .font(.system(size: size == .sm ? 15 : 20, weight: .regular))
                    .foregroundStyle(BookclubColor.outline)
            }
            .accessibilityHidden(true)
    }
}

struct BookclubCover: View {
    enum Size {
        /// The book's own screen, where the cover is the largest thing on it.
        case lg
        /// The focused reading card.
        case hero
        /// Library grid and club rows.
        case md
        /// Inline lists.
        case sm

        var width: CGFloat {
            switch self {
            case .lg: return BookclubCoverMetric.largeWidth
            case .hero: return BookclubCoverMetric.heroWidth
            case .md: return BookclubCoverMetric.mediumWidth
            case .sm: return BookclubCoverMetric.smallWidth
            }
        }

        var height: CGFloat { (width * BookclubCoverMetric.heightToWidthRatio).rounded() }

        var titleStyle: BookclubTextStyle {
            switch self {
            case .lg: return .headlineSm
            case .hero, .md: return .labelBold
            case .sm: return .labelSm
            }
        }
    }

    let title: String
    var url: URL?
    var size: Size = .md
    /// Grid tiles let the column decide the width; the 1.5 ratio still decides the
    /// height. `size` then only chooses how a typeset fallback is set.
    var fillsWidth = false
    /// Background artwork blends into its parent without a cover frame or shadow.
    var showsChrome = true

    private var width: CGFloat { size.width }
    /// `foundations.md` — covers are 1.5.
    private var height: CGFloat { size.height }

    @ViewBuilder
    var body: some View {
        if showsChrome {
            art.modifier(Chrome())
        } else {
            art.clipped().accessibilityHidden(true)
        }
    }

    @ViewBuilder
    private var art: some View {
        if fillsWidth {
            Color.clear
                .aspectRatio(BookclubCoverMetric.widthToHeightRatio, contentMode: .fit)
                .overlay {
                    picture
                        .frame(maxWidth: .infinity, maxHeight: .infinity)
                }
                .clipped()
        } else {
            picture
                .frame(width: width, height: height)
        }
    }

    /// The clip, the edge hairline and the shadow — the same in both width modes.
    private struct Chrome: ViewModifier {
        func body(content: Content) -> some View {
            content
                .clipShape(RoundedRectangle(cornerRadius: BookclubRadius.cover, style: .continuous))
                // Cover art runs to its own edge and a pale cover would otherwise
                // dissolve into the card. This hairline is the exception rule 6 allows
                // for art, not a border.
                .overlay {
                    RoundedRectangle(cornerRadius: BookclubRadius.cover, style: .continuous)
                        .strokeBorder(BookclubColor.onSurface.opacity(0.10), lineWidth: 0.5)
                }
                .bookclubShadow(.level1)
                .accessibilityHidden(true)
        }
    }

    private var picture: some View {
        Group {
            if let url {
                BookclubCachedRemoteImage(url: url) { image in
                    Image(uiImage: image)
                        .resizable()
                        .scaledToFill()
                } placeholder: {
                    BookclubColor.surfaceContainerHigh
                } failure: {
                    typeset
                }
            } else {
                typeset
            }
        }
    }

    /// Picked from the title, so a book without art still looks like *that* book —
    /// and a library of them looks like a shelf rather than a spreadsheet.
    private var accent: BookclubAccent { BookclubAccent.forKey(title) }

    @ViewBuilder
    private var typeset: some View {
        if showsChrome {
            Text(title)
                .bookclubText(size.titleStyle)
                .foregroundStyle(accent.ink)
                .multilineTextAlignment(.leading)
                .lineLimit(4)
                .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .topLeading)
                .padding(
                    size == .sm
                        ? BookclubCoverMetric.compactTitleInset
                        : BookclubCoverMetric.titleInset
                )
                .background(accent.fill)
        } else {
            accent.fill
        }
    }
}

/// The glyph tile can identify content with an accent pair, or stay neutral when the
/// empty state describes a transport failure rather than a missing content type.
enum BookclubEmptyStateTone {
    case neutral
    case accent(BookclubAccent)

    var fill: Color {
        switch self {
        case .neutral: return BookclubColor.surfaceContainerHigh
        case let .accent(accent): return accent.fill
        }
    }

    var ink: Color {
        switch self {
        case .neutral: return BookclubColor.onSurfaceVariant
        case let .accent(accent): return accent.ink
        }
    }
}

/// What a screen shows when it has nothing yet: one line saying what is missing, one
/// saying what it will hold, and the actions that fill it.
///
/// One mark is allowed here and nowhere else: a glyph on an accent or neutral tile, naming
/// what the screen will hold or why a transport failure needs attention.
struct BookclubEmptyState<Actions: View>: View {
    let title: String
    let message: String
    /// SF Symbol naming what the screen will hold once it holds something.
    let glyph: String?
    /// Optional artwork replacing the glyph tile when a screen has a dedicated illustration.
    let illustration: Image?
    let tone: BookclubEmptyStateTone
    @ViewBuilder var actions: () -> Actions
    /// Optional trailing-side art (Home's empty club/reading cards); replaces the glyph tile.
    var sideArt: BookclubEmptyStateSideArt?

    /// Shows trailing-side backdrop art with no glyph tile (`components.emptyState.sideArt`).
    func withSideArt(_ art: BookclubEmptyStateSideArt) -> Self {
        var copy = self
        copy.sideArt = art
        return copy
    }

    init(
        title: String,
        message: String,
        glyph: String? = nil,
        illustration: Image? = nil,
        accent: BookclubAccent = .cobalt,
        @ViewBuilder actions: @escaping () -> Actions
    ) {
        self.init(
            title: title,
            message: message,
            glyph: glyph,
            illustration: illustration,
            tone: .accent(accent),
            actions: actions
        )
    }

    init(
        title: String,
        message: String,
        glyph: String? = nil,
        illustration: Image? = nil,
        tone: BookclubEmptyStateTone,
        @ViewBuilder actions: @escaping () -> Actions
    ) {
        self.title = title
        self.message = message
        self.glyph = glyph
        self.illustration = illustration
        self.tone = tone
        self.actions = actions
    }

    var body: some View {
        BookclubCard {
            VStack(alignment: .leading, spacing: 0) {
                if let illustration {
                    BookclubEmptyStateBackdrop(image: illustration)
                }

                VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                    if illustration == nil, sideArt == nil, let glyph {
                        Image(systemName: glyph)
                            .font(.system(size: 22, weight: .medium))
                            .foregroundStyle(tone.ink)
                            .frame(width: 48, height: 48)
                            .background(tone.fill)
                            .clipShape(RoundedRectangle(cornerRadius: BookclubRadius.sm, style: .continuous))
                            .padding(.bottom, 4)
                            .accessibilityHidden(true)
                    }

                    Text(title)
                        .bookclubText(.headlineSm)
                        .foregroundStyle(BookclubColor.onSurface)
                        .fixedSize(horizontal: false, vertical: true)

                    Text(message)
                        .bookclubText(.bodyMd)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)
                        .fixedSize(horizontal: false, vertical: true)

                    BookclubActionGroup { actions() }
                        .padding(.top, 4)
                }
                .padding(.horizontal, BookclubSpace.cardPaddingLg)
                .padding(.bottom, BookclubSpace.cardPaddingLg)
                .padding(.top, illustration == nil ? BookclubSpace.cardPaddingLg : BookclubSpace.stackSm)
            }
            .frame(maxWidth: .infinity, alignment: .leading)
            .background {
                if let sideArt {
                    BookclubEmptyStateSideArtBackdrop(art: sideArt)
                }
            }
        }
    }
}

/// Trailing-side art for an empty-state card (`components.emptyState.sideArt`).
enum BookclubEmptyStateSideArt {
    case club
    case reading

    fileprivate var imageName: String {
        switch self {
        case .club: "HomeEmptyClub"
        case .reading: "HomeEmptyReading"
        }
    }

    fileprivate var heightScale: CGFloat {
        switch self {
        case .club: BookclubSideArt.clubHeightScale
        case .reading: BookclubSideArt.readingHeightScale
        }
    }

    fileprivate var verticalAnchor: CGFloat {
        switch self {
        case .club: BookclubSideArt.clubVerticalAnchor
        case .reading: BookclubSideArt.readingVerticalAnchor
        }
    }

    /// Leading edge of the art, or nil when it is trailing-aligned.
    fileprivate var leadingOffset: CGFloat? {
        switch self {
        case .club: nil
        case .reading: BookclubSideArt.readingLeadingOffset
        }
    }
}

/// Geometry tokens for `components.emptyState.sideArt`.
enum BookclubSideArt {
    static let aspectRatio: CGFloat = 1.5
    static let fadeStart: CGFloat = 0.50
    static let fadeEnd: CGFloat = 0.88
    static let clubHeightScale: CGFloat = 1.18
    static let clubVerticalAnchor: CGFloat = 0.30
    static let readingHeightScale: CGFloat = 1.35
    static let readingLeadingOffset: CGFloat = 60
    static let readingVerticalAnchor: CGFloat = 0.80
}

private struct BookclubEmptyStateSideArtBackdrop: View {
    let art: BookclubEmptyStateSideArt
    @Environment(\.colorScheme) private var colorScheme

    var body: some View {
        GeometryReader { proxy in
            // Cover semantics: tall enough for heightScale, and wide enough to reach the trailing edge.
            let height = max(
                proxy.size.height * art.heightScale,
                (proxy.size.width - (art.leadingOffset ?? 0)) / BookclubSideArt.aspectRatio
            )
            let width = height * BookclubSideArt.aspectRatio
            let x = art.leadingOffset ?? (proxy.size.width - width)
            let y = (proxy.size.height - height) * art.verticalAnchor
            Image(art.imageName)
                .resizable()
                .frame(width: width, height: height)
                .offset(x: x, y: y)
                .frame(width: proxy.size.width, height: proxy.size.height, alignment: .topLeading)
                .clipped()
                .mask {
                    LinearGradient(
                        stops: [
                            .init(color: .clear, location: BookclubSideArt.fadeStart),
                            .init(color: .black, location: BookclubSideArt.fadeEnd)
                        ],
                        startPoint: .leading,
                        endPoint: .trailing
                    )
                }
                .opacity(
                    colorScheme == .dark
                        ? BookclubEmphasis.emptySideArtOpacityDark
                        : BookclubEmphasis.emptySideArtOpacity
                )
        }
        .allowsHitTesting(false)
        .accessibilityHidden(true)
    }
}

/// The empty-state illustration as the card's top-band backdrop. The card clips it to its
/// rounded top; the band dissolves into the card surface so the copy below sits on paper.
private struct BookclubEmptyStateBackdrop: View {
    let image: Image

    /// Share of the artwork's height cropped from the top so the band frames the focal area.
    private let topCropFraction: CGFloat = 0.10

    var body: some View {
        GeometryReader { proxy in
            image
                .resizable()
                .scaledToFill()
                .frame(width: proxy.size.width, height: proxy.size.width)
                .offset(y: -proxy.size.width * topCropFraction)
                .frame(width: proxy.size.width, height: proxy.size.height, alignment: .top)
                .clipped()
                .opacity(BookclubEmphasis.emptyIllustrationOpacity)
                .overlay {
                    LinearGradient(
                        stops: [
                            .init(color: BookclubColor.surfaceContainerLowest.opacity(0), location: 0.5),
                            .init(color: BookclubColor.surfaceContainerLowest, location: 1)
                        ],
                        startPoint: .top,
                        endPoint: .bottom
                    )
                }
        }
        .frame(height: BookclubSize.emptyIllustration)
        .allowsHitTesting(false)
        .accessibilityHidden(true)
    }
}

/// A group of settings rows in one card, separated by inset hairlines — the one place
/// besides inputs and chips where a line is allowed.
struct BookclubSettingsGroup<Content: View>: View {
    let title: String
    @ViewBuilder let content: () -> Content

    var body: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
            BookclubSectionHeader(title: title)

            BookclubCard {
                VStack(spacing: 0) {
                    content()
                }
            }
        }
    }
}

/// One row in a settings group: a title, an optional value on the trailing edge, and a
/// chevron only when tapping actually goes somewhere.
struct BookclubSettingsRow<Trailing: View>: View {
    let title: String
    var note: String?
    var role: Role = .normal
    var action: (() -> Void)?
    /// Runtime trailing content (for example a progress state) declares whether it
    /// occupies the accessibility stack. Structure never depends on a generic type
    /// that happens to render `EmptyView` for this frame.
    var hasTrailingContent = true
    @ViewBuilder var trailing: () -> Trailing

    @Environment(\.dynamicTypeSize) private var dynamicTypeSize

    enum Role {
        case normal
        /// A control that remains visible but unavailable in the current state.
        case disabled
        /// A row that does something rather than showing something. Cobalt title, no
        /// chevron — signing out, sending a link.
        case action
        /// Deleting. The error hue is reserved for what cannot be undone.
        case destructive
    }

    private var titleColor: Color {
        switch role {
        case .normal: return BookclubColor.onSurface
        case .disabled: return BookclubColor.onSurfaceVariant
        case .action: return BookclubColor.primary
        case .destructive: return BookclubColor.error
        }
    }

    var body: some View {
        if let action {
            Button(action: action) { content }
                .buttonStyle(.plain)
        } else {
            content
        }
    }

    private var content: some View {
        VStack(alignment: .leading, spacing: 0) {
            Group {
                if dynamicTypeSize.isBookclubAccessibilitySize,
                   hasTrailingContent {
                    VStack(alignment: .leading, spacing: BookclubSpace.labelControl) {
                        rowTitle
                        trailingContent
                            .frame(maxWidth: .infinity, alignment: .leading)
                    }
                } else {
                    HStack(spacing: BookclubSpace.stackSm) {
                        rowTitle

                        Spacer(minLength: 0)

                        trailingContent
                    }
                }
            }
            .frame(minHeight: BookclubSpace.tapTarget)

            if let note {
                Text(note)
                    .bookclubText(.labelSm)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                    .fixedSize(horizontal: false, vertical: true)
                    .padding(.bottom, BookclubSpace.stackSm)
            }
        }
        .padding(.horizontal, BookclubSpace.cardPadding)
        .contentShape(Rectangle())
    }

    private var rowTitle: some View {
        Text(title)
            .bookclubText(.bodyMd)
            .fontWeight(.medium)
            .foregroundStyle(titleColor)
            .fixedSize(horizontal: false, vertical: true)
    }

    private var trailingContent: some View {
        HStack(spacing: BookclubSpace.inlineIconLabel) {
            trailing()

            if action != nil, role == .normal {
                Image(systemName: "chevron.right")
                    .font(.system(size: 13, weight: .semibold))
                    .foregroundStyle(BookclubColor.outline)
            }
        }
    }
}

extension BookclubSettingsRow where Trailing == EmptyView {
    init(
        title: String,
        note: String? = nil,
        role: Role = .normal,
        action: (() -> Void)? = nil
    ) {
        self.init(
            title: title,
            note: note,
            role: role,
            action: action,
            hasTrailingContent: false
        ) {
            EmptyView()
        }
    }
}

struct BookclubAppIconPickerItem: Identifiable, Hashable {
    let id: String
    let label: String
    let previewAsset: String
}

/// A single-choice settings row for artwork-rich app icon options. The checkmark and
/// selected trait carry state independently of the tonal selection mat.
struct BookclubAppIconPicker: View {
    let title: String
    let items: [BookclubAppIconPickerItem]
    let selectedID: String
    let onSelect: (String) -> Void

    @Environment(\.dynamicTypeSize) private var dynamicTypeSize

    private var columns: [GridItem] {
        let count = dynamicTypeSize.isBookclubAccessibilitySize
            ? BookclubAppIconPickerMetric.accessibilityColumnCount
            : BookclubAppIconPickerMetric.standardColumnCount
        return Array(
            repeating: GridItem(.flexible(), spacing: BookclubAppIconPickerMetric.gridGap),
            count: count
        )
    }

    var body: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
            Text(title)
                .bookclubText(.bodyMd)
                .fontWeight(.medium)
                .foregroundStyle(BookclubColor.onSurface)

            LazyVGrid(columns: columns, spacing: BookclubAppIconPickerMetric.gridGap) {
                ForEach(items) { item in
                    let isSelected = item.id == selectedID
                    Button {
                        onSelect(item.id)
                    } label: {
                        VStack(spacing: BookclubAppIconPickerMetric.itemGap) {
                            ZStack(alignment: .topTrailing) {
                                Image(item.previewAsset)
                                    .resizable()
                                    .scaledToFill()
                                    .aspectRatio(1, contentMode: .fit)
                                    .clipShape(
                                        RoundedRectangle(
                                            cornerRadius: BookclubAppIconPickerMetric.previewRadius,
                                            style: .continuous
                                        )
                                    )

                                if isSelected {
                                    Image(systemName: "checkmark.circle.fill")
                                        .bookclubIcon(BookclubIcon.xl)
                                        .foregroundStyle(BookclubColor.primary)
                                        .padding(BookclubSpace.micro)
                                        .background(BookclubColor.surfaceContainerLowest, in: Circle())
                                        .padding(BookclubSpace.micro)
                                        .accessibilityHidden(true)
                                }
                            }
                            .padding(BookclubAppIconPickerMetric.selectionInset)
                            .background(
                                isSelected ? BookclubColor.primaryFixed : Color.clear,
                                in: RoundedRectangle(
                                    cornerRadius: BookclubAppIconPickerMetric.previewRadius,
                                    style: .continuous
                                )
                            )

                            Text(item.label)
                                .bookclubText(.labelSm)
                                .foregroundStyle(BookclubColor.onSurface)
                                .multilineTextAlignment(.center)
                                .fixedSize(horizontal: false, vertical: true)
                        }
                        .frame(maxWidth: .infinity, alignment: .top)
                        .contentShape(Rectangle())
                    }
                    .buttonStyle(BookclubPressStyle())
                    .accessibilityElement(children: .ignore)
                    .accessibilityLabel(item.label)
                    .accessibilityAddTraits(isSelected ? .isSelected : [])
                }
            }
        }
        .padding(.horizontal, BookclubSpace.cardPadding)
        .padding(.vertical, BookclubSpace.stackSm)
        .frame(maxWidth: .infinity, alignment: .leading)
    }
}

/// The value half of a settings row. Muted on purpose: the title is what you read.
struct BookclubSettingsValue: View {
    let text: String
    var isMuted = true

    var body: some View {
        Text(text)
            .bookclubText(.bodyMd)
            .foregroundStyle(isMuted ? BookclubColor.onSurfaceVariant : BookclubColor.primary)
            .multilineTextAlignment(.leading)
            .fixedSize(horizontal: false, vertical: true)
    }
}

/// Inset hairline between settings rows.
struct BookclubRowDivider: View {
    var body: some View {
        Rectangle()
            .fill(BookclubColor.outlineVariant.opacity(0.6))
            .frame(height: BookclubRadius.hairline)
            .padding(.leading, BookclubSpace.cardPadding)
    }
}

/// Search input. A Field with a leading glyph and a clear button, on pill geometry so
/// it reads as a control rather than a form.
struct BookclubSearchField: View {
    let placeholder: String
    @Binding var text: String
    var clearLabel: String
    var accessibilityIdentifier: String = "bookclub.search-field"
    var onSubmit: () -> Void

    var body: some View {
        HStack(spacing: BookclubSpace.stackSm) {
            Image(systemName: "magnifyingglass")
                .font(.system(size: 17, weight: .regular))
                .foregroundStyle(BookclubColor.onSurfaceVariant)

            TextField(placeholder, text: $text)
                .bookclubText(.bodyMd)
                .foregroundStyle(BookclubColor.onSurface)
                .accessibilityIdentifier(accessibilityIdentifier)
                .textInputAutocapitalization(.never)
                .autocorrectionDisabled()
                .submitLabel(.search)
                .onSubmit(onSubmit)

            if !text.isEmpty {
                Button {
                    text = ""
                } label: {
                    Image(systemName: "xmark.circle.fill")
                        .font(.system(size: 17))
                        .foregroundStyle(BookclubColor.outline)
                }
                .buttonStyle(.plain)
                .accessibilityLabel(clearLabel)
            }
        }
        .padding(.horizontal, BookclubSpace.cardPadding)
        .frame(height: BookclubSpace.controlHeight)
        .background(BookclubColor.surfaceContainerLowest)
        .overlay {
            Capsule().stroke(BookclubColor.outlineVariant, lineWidth: BookclubRadius.hairline)
        }
        .clipShape(Capsule())
    }
}

// MARK: - Motion helpers

/// Press feedback for the things that are not buttons but behave like them: a card, a
/// grid tile, a dial. Rule 7 and nothing else — scale down, and let the shadow follow.
struct BookclubPressStyle: ButtonStyle {
    var scale: CGFloat = BookclubMotion.pressScale

    func makeBody(configuration: Configuration) -> some View {
        configuration.label
            .scaleEffect(configuration.isPressed ? scale : 1)
            .animation(BookclubMotion.press, value: configuration.isPressed)
    }
}

extension View {
    /// The cover a push grows out of. iOS 18 zooms from this exact frame; 17 pushes,
    /// which is the platform's own answer and needs nothing here.
    @ViewBuilder
    func bookclubZoomSource(id: String, in namespace: Namespace.ID) -> some View {
        if #available(iOS 18.0, *) {
            matchedTransitionSource(id: id, in: namespace)
        } else {
            self
        }
    }

    @ViewBuilder
    func bookclubZoomDestination(id: String, in namespace: Namespace.ID) -> some View {
        if #available(iOS 18.0, *) {
            navigationTransition(.zoom(sourceID: id, in: namespace))
        } else {
            self
        }
    }
}

// MARK: - Reading

/// The page a reader is on, as a ring around the number itself.
///
/// This is the app's one recurring call to action, so it is deliberately an object and
/// not a button: a dial with your own number in it, big enough to hit without looking.
/// Its fill changes at reading milestones while the surrounding progress surface stays mint.
struct BookclubReadingDial: View {
    /// Nil for a book that was never opened — the ring is empty and the dial offers a
    /// start rather than a page nobody is on.
    let page: Int?
    let pageCount: Int
    var diameter: CGFloat = 76
    var label: String?
    /// Home uses the dial for the percentage because the page number is already beside it.
    var showsPercent = false
    /// Nil when something larger around the dial owns the tap — a whole panel is an
    /// easier target than a circle, and two nested buttons is one too many.
    var action: (() -> Void)?

    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    private var fraction: Double {
        guard let page, pageCount > 0 else { return 0 }
        return min(1, max(0, Double(page) / Double(pageCount)))
    }

    private var percent: Int {
        Int((fraction * 100).rounded())
    }

    private var stroke: CGFloat { (diameter * 0.08).rounded() }

    var body: some View {
        if let action {
            Button(action: action) { ring }
                .buttonStyle(BookclubPressStyle(scale: 0.94))
                .accessibilityLabel(label ?? "")
                .accessibilityValue(accessibilityValue)
        } else {
            ring
        }
    }

    private var ring: some View {
        ZStack {
            Circle()
                .stroke(BookclubColor.tertiaryTint16, lineWidth: stroke)

            Circle()
                .trim(from: 0, to: fraction)
                .stroke(
                    BookclubReadingProgress.color(for: fraction),
                    style: StrokeStyle(lineWidth: stroke, lineCap: .round)
                )
                .rotationEffect(.degrees(-90))
                .animation(reduceMotion ? nil : BookclubMotion.expressive, value: fraction)

            if let page {
                Text(showsPercent ? "\(percent)%" : page.formatted())
                    .bookclubText(diameter >= 76 ? .headlineSm : .labelBold)
                    .monospacedDigit()
                    .contentTransition(
                        .numericText(value: Double(showsPercent ? percent : page))
                    )
                    .animation(
                        reduceMotion ? nil : BookclubMotion.spring,
                        value: showsPercent ? percent : page
                    )
                    .foregroundStyle(BookclubColor.onSurface)
                    .minimumScaleFactor(0.6)
                    .lineLimit(1)
                    .padding(.horizontal, stroke * 2)
            } else {
                Image(systemName: "book.fill")
                    .font(.system(size: diameter * 0.3, weight: .semibold))
                    .foregroundStyle(BookclubColor.tertiary)
            }
        }
        .frame(width: diameter, height: diameter)
        .contentShape(Circle())
    }

    private var accessibilityValue: String {
        guard let page else { return "" }
        return showsPercent ? "\(percent)%" : "\(page)"
    }
}

/// The reader's own rating, across the full width of the page. Each star has a left and
/// right half so the rating can land on 0.5 steps without shrinking the tap targets.
///
/// The fill climbs with the grade, from a flat clay at one to gold at five, so the
/// number reads before it is counted. Shape carries it too: a rating is never colour
/// alone.
///
/// Tapping the star a book already has takes the rating back off — there is no other
/// way to clear one.
struct BookclubRatingStars: View {
    let rating: Double?
    var size: CGFloat = 30
    /// Nil leaves the stars read-only.
    var onChange: ((Double?) -> Void)?
    /// VoiceOver can move through the same half-step scale as touch input.
    var accessibilityLabel: String? = nil

    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    private var currentRating: Double { rating ?? 0 }

    var body: some View {
        if let accessibilityLabel {
            stars
                .accessibilityElement(children: .ignore)
                .accessibilityLabel(accessibilityLabel)
                .accessibilityValue(rating.map { $0.formatted() } ?? "")
                .accessibilityAdjustableAction { direction in
                    let next: Double
                    switch direction {
                    case .increment: next = min(5, currentRating + 0.5)
                    case .decrement: next = max(0, currentRating - 0.5)
                    @unknown default: return
                    }
                    onChange?(next == 0 ? nil : next)
                }
        } else {
            stars
        }
    }

    private var stars: some View {
        HStack(spacing: 0) {
            ForEach(1...5, id: \.self) { star in
                GeometryReader { proxy in
                    Button(action: {}) {
                        starView(star)
                    }
                    .buttonStyle(BookclubPressStyle())
                    .simultaneousGesture(
                        SpatialTapGesture().onEnded { event in
                            let half = event.location.x < proxy.size.width / 2
                            let next = Double(star) - (half ? 0.5 : 0)
                            onChange?(rating == next ? nil : next)
                        }
                    )
                }
                .frame(maxWidth: .infinity, minHeight: BookclubSpace.tapTarget)
                .accessibilityHidden(accessibilityLabel != nil)
            }
        }
        .frame(maxWidth: .infinity)
        .allowsHitTesting(onChange != nil)
        .animation(reduceMotion ? nil : BookclubMotion.standard, value: rating)
    }

    private func starView(_ star: Int) -> some View {
        let fillAmount = min(1, max(0, currentRating - Double(star - 1)))
        let symbol: String
        switch fillAmount {
        case 1: symbol = "star.fill"
        case 0.5: symbol = "star.leadinghalf.filled"
        default: symbol = "star"
        }

        return Image(systemName: symbol)
            .font(.system(size: size, weight: .medium))
            .foregroundStyle(
                fillAmount > 0
                    ? BookclubGrade.style(forStar: star)
                    : AnyShapeStyle(BookclubColor.outline)
            )
            .frame(maxWidth: .infinity, minHeight: BookclubSpace.tapTarget)
            .contentShape(Rectangle())
    }
}

/// The same graded gold, read-only and sized to a row.
///
/// `BookclubRatingStars` is a *control*: each star takes a fifth of the row at a 44pt
/// target, which is exactly right while a reader is setting their own rating and wrong
/// everywhere a rating is only being reported. Dropped into a member's row it would push
/// the name off the card. This draws the same five rungs at their intrinsic width, with
/// no hit area and no gesture — a mark, not an input.
///
/// It reads as one element to VoiceOver, because five separate stars is five swipes to
/// learn one number.
struct BookclubRatingMark: View {
    let rating: Double
    var size: CGFloat = BookclubIcon.md
    var accessibilityLabel: String

    var body: some View {
        HStack(spacing: 2) {
            ForEach(1...5, id: \.self) { star in
                starView(star)
            }
        }
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(accessibilityLabel)
    }

    private func starView(_ star: Int) -> some View {
        let fillAmount = min(1, max(0, rating - Double(star - 1)))
        let symbol: String
        switch fillAmount {
        case 1: symbol = "star.fill"
        case 0.5..<1: symbol = "star.leadinghalf.filled"
        default: symbol = "star"
        }

        return Image(systemName: symbol)
            .font(.system(size: size, weight: .medium))
            .foregroundStyle(
                fillAmount > 0
                    ? BookclubGrade.style(forStar: star)
                    : AnyShapeStyle(BookclubColor.outlineVariant)
            )
    }
}

/// A rating large enough to be the point of the screen: the number itself, typeset at
/// `display-lg` and painted with the rung it lands on.
///
/// `BookclubGrade` was written for a star's fill, and a five-star average being the same
/// gold as a five-star rating is the whole reason it can be read at a glance. Nothing
/// else in the app paints type with the grade ramp — a number this size is the one place
/// where the value *is* the illustration.
struct BookclubGradeNumeral: View {
    let value: Double

    var body: some View {
        Text(value.formatted(.number.precision(.fractionLength(0...1))))
            .bookclubText(.displayLg)
            .foregroundStyle(BookclubGrade.style(forStar: min(5, max(1, Int(value.rounded())))))
            .monospacedDigit()
            .lineLimit(1)
            .minimumScaleFactor(0.6)
    }
}

/// The mark a club's most-read book wears, in the corner of its card.
///
/// A sentence saying "Most active" in a row of other sentences is the same weight as
/// every other fact on the card, and this one is about a single book in the whole club.
/// A corner mark is read before any of the words are.
///
/// It breathes, and it is the **only** looping animation in the app. `foundations.md`
/// forbids entrance animation on product screens, which this is not: nothing is arriving,
/// and a flame that holds perfectly still is a fire icon rather than a fire. Cobalt, not
/// an accent — "the club is on this one" is a fact the colour carries, and rule 2 keeps
/// meaning out of the accent pairs. The card underneath it is a link, so cobalt is not
/// promising an action that is not there.
///
/// Under Reduce Motion the mark stays and only the breathing stops.
struct BookclubFlameMark: View {
    var accessibilityLabel: String

    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    var body: some View {
        let flame = Image(systemName: "flame.fill")
            .bookclubIcon(BookclubIcon.lg)
            .foregroundStyle(BookclubColor.primary)
            .accessibilityLabel(accessibilityLabel)

        // Branching rather than passing `.nonRepeating`: that still plays the pulse once,
        // which is an entrance animation on a product screen — exactly what the reader
        // asking for less motion is asking not to see.
        if reduceMotion {
            flame
        } else {
            flame.symbolEffect(.pulse, options: .repeating)
        }
    }
}

// MARK: - Toast

/// The toast is the visual confirmation and the accessibility announcement seam. Keeping
/// the announcer injectable lets tests prove that a result is announced once, while the
/// production implementation posts through UIKit's VoiceOver channel.
@MainActor
protocol AccessibilityAnnouncing {
    func announce(_ message: String)
}

@MainActor
final class BookclubAccessibilityAnnouncer: AccessibilityAnnouncing {
    func announce(_ message: String) {
        UIAccessibility.post(notification: .announcement, argument: message)
    }
}

/// Brief result feedback for saves and destructive actions. A newer result replaces
/// the previous message, and each result is announced once.
@MainActor
@Observable
final class BookclubToastCenter {
    private(set) var message: String?
    private(set) var isError = false
    private let announcer: any AccessibilityAnnouncing
    /// Each show invalidates the one before it, so a burst of saves leaves one line.
    private var generation = 0

    init(announcer: any AccessibilityAnnouncing = BookclubAccessibilityAnnouncer()) {
        self.announcer = announcer
    }

    func show(_ message: String, isError: Bool = false) {
        self.message = message
        self.isError = isError
        announcer.announce(message)
        generation += 1
        let current = generation

        Task {
            try? await Task.sleep(for: .milliseconds(BookclubToastMetric.durationMilliseconds))
            guard current == generation else { return }
            self.message = nil
        }
    }
}

enum BookclubToastMetric {
    static let iconSize: CGFloat = 16
    static let durationMilliseconds = 2_200
}

struct BookclubToast: View {
    let message: String
    var isError = false

    var body: some View {
        HStack(spacing: BookclubSpace.stackSm) {
            Image(systemName: isError ? "exclamationmark.circle.fill" : "checkmark.circle.fill")
                .font(.system(size: BookclubToastMetric.iconSize, weight: .semibold))
                .foregroundStyle(isError ? BookclubColor.error : BookclubColor.tertiary)

            Text(message)
                .bookclubText(.labelBold)
                .foregroundStyle(BookclubColor.onSurface)
                .multilineTextAlignment(.leading)
        }
        .padding(.horizontal, BookclubSpace.gutter)
        .padding(.vertical, BookclubSpace.stackSm)
        .background(BookclubColor.surfaceContainerLowest)
        .clipShape(Capsule())
        .bookclubShadow(.level2)
        // The shared center already posts one explicit announcement. Keeping the
        // transient visual out of the accessibility tree prevents SwiftUI from adding
        // a second announcement when the overlay is inserted.
        .accessibilityHidden(true)
    }
}

/// Sits above the tab bar rather than under the clock: the bottom of the screen is
/// where the thumb already is, and the top belongs to the system.
private struct BookclubToastLayer: ViewModifier {
    let center: BookclubToastCenter
    let bottomInset: CGFloat

    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    func body(content: Content) -> some View {
        content
            .overlay(alignment: .bottom) {
                if let message = center.message {
                    BookclubToast(message: message, isError: center.isError)
                        .padding(.horizontal, BookclubSpace.containerMargin)
                        .padding(.bottom, bottomInset + BookclubSpace.stackMd)
                        .zIndex(1)
                        .transition(
                            reduceMotion
                                ? .opacity.animation(.linear(duration: BookclubMotion.durationFast))
                                : .asymmetric(
                                    insertion: .move(edge: .bottom).combined(with: .opacity)
                                        .animation(BookclubMotion.expressive),
                                    removal: .opacity
                                        .animation(BookclubMotion.exit)
                                  )
                        )
                }
            }
    }
}

extension View {
    func bookclubToast(_ center: BookclubToastCenter, bottomInset: CGFloat) -> some View {
        modifier(BookclubToastLayer(center: center, bottomInset: bottomInset))
    }
}

extension View {
    /// Dissolves the last `width` of a single-line label into the surface instead of cutting it off.
    func bookclubTrailingFade(width: CGFloat) -> some View {
        mask(
            HStack(spacing: 0) {
                Rectangle()
                LinearGradient(colors: [.black, .clear], startPoint: .leading, endPoint: .trailing)
                    .frame(width: width)
            }
        )
    }
}

// Reading insights story viewport and identical local export/preview canvas.
enum BookclubPerksMetric {
    static let storyHeight: CGFloat = 440
    static let shareWidth: CGFloat = 320
    static let shareHeight: CGFloat = 400
    static let shareScale: CGFloat = 3
}

/// Existing report-editor geometry shared with Android.
enum BookclubSafetyReportMetric { static let editorMinimumHeight: CGFloat = 120 }
