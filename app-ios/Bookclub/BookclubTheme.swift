import SwiftUI
import UIKit

// MARK: - Tokens
//
// Mirrors `design-system/tokens/*.css`. Values are literal on purpose: they are
// auditable line by line against the CSS. Nothing outside this file may hardcode a
// colour, radius, spacing, shadow, or type size.

extension Color {
    /// Hex as written in `tokens/colors.css`, so the two can be diffed by eye.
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

/// `design-system/tokens/colors.css`
///
/// The light column is the token file, hex for hex. The dark column is a Bookclub
/// addition — the design system has no dark theme (`readme.md`, "Gaps"), and the
/// deviation is recorded in `design-system/INTEGRATION.md`. Brand hues keep their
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

/// `design-system/tokens/spacing.css` — 8px base.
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

/// `design-system/tokens/shape.css`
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

/// `design-system/tokens/elevation.css`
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

/// `design-system/tokens/motion.css` — fast and springy, never floaty.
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
// `design-system/tokens/typography.css`.
//
// The brand faces are NOT bundled yet — see `design-system/INTEGRATION.md`. Until the
// woff2/ttf files are added to the target and declared in `UIAppFonts`, every style
// falls back to the system face at the correct size, weight, tracking and line height,
// so layout is already right and only the letterforms change on swap. `brandFont` is
// the single place that swap happens.

enum BookclubFontFamily {
    /// Montserrat — headings, 700/800/900.
    static let display = "Montserrat"
    /// Be Vietnam Pro — body and UI, 400/500/700.
    static let body = "BeVietnamPro"

    static func postScriptName(family: String, weight: Font.Weight) -> String {
        let suffix: String
        switch weight {
        case .black: suffix = "Black"
        case .heavy: suffix = "ExtraBold"
        case .bold: suffix = "Bold"
        case .semibold: suffix = "SemiBold"
        case .medium: suffix = "Medium"
        default: suffix = "Regular"
        }
        return "\(family)-\(suffix)"
    }
}

struct BookclubTextStyle {
    let family: String
    let size: CGFloat
    let weight: Font.Weight
    let lineHeight: CGFloat
    let tracking: CGFloat
    let relativeTo: Font.TextStyle

    /// display-lg 48/56, Montserrat 900, -0.02em
    static let displayLg = BookclubTextStyle(
        family: BookclubFontFamily.display, size: 48, weight: .black,
        lineHeight: 56, tracking: -0.02 * 48, relativeTo: .largeTitle
    )
    /// headline-lg 32/40 (28/34 mobile), Montserrat 800, -0.01em
    static let headlineLg = BookclubTextStyle(
        family: BookclubFontFamily.display, size: 28, weight: .heavy,
        lineHeight: 34, tracking: -0.01 * 28, relativeTo: .title
    )
    /// headline-md 24/32, Montserrat 700
    static let headlineMd = BookclubTextStyle(
        family: BookclubFontFamily.display, size: 24, weight: .bold,
        lineHeight: 32, tracking: 0, relativeTo: .title2
    )
    /// body-lg 18/28, Be Vietnam Pro 400
    static let bodyLg = BookclubTextStyle(
        family: BookclubFontFamily.body, size: 18, weight: .regular,
        lineHeight: 28, tracking: 0, relativeTo: .body
    )
    /// body-md 16/24, Be Vietnam Pro 400
    static let bodyMd = BookclubTextStyle(
        family: BookclubFontFamily.body, size: 16, weight: .regular,
        lineHeight: 24, tracking: 0, relativeTo: .body
    )
    /// label-bold 14/20, Be Vietnam Pro 700 — labels are always 700.
    static let labelBold = BookclubTextStyle(
        family: BookclubFontFamily.body, size: 14, weight: .bold,
        lineHeight: 20, tracking: 0, relativeTo: .subheadline
    )
    /// label-sm 12/16, Be Vietnam Pro 500
    static let labelSm = BookclubTextStyle(
        family: BookclubFontFamily.body, size: 12, weight: .medium,
        lineHeight: 16, tracking: 0, relativeTo: .caption
    )

    var font: Font {
        let name = BookclubFontFamily.postScriptName(family: family, weight: weight)
        if UIFont(name: name, size: size) != nil {
            return .custom(name, size: size, relativeTo: relativeTo)
        }
        return .system(size: size, weight: weight)
    }

