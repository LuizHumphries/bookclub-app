import SwiftUI
import UIKit

// MARK: - Tokens
//
// Mirrors `design-system/foundations.md`. Values are literal on purpose: they are
// auditable line by line against the CSS. Nothing outside this file may hardcode a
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

/// `design-system/foundations.md` — Colour.
///
/// The light column is the token file, hex for hex. The dark column is a Bookclub
/// addition — the design system has no dark theme (`readme.md`, "Gaps"), and the
/// deviation is recorded in `design-system/platforms/ios.md`. Brand hues keep their
/// identity and gain lightness so they clear 4.5:1 on a dark surface; the fixed
/// roles stay literally fixed, as Material 3 intends.
enum BookclubColor {
    // Semantic roles
    static let primary = Color.bookclub(light: 0x2447e0, dark: 0xb3c5ff)   // Electric Cobalt
    static let onPrimary = Color.bookclub(light: 0xffffff, dark: 0x002a77)
    static let primaryContainer = Color.bookclub(light: 0x3f63ff, dark: 0x3f63ff)
    static let primaryFixed = Color.bookclub(light: 0xdde3ff, dark: 0xdde3ff)
    static let onPrimaryFixedVariant = Color.bookclub(light: 0x1636b8, dark: 0x1636b8)

    static let secondary = Color.bookclub(light: 0xa53b22, dark: 0xffb59f)  // Sunset Orange
    static let secondaryContainer = Color.bookclub(light: 0xfe7d5e, dark: 0xfe7d5e)

    static let tertiary = Color.bookclub(light: 0x00685c, dark: 0x55dbc7)   // Neon Mint
    static let onTertiary = Color.bookclub(light: 0xffffff, dark: 0x003731)
    static let tertiaryContainer = Color.bookclub(light: 0x008375, dark: 0x008375)

    static let error = Color.bookclub(light: 0xba1a1a, dark: 0xffb4ab)
    static let errorContainer = Color.bookclub(light: 0xffdad6, dark: 0x93000a)
    static let onErrorContainer = Color.bookclub(light: 0x93000a, dark: 0xffdad6)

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
    static let surfaceContainerHigh = Color.bookclub(light: 0xe7e8e9, dark: 0x2b2e30)

    static let onSurface = Color.bookclub(light: 0x191c1d, dark: 0xe3e2e6)
    static let onSurfaceVariant = Color.bookclub(light: 0x414755, dark: 0xc3c7d4)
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
    static let primaryTint16 = primary.opacity(0.16)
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
    let ink: Color

