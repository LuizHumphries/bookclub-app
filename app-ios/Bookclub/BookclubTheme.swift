import SwiftUI

enum BookclubPalette {
    static let parchment = Color(red: 252 / 255, green: 249 / 255, blue: 246 / 255)
    static let parchmentBright = Color.white
    static let parchmentLow = Color(red: 246 / 255, green: 243 / 255, blue: 240 / 255)
    static let parchmentHigh = Color(red: 234 / 255, green: 232 / 255, blue: 229 / 255)
    static let ink = Color(red: 18 / 255, green: 25 / 255, blue: 21 / 255)
    static let inkSoft = Color(red: 67 / 255, green: 72 / 255, blue: 68 / 255)
    static let outline = Color(red: 116 / 255, green: 120 / 255, blue: 116 / 255)
    static let outlineSoft = Color(red: 196 / 255, green: 199 / 255, blue: 195 / 255)
    static let brass = Color(red: 184 / 255, green: 134 / 255, blue: 11 / 255)
    static let error = Color(red: 186 / 255, green: 26 / 255, blue: 26 / 255)
    static let success = Color(red: 65 / 255, green: 88 / 255, blue: 66 / 255)
}

extension Color {
    static let bookclubParchment = BookclubPalette.parchment
    static let bookclubParchmentBright = BookclubPalette.parchmentBright
    static let bookclubParchmentLow = BookclubPalette.parchmentLow
    static let bookclubParchmentHigh = BookclubPalette.parchmentHigh
    static let bookclubInk = BookclubPalette.ink
    static let bookclubInkSoft = BookclubPalette.inkSoft
    static let bookclubOutline = BookclubPalette.outline
    static let bookclubOutlineSoft = BookclubPalette.outlineSoft
    static let bookclubBrass = BookclubPalette.brass
    static let bookclubError = BookclubPalette.error
    static let bookclubSuccess = BookclubPalette.success
}

extension Font {
    // The bundled brand fonts will replace these system fallbacks when added.
    static let bookclubDisplay = Font.system(size: 34, weight: .semibold, design: .serif)
    static let bookclubHeadline = Font.system(size: 28, weight: .semibold, design: .serif)
    static let bookclubHeadlineSmall = Font.system(size: 22, weight: .semibold, design: .serif)
    static let bookclubBody = Font.system(size: 16, weight: .regular, design: .default)
    static let bookclubBodySmall = Font.system(size: 14, weight: .regular, design: .default)
    static let bookclubLabel = Font.system(size: 12, weight: .semibold, design: .default)
}

struct ArchivalPrimaryButtonStyle: ButtonStyle {
    func makeBody(configuration: Configuration) -> some View {
        configuration.label
            .font(.bookclubLabel)
            .tracking(1.2)
            .foregroundStyle(Color.bookclubParchment)
            .frame(maxWidth: .infinity)
            .frame(height: 52)
            .background(Color.bookclubInk)
            .overlay {
                RoundedRectangle(cornerRadius: 8)
                    .stroke(Color.bookclubInk, lineWidth: 1)
            }
            .clipShape(RoundedRectangle(cornerRadius: 8))
            .scaleEffect(configuration.isPressed ? 0.985 : 1)
            .shadow(
                color: Color.bookclubInk.opacity(configuration.isPressed ? 0.16 : 0.08),
                radius: configuration.isPressed ? 1 : 4,
                y: configuration.isPressed ? 1 : 2
            )
            .animation(.easeOut(duration: 0.14), value: configuration.isPressed)
    }
}

struct ArchivalSecondaryButtonStyle: ButtonStyle {
    func makeBody(configuration: Configuration) -> some View {
        configuration.label
            .font(.bookclubLabel)
            .tracking(1.2)
            .foregroundStyle(Color.bookclubInk)
            .frame(maxWidth: .infinity)
            .frame(height: 52)
            .background(Color.bookclubParchment.opacity(configuration.isPressed ? 0.5 : 1))
            .overlay {
                RoundedRectangle(cornerRadius: 8)
                    .stroke(Color.bookclubInk, lineWidth: 1)
            }
            .clipShape(RoundedRectangle(cornerRadius: 8))
            .scaleEffect(configuration.isPressed ? 0.985 : 1)
            .animation(.easeOut(duration: 0.14), value: configuration.isPressed)
    }
}