    /// Extra leading needed to reach the token's line height from the face's natural one.
    var lineSpacing: CGFloat {
        let name = BookclubFontFamily.postScriptName(family: family, weight: weight)
        let resolved = UIFont(name: name, size: size)
            ?? UIFont.systemFont(ofSize: size, weight: weight.uiKit)
        return max(0, lineHeight - resolved.lineHeight)
    }
}

extension Font.Weight {
    fileprivate var uiKit: UIFont.Weight {
        switch self {
        case .black: return .black
        case .heavy: return .heavy
        case .bold: return .bold
        case .semibold: return .semibold
        case .medium: return .medium
        default: return .regular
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
// Native equivalents of `design-system/components/`. Geometry and states match the
// reference implementation; the code does not.

/// `components/core/Button.jsx`.
///
/// `primary` carries the brand gradient and the heavy CTA shadow — one per screen.
/// Press scales to 98% and drops shadow blur.
struct BookclubButtonStyle: ButtonStyle {
    enum Variant {
        case primary
        case solid
        case ghost
        case tonal
        case text
        /// Not in `Button.d.ts`: the error tokens applied to the tonal geometry, so a
        /// destructive confirmation never wears the brand gradient. See
        /// `design-system/INTEGRATION.md`.
        case danger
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

        /// `components/core/Button.jsx` pads inline buttons rather than stretching them.
        var horizontalPadding: CGFloat {
            switch self {
            case .lg: return 28
            case .md: return 24
            case .sm: return 18
            }
        }
    }

    var variant: Variant = .primary
    var size: Size = .lg
    var isEnabled: Bool = true
    var fullWidth: Bool = true

    func makeBody(configuration: Configuration) -> some View {
        let pressed = configuration.isPressed && isEnabled

        configuration.label
            .bookclubText(variant == .primary || size == .lg ? .bodyMd : .labelBold)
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
        case .primary: LinearGradient.bookclubHype
        case .solid: BookclubColor.primary
        case .tonal: BookclubColor.primaryFixed
        case .danger: BookclubColor.errorContainer
        case .ghost, .text: Color.clear
        }
    }

    private var foreground: Color {
        switch variant {
        case .primary: return BookclubColor.onGradient
        case .solid: return BookclubColor.onPrimary
        case .tonal: return BookclubColor.onPrimaryFixedVariant
        case .danger: return BookclubColor.onErrorContainer
        case .ghost, .text: return BookclubColor.primary
        }
    }

    private var restingShadow: BookclubShadow {
        switch variant {
        case .primary: return .cta
        case .solid: return .level1
        case .ghost, .tonal, .text, .danger: return BookclubShadow(color: .clear, radius: 0, y: 0)
        }
    }
}

/// `components/core/Card.jsx` — 24px radius, no border, cobalt ambient shadow.
struct BookclubCard<Content: View>: View {
    var padding: CGFloat = 0
    @ViewBuilder let content: () -> Content

    var body: some View {
        VStack(spacing: 0, content: content)
            .padding(padding)
            .background(BookclubColor.surfaceContainerLowest)
            .clipShape(RoundedRectangle(cornerRadius: BookclubRadius.card, style: .continuous))
            .bookclubShadow(.level1)
    }
}

/// `components/forms/Input.jsx`, in the stacked-card arrangement the auth kit uses
/// (`ui_kits/mobile_app/AuthScreens.jsx`): rows inside one card, hairline separators.
///
/// Labels are persistent — a placeholder vanishes exactly when the reader still
/// needs it — and each error sits next to the input that caused it.
struct BookclubField: View {
    let label: String
    let placeholder: String
    @Binding var text: String
    var isFocused = false
    var errorMessage: String?
    var isSecure = false
    var isRevealed: Binding<Bool> = .constant(false)
    var showsVisibilityToggle = false
    var showsSeparator = true
    var keyboardType: UIKeyboardType = .default
    var textContentType: UITextContentType?
    var submitLabel: SubmitLabel = .next
    var inputAutocapitalization: TextInputAutocapitalization = .never
    var revealLabel: String = "Show password"
    var hideLabel: String = "Hide password"
    var onSubmit: () -> Void = {}

    private var hasError: Bool { errorMessage != nil }

    /// Focus and error read as a tint plus a thicker underline. Both are overlays on
    /// a fixed-height row, so nothing around the field moves.
    private var accent: Color {
        if hasError { return BookclubColor.error }
        return isFocused ? BookclubColor.primary : .clear
    }

    private var tint: Color {
        if hasError { return BookclubColor.error.opacity(0.06) }
        return isFocused ? BookclubColor.primaryTint08 : .clear
    }

    var body: some View {
        VStack(alignment: .leading, spacing: 2) {
            Text(label)
                .bookclubText(.labelSm)
                .fontWeight(.bold)
                .foregroundStyle(hasError ? BookclubColor.error : BookclubColor.onSurfaceVariant)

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
            .frame(minHeight: BookclubSpace.tapTarget)

            if let errorMessage {
                // Colour alone is invisible to colourblind readers — the icon and the
                // sentence carry the same information.
                Label {
                    Text(errorMessage)
                } icon: {
                    Image(systemName: "exclamationmark.circle.fill")
                }
                .bookclubText(.labelSm)
                .foregroundStyle(BookclubColor.error)
                .fixedSize(horizontal: false, vertical: true)
                .padding(.bottom, 4)
                .transition(.opacity)
            }
        }
        .padding(.leading, 18)
        .padding(.trailing, showsVisibilityToggle ? 6 : 18)
        .padding(.vertical, 10)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(tint)
        .overlay(alignment: .bottom) {
            if showsSeparator || accent != .clear {
                Rectangle()
                    .fill(accent == .clear ? BookclubColor.surfaceContainerHigh : accent)
                    .frame(height: accent == .clear ? BookclubRadius.hairline : 2)
            }
        }
        .animation(BookclubMotion.press, value: isFocused)
        .animation(BookclubMotion.press, value: hasError)
    }
}

/// Inline validation / confirmation. Error uses the one alert hue; success borrows
/// Neon Mint, per `readme.md`.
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

/// `components/core/Avatar.jsx` — always circular; initials stand in until there is
/// a picture.
struct BookclubAvatar: View {
    var image: UIImage?
    var name: String = ""
    var size: CGFloat = 44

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
                    .foregroundStyle(BookclubColor.onPrimaryFixedVariant)
                    .frame(maxWidth: .infinity, maxHeight: .infinity)
                    .background(BookclubColor.primaryFixed)
            }
        }
        .frame(width: size, height: size)
        .clipShape(Circle())
        .accessibilityHidden(true)
    }
}