    static let cobalt = BookclubAccent(
        fill: .bookclub(light: 0xdde3ff, dark: 0x1d2c62),
        ink: .bookclub(light: 0x1636b8, dark: 0xc7d3ff)
    )
    static let sunset = BookclubAccent(
        fill: .bookclub(light: 0xffdcd0, dark: 0x5b2416),
        ink: .bookclub(light: 0x9c3418, dark: 0xffcbb8)
    )
    static let amber = BookclubAccent(
        fill: .bookclub(light: 0xffe5b3, dark: 0x4d3200),
        ink: .bookclub(light: 0x744c00, dark: 0xffd591)
    )
    static let clay = BookclubAccent(
        fill: .bookclub(light: 0xffd9de, dark: 0x5c1f2c),
        ink: .bookclub(light: 0x9d2f48, dark: 0xffc9d1)
    )
    static let lagoon = BookclubAccent(
        fill: .bookclub(light: 0xc9e7f5, dark: 0x0d3c51),
        ink: .bookclub(light: 0x0d4f6c, dark: 0xb6dff2)
    )
    static let moss = BookclubAccent(
        fill: .bookclub(light: 0xdcecc4, dark: 0x2c3d16),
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

/// `design-system/foundations.md` — Space. 8pt base.
enum BookclubSpace {
    static let s1: CGFloat = 8
    static let s2: CGFloat = 16
    static let s3: CGFloat = 24
    static let s4: CGFloat = 32
    static let s5: CGFloat = 40
    static let s6: CGFloat = 48

    /// Outside page margin on mobile.
    static let containerMargin: CGFloat = 20
    /// Inside a single component.
    static let stackSm: CGFloat = 12
    /// Between sibling elements.
    static let gutter: CGFloat = 16
    /// Inside cards.
    static let stackMd: CGFloat = 24
    /// Between content blocks.
    static let stackLg: CGFloat = 40

    static let cardPadding: CGFloat = 16
    static let cardPaddingLg: CGFloat = 24
    static let controlHeight: CGFloat = 56
    static let controlHeightSm: CGFloat = 40
    static let tapTarget: CGFloat = 44
}

/// `design-system/foundations.md` — Shape.
enum BookclubRadius {
    /// Checkbox — the single non-pill control.
    static let sm: CGFloat = 8
    static let card: CGFloat = 24
    static let input: CGFloat = 32
    /// Book covers stay deliberately sharp to protect cover art integrity.
    static let cover: CGFloat = 4
    static let pill: CGFloat = 9999

    static let ghostBorder: CGFloat = 2
    static let hairline: CGFloat = 1
    static let avatarRing: CGFloat = 2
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

    static let pressScale: CGFloat = 0.98

    /// `cubic-bezier(.2,0,0,1)`
    static let standard = Animation.timingCurve(0.2, 0, 0, 1, duration: durationBase)
    /// `cubic-bezier(.05,.7,.1,1)` — expressive entrances.
    static let expressive = Animation.timingCurve(0.05, 0.7, 0.1, 1, duration: durationSlow)
    /// `cubic-bezier(.34,1.56,.64,1)` — toggles and thumbs.
    static let spring = Animation.timingCurve(0.34, 1.56, 0.64, 1, duration: durationBase)
    /// Press feedback.
    static let press = Animation.timingCurve(0.2, 0, 0, 1, duration: durationFast)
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
    /// label-bold 14/20, Plus Jakarta Sans 700 — labels are always 700.
    static let labelBold = BookclubTextStyle(
        family: BookclubFontFamily.body, size: 14, weight: 700,
        lineHeight: 20, tracking: 0, relativeTo: .subheadline
    )
    /// label-sm 12/16, Plus Jakarta Sans 500
    static let labelSm = BookclubTextStyle(
        family: BookclubFontFamily.body, size: 12, weight: 500,
        lineHeight: 16, tracking: 0, relativeTo: .caption
    )

    /// The face at this style's axes, already scaled for the reader's text size.
    private var resolved: UIFont {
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
        return UIFontMetrics(forTextStyle: relativeTo.uiKit).scaledFont(for: base)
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

    var font: Font {
        Font(resolved)
    }

    /// Extra leading needed to reach the token's line height from the face's natural
    /// one. The token scales with the resolved font, so Dynamic Type keeps the ratio.
    var lineSpacing: CGFloat {
        let face = resolved
        let scaled = lineHeight * (face.pointSize / size)
        return max(0, scaled - face.lineHeight)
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
        self.font(style.font)
            .tracking(style.tracking)
            .lineSpacing(style.lineSpacing)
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
    var isEnabled: Bool = true
    var fullWidth: Bool = true

    func makeBody(configuration: Configuration) -> some View {
        let pressed = configuration.isPressed && isEnabled

        configuration.label
            .bookclubText(size == .lg ? .bodyMd : .labelBold)
            .fontWeight(.bold)
            .foregroundStyle(foreground)
            .padding(.horizontal, fullWidth ? 0 : size.horizontalPadding)
            .frame(maxWidth: fullWidth ? .infinity : nil)
            .frame(height: size.height)
            .background(background)
            .overlay {
                if variant == .ghost {
                    Capsule().stroke(BookclubColor.primary, lineWidth: BookclubRadius.ghostBorder)
                }
            }
            .clipShape(Capsule())
            .bookclubShadow(pressed ? BookclubShadow.press : restingShadow)
            .opacity(isEnabled ? 1 : 0.38)
            .scaleEffect(pressed ? BookclubMotion.pressScale : 1)
            .animation(BookclubMotion.press, value: configuration.isPressed)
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
        case .ghost, .text: return BookclubColor.primary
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

/// A group of things that belong together and are separable from the page.
/// 24pt radius, no border, cobalt ambient shadow.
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
/// Persistent label above, one hairline box, one helper line that is always present
/// so validating never shifts the layout. The hairline is the only border allowed:
/// no leading accent stripe, no coloured left edge.
struct BookclubField: View {
    let label: String
    let placeholder: String
    @Binding var text: String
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

    private var hasError: Bool { errorMessage != nil }

    private var border: Color {
        if hasError { return BookclubColor.error }
        return isFocused ? BookclubColor.primary : BookclubColor.outlineVariant
    }

    private var borderWidth: CGFloat {
        hasError || isFocused ? BookclubRadius.ghostBorder : BookclubRadius.hairline
    }

    var body: some View {
        VStack(alignment: .leading, spacing: 6) {
            Text(label)
                .bookclubText(.labelBold)
                .foregroundStyle(BookclubColor.onSurfaceVariant)

            HStack(spacing: BookclubSpace.stackSm) {
                Group {
                    if isSecure && !isRevealed.wrappedValue {
                        SecureField(placeholder, text: $text)
                    } else {
                        TextField(placeholder, text: $text)
                    }
                }
                .bookclubText(.bodyMd)
                .foregroundStyle(BookclubColor.onSurface)
                .textInputAutocapitalization(inputAutocapitalization)
                .textContentType(textContentType)
                .autocorrectionDisabled()
                .keyboardType(keyboardType)
                .submitLabel(submitLabel)
                .onSubmit(onSubmit)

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
            .frame(height: BookclubSpace.controlHeight)
            .background(BookclubColor.surfaceContainerLowest)
            .clipShape(RoundedRectangle(cornerRadius: BookclubRadius.input, style: .continuous))
            .overlay {
                RoundedRectangle(cornerRadius: BookclubRadius.input, style: .continuous)
                    .stroke(border, lineWidth: borderWidth)
            }

            // Always drawn, so appearing does not push the next field down. Colour
            // alone is invisible to colourblind readers — the icon and the sentence
            // carry the same information.
            Label {
                Text(errorMessage ?? " ")
            } icon: {
                Image(systemName: "exclamationmark.circle.fill")
            }
            .bookclubText(.labelSm)
            .foregroundStyle(BookclubColor.error)
            .opacity(hasError ? 1 : 0)
            .fixedSize(horizontal: false, vertical: true)
            .accessibilityHidden(!hasError)
        }
        .animation(BookclubMotion.press, value: isFocused)
        .animation(BookclubMotion.press, value: hasError)
    }
}

/// An inline message that stays on screen. Error uses the one alert hue; success
/// borrows mint.
struct BookclubNotice: View {
    let text: String
    let isError: Bool

    private var accent: Color {
        isError ? BookclubColor.error : BookclubColor.tertiary
    }

    var body: some View {
        HStack(alignment: .top, spacing: BookclubSpace.stackSm) {
            Image(systemName: isError ? "exclamationmark.circle" : "checkmark.circle")
                .font(.system(size: 16, weight: .medium))
                .padding(.top, 2)

            Text(text)
                .bookclubText(.labelBold)
                .fontWeight(.regular)
                .fixedSize(horizontal: false, vertical: true)
        }
        .foregroundStyle(accent)
        .padding(BookclubSpace.cardPadding)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(accent.opacity(0.08))
        .clipShape(RoundedRectangle(cornerRadius: BookclubRadius.sm, style: .continuous))
    }
}

/// Always circular; initials stand in until there is a picture.
struct BookclubAvatar: View {
    var image: UIImage?
    var name: String = ""
    var size: CGFloat = 44

    private var accent: BookclubAccent { BookclubAccent.forKey(name) }

    private var initials: String {
        name.split(separator: " ")
            .prefix(2)
            .compactMap { $0.first.map(String.init)?.uppercased() }
            .joined()
    }

    var body: some View {
        Group {
            if let image {
                Image(uiImage: image)
                    .resizable()
                    .scaledToFill()
            } else {
                Text(initials)
                    .font(.system(size: size * 0.36, weight: .heavy))
                    .foregroundStyle(accent.ink)
                    .frame(maxWidth: .infinity, maxHeight: .infinity)
                    .background(accent.fill)
            }
        }
        .frame(width: size, height: size)
        .clipShape(Circle())
        .accessibilityHidden(true)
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

    var body: some View {
        Button(action: action) {
            Text(label)
                .bookclubText(.labelBold)
                .foregroundStyle(isSelected ? BookclubColor.onPrimary : BookclubColor.onSurfaceVariant)
                .lineLimit(1)
                .padding(.horizontal, 16)
                .frame(height: 36)
                .background(isSelected ? BookclubColor.primary : BookclubColor.surfaceContainerLowest)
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

/// Pinned bottom chrome. The selected item is marked by colour *and* weight, never
/// colour alone.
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

    var body: some View {
        HStack(spacing: 2) {
            ForEach(items) { item in
                let isSelected = item.tab == selection

                Button {
                    guard !isSelected else { return }
                    selection = item.tab
                } label: {
                    VStack(spacing: 4) {
                        Image(systemName: isSelected ? (item.selectedIcon ?? item.icon) : item.icon)
                            .font(.system(size: 22, weight: .medium))
                            .frame(height: 24)

                        Text(item.label)
                            .bookclubText(.labelSm)
                            .fontWeight(isSelected ? .bold : .medium)
                    }
                    .foregroundStyle(isSelected ? BookclubColor.primary : BookclubColor.onSurfaceVariant)
                    .frame(maxWidth: .infinity, minHeight: BookclubSpace.tapTarget)
                    .contentShape(Rectangle())
                }
                .buttonStyle(.plain)
                .accessibilityAddTraits(isSelected ? [.isButton, .isSelected] : .isButton)
            }
        }
        .animation(BookclubMotion.press, value: selection)
        .padding(.horizontal, BookclubSpace.s1)
        .padding(.top, 10)
        .padding(.bottom, 6)
        .background(alignment: .top) {
            BookclubColor.surfaceContainerLowest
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
        VStack(alignment: .leading, spacing: 8) {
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
        // Horizontal bleed only. The artwork is dark at the top, and running it under the
        // status bar leaves the clock unreadable.
        .ignoresSafeArea(edges: .horizontal)
        .allowsHitTesting(false)
        .accessibilityHidden(true)
    }
}

/// The reading-room artwork, drifting upward behind the auth screens at a few
/// percent opacity.
///
/// Only `offset` animates — a transform, so no per-frame redraw and no layout work.
/// It is decoration: no touches, hidden from assistive tech, still under reduced
/// motion.
struct BookclubPatternBackground: View {
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @State private var isDrifting = false

    /// `ReadingRoom` is 1402 × 1122. The tile keeps that ratio so the artwork is
    /// never stretched and every repeat lines up with the one before it.
    private static let tileRatio: CGFloat = 1122.0 / 1402.0
    /// Slow enough to read as ambience rather than as something moving.
    private static let period: Double = 48
    /// Texture, not illustration — legible only if you go looking for it.
    private static let tint: Double = 0.06

    var body: some View {
        GeometryReader { proxy in
            let tileHeight = max(proxy.size.width * Self.tileRatio, 1)
            let count = Int((proxy.size.height / tileHeight).rounded(.up)) + 2

            VStack(spacing: 0) {
                ForEach(0..<count, id: \.self) { _ in
                    Image("ReadingRoom")
                        .resizable()
                        .scaledToFill()
                        .frame(width: proxy.size.width, height: tileHeight)
                        .clipped()
                        // Each repeat fades out before it meets the next, so the
                        // loop has no seam to notice.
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

/// Page scaffold — flat `--surface`, 20px mobile margins, 24px rhythm. Every screen
/// sits in one of these; the pattern is opt-in and only the auth screens take it.
struct BookclubPage<Content: View>: View {
    var topPadding: CGFloat = BookclubSpace.stackMd
    var showsPattern = true
    @ViewBuilder let content: () -> Content

    var body: some View {
        ZStack {
            BookclubColor.surface
                .ignoresSafeArea()

            if showsPattern {
                BookclubPatternBackground()
                    .ignoresSafeArea()
            }

            ScrollView {
                VStack(alignment: .leading, spacing: BookclubSpace.stackMd, content: content)
                    .padding(.horizontal, BookclubSpace.containerMargin)
                    .padding(.top, topPadding)
                    .padding(.bottom, BookclubSpace.stackLg)
            }
            .scrollDismissesKeyboard(.interactively)
        }
    }
}

/// A section header inside a page: one line of `label-bold`, optionally with an action
/// on the trailing edge. Deliberately not uppercase and not tracked out.
struct BookclubSectionHeader: View {
    let title: String
    var actionLabel: String?
    var action: (() -> Void)?

    var body: some View {
        HStack(alignment: .firstTextBaseline, spacing: BookclubSpace.stackSm) {
            Text(title)
                .bookclubText(.labelBold)
                .foregroundStyle(BookclubColor.onSurfaceVariant)

            Spacer(minLength: 0)

            if let actionLabel, let action {
                Button(actionLabel, action: action)
                    .buttonStyle(BookclubButtonStyle(variant: .text, size: .sm, fullWidth: false))
            }
        }
    }
}

/// Reading progress. The one place mint appears.
///
/// The percentage uses tabular figures and the label keeps its slot whether or not
/// there is a number in it, so counting up never nudges the row.
struct BookclubProgressBar: View {
    /// 0…1. Values outside are clamped rather than drawn past the track.
    let fraction: Double
    var label: String?
    var showsPercent = true

    private var clamped: Double { min(1, max(0, fraction)) }

    var body: some View {
        VStack(alignment: .leading, spacing: 6) {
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
                            .foregroundStyle(BookclubColor.tertiary)
                    }
                }
            }

            GeometryReader { proxy in
                ZStack(alignment: .leading) {
                    Capsule().fill(BookclubColor.surfaceContainerHigh)

                    Capsule()
                        .fill(BookclubColor.tertiary)
                        .frame(width: max(clamped > 0 ? 8 : 0, proxy.size.width * clamped))
                }
            }
            .frame(height: 8)
            .animation(BookclubMotion.expressive, value: clamped)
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
            .frame(width: size.width, height: (size.width * 1.5).rounded())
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
        /// The focused reading card.
        case hero
        /// Library grid and club rows.
        case md
        /// Inline lists.
        case sm

        var width: CGFloat {
            switch self {
            case .hero: return 116
            case .md: return 84
            case .sm: return 56
            }
        }

        var titleStyle: BookclubTextStyle {
            switch self {
            case .hero, .md: return .labelBold
            case .sm: return .labelSm
            }
        }
    }

    let title: String
    var url: URL?
    var size: Size = .md

    private var width: CGFloat { size.width }
    /// `foundations.md` — covers are 1.5.
    private var height: CGFloat { (width * 1.5).rounded() }

    var body: some View {
        Group {
            if let url {
                AsyncImage(url: url, transaction: Transaction(animation: BookclubMotion.standard)) { phase in
                    switch phase {
                    case .success(let image):
                        image.resizable().scaledToFill()
                    case .failure:
                        typeset
                    case .empty:
                        BookclubColor.surfaceContainerHigh
                    @unknown default:
                        typeset
                    }
                }
            } else {
                typeset
            }
        }
        .frame(width: width, height: height)
        .clipShape(RoundedRectangle(cornerRadius: BookclubRadius.cover, style: .continuous))
        // Cover art runs to its own edge and a pale cover would otherwise dissolve into
        // the card. This hairline is the exception rule 6 allows for art, not a border.
        .overlay {
            RoundedRectangle(cornerRadius: BookclubRadius.cover, style: .continuous)
                .strokeBorder(BookclubColor.onSurface.opacity(0.10), lineWidth: 0.5)
        }
        .bookclubShadow(.level1)
        .accessibilityHidden(true)
    }

    /// Picked from the title, so a book without art still looks like *that* book —
    /// and a library of them looks like a shelf rather than a spreadsheet.
    private var accent: BookclubAccent { BookclubAccent.forKey(title) }

    private var typeset: some View {
        Text(title)
            .bookclubText(size.titleStyle)
            .foregroundStyle(accent.ink)
            .multilineTextAlignment(.leading)
            .lineLimit(4)
            .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .topLeading)
            .padding(size == .sm ? 6 : 10)
            .background(accent.fill)
    }
}

/// What a screen shows when it has nothing yet: one line saying what is missing, one
/// saying what it will hold, and the actions that fill it. No illustration, no emoji —
/// but one glyph on a tinted tile, so an empty screen is not an empty grey card.
struct BookclubEmptyState<Actions: View>: View {
    let title: String
    let message: String
    /// SF Symbol naming what the screen will hold once it holds something.
    var glyph: String?
    var accent: BookclubAccent = .cobalt
    @ViewBuilder var actions: () -> Actions

    var body: some View {
        BookclubCard(padding: BookclubSpace.cardPaddingLg) {
            VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                if let glyph {
                    Image(systemName: glyph)
                        .font(.system(size: 22, weight: .medium))
                        .foregroundStyle(accent.ink)
                        .frame(width: 48, height: 48)
                        .background(accent.fill)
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

                actions()
                    .padding(.top, 4)
            }
            .frame(maxWidth: .infinity, alignment: .leading)
        }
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
    @ViewBuilder var trailing: () -> Trailing

    enum Role {
        case normal
        /// A row that does something rather than showing something. Cobalt title, no
        /// chevron — signing out, sending a link.
        case action
        /// Deleting. The error hue is reserved for what cannot be undone.
        case destructive
    }

    private var titleColor: Color {
        switch role {
        case .normal: return BookclubColor.onSurface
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
            HStack(spacing: BookclubSpace.stackSm) {
                Text(title)
                    .bookclubText(.bodyMd)
                    .fontWeight(.medium)
                    .foregroundStyle(titleColor)

                Spacer(minLength: 0)

                trailing()

                if action != nil, role == .normal {
                    Image(systemName: "chevron.right")
                        .font(.system(size: 13, weight: .semibold))
                        .foregroundStyle(BookclubColor.outline)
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
}

extension BookclubSettingsRow where Trailing == EmptyView {
    init(
        title: String,
        note: String? = nil,
        role: Role = .normal,
        action: (() -> Void)? = nil
    ) {
        self.init(title: title, note: note, role: role, action: action) { EmptyView() }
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
            .lineLimit(1)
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
    var onSubmit: () -> Void

    var body: some View {
        HStack(spacing: BookclubSpace.stackSm) {
            Image(systemName: "magnifyingglass")
                .font(.system(size: 17, weight: .regular))
                .foregroundStyle(BookclubColor.onSurfaceVariant)

            TextField(placeholder, text: $text)
                .bookclubText(.bodyMd)
                .foregroundStyle(BookclubColor.onSurface)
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