struct LedgerField: View {
    let label: String
    let placeholder: String
    @Binding var text: String
    var keyboardType: UIKeyboardType = .default
    var isSecure = false
    var isRevealed: Binding<Bool> = .constant(false)
    var showsVisibilityToggle = false
    var isFocused = false

    init(
        label: String,
        placeholder: String,
        text: Binding<String>,
        keyboardType: UIKeyboardType = .default,
        isSecure: Bool = false,
        isRevealed: Binding<Bool> = .constant(false),
        showsVisibilityToggle: Bool = false,
        isFocused: Bool = false
    ) {
        self.label = label
        self.placeholder = placeholder
        self._text = text
        self.keyboardType = keyboardType
        self.isSecure = isSecure
        self.isRevealed = isRevealed
        self.showsVisibilityToggle = showsVisibilityToggle
        self.isFocused = isFocused
    }

    var body: some View {
        VStack(alignment: .leading, spacing: 8) {
            Text(label.uppercased())
                .font(.bookclubLabel)
                .tracking(1.2)
                .foregroundStyle(Color.bookclubInkSoft)

            HStack(spacing: 12) {
                Group {
                    if isSecure && !isRevealed.wrappedValue {
                        SecureField(placeholder, text: $text)
                    } else {
                        TextField(placeholder, text: $text)
                    }
                }
                .font(.bookclubBody)
                .textInputAutocapitalization(.never)
                .autocorrectionDisabled()
                .keyboardType(keyboardType)

                if showsVisibilityToggle {
                    Button {
                        isRevealed.wrappedValue.toggle()
                    } label: {
                            Image(systemName: isRevealed.wrappedValue ? "eye.slash" : "eye")
                            .font(.system(size: 15, weight: .regular))
                            .foregroundStyle(Color.bookclubInkSoft)
                            .frame(width: 28, height: 28)
                    }
                    .buttonStyle(.plain)
                    .accessibilityLabel(isRevealed.wrappedValue ? "Hide password" : "Show password")
                }
            }
            .padding(.bottom, 10)
            .overlay(alignment: .bottom) {
                Rectangle()
                    .fill(isFocused ? Color.bookclubInk : Color.bookclubOutline)
                    .frame(height: isFocused ? 2 : 1)
            }
        }
    }
}

struct AccountHeader: View {
    let eyebrow: String
    let title: String
    let subtitle: String

    var body: some View {
        VStack(alignment: .leading, spacing: 14) {
            Text(eyebrow.uppercased())
                .font(.bookclubLabel)
                .tracking(1.8)
                .foregroundStyle(Color.bookclubBrass)

            Text(title)
                .font(.bookclubHeadline)
                .foregroundStyle(Color.bookclubInk)
                .fixedSize(horizontal: false, vertical: true)

            Text(subtitle)
                .font(.bookclubBody)
                .foregroundStyle(Color.bookclubInkSoft)
                .fixedSize(horizontal: false, vertical: true)
        }
    }
}

struct AccountNotice: View {
    let text: String
    let isError: Bool

    var body: some View {
        HStack(alignment: .top, spacing: 10) {
            Image(systemName: isError ? "exclamationmark.circle" : "checkmark.circle")
                .font(.system(size: 15, weight: .medium))
                .padding(.top, 1)

            Text(text)
                .font(.bookclubBodySmall)
                .fixedSize(horizontal: false, vertical: true)
        }
        .foregroundStyle(isError ? Color.bookclubError : Color.bookclubSuccess)
        .padding(14)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background((isError ? Color.bookclubError : Color.bookclubSuccess).opacity(0.08))
        .overlay {
            RoundedRectangle(cornerRadius: 8)
                .stroke((isError ? Color.bookclubError : Color.bookclubSuccess).opacity(0.28), lineWidth: 1)
        }
        .clipShape(RoundedRectangle(cornerRadius: 8))
    }
}

struct ArchiveMark: View {
    var body: some View {
        ZStack {
            Circle()
                .stroke(Color.bookclubInk, lineWidth: 1)
                .frame(width: 64, height: 64)

            Image(systemName: "book.closed")
                .font(.system(size: 25, weight: .light))
                .foregroundStyle(Color.bookclubInk)
        }
        .accessibilityHidden(true)
    }
}