/// `components/core/Chip.jsx`, used here as a single-choice option rather than a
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

/// The app mark, in the tile geometry from `ui_kits/mobile_app/AuthScreens.jsx`.
/// Falls back to a type-and-glyph tile so the build never depends on the artwork.
struct BookclubBrandTile: View {
    var size: CGFloat = 96

    private static let hasArtwork = UIImage(named: "BrandMark") != nil

    var body: some View {
        Group {
            if Self.hasArtwork {
                Image("BrandMark")
                    .resizable()
                    .scaledToFit()
                    .padding(size * 0.04)
                    .frame(width: size, height: size)
                    .background(BookclubColor.surfaceContainerLowest)
            } else {
                VStack(spacing: 4) {
                    Image(systemName: "book.closed")
                        .font(.system(size: size * 0.35, weight: .medium))
                    Text("Bookclub")
                        .bookclubText(.labelSm)
                        .fontWeight(.bold)
                }
                .foregroundStyle(BookclubColor.primary)
                .frame(width: size, height: size)
                .background(BookclubColor.surfaceContainerLowest)
            }
        }
        .frame(width: size, height: size)
        .clipShape(RoundedRectangle(cornerRadius: size * 0.25, style: .continuous))
        .bookclubShadow(.level1)
        .accessibilityElement(children: .ignore)
        .accessibilityLabel("Bookclub")
    }
}

/// `ui_kits/mobile_app/AppShell.jsx` — `BottomNav`. The selected item is marked by
/// colour *and* weight, never colour alone.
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

/// Centred title + subtitle block used by every auth screen.
struct BookclubAuthHeader: View {
    let title: String
    let subtitle: String
    var centered = true

    var body: some View {
        VStack(alignment: centered ? .center : .leading, spacing: 6) {
            Text(title)
                .bookclubText(.headlineLg)
                .foregroundStyle(BookclubColor.onSurface)
                .multilineTextAlignment(centered ? .center : .leading)
                .fixedSize(horizontal: false, vertical: true)

            Text(subtitle)
                .bookclubText(.bodyMd)
                .foregroundStyle(BookclubColor.onSurfaceVariant)
                .multilineTextAlignment(centered ? .center : .leading)
                .fixedSize(horizontal: false, vertical: true)
        }
        .frame(maxWidth: .infinity, alignment: centered ? .center : .leading)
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

/// Page scaffold — flat `--surface`, 20px mobile margins, 24px rhythm.
struct BookclubAuthScrollView<Content: View>: View {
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
