import SwiftUI

struct PreferencesGroup: View {
    let copy: BookclubCopy

    @Environment(AppSettings.self) private var settings

    private var themeLabels: [(AppTheme, String)] {
        [(.light, copy.themeLight), (.dark, copy.themeDark)]
    }

    private var iconItems: [BookclubAppIconPickerItem] {
        return AppIcon.allCases.map { icon in
            BookclubAppIconPickerItem(
                id: icon.id,
                label: label(for: icon),
                previewAsset: icon.previewAsset
            )
        }
    }

    private func label(for icon: AppIcon) -> String {
        switch icon {
        case .nooklingA1: copy.appIconOriginal
        case .nooklingA2: copy.appIconSpark
        case .nooklingA3: copy.appIconTide
        case .nooklingA4: copy.appIconGarden
        case .nooklingA5: copy.appIconCozy
        case .nooklingA6: copy.appIconNight
        }
    }

    var body: some View {
        BookclubSettingsGroup(title: copy.accountSectionPreferences) {
            ChoiceRow(title: copy.languageLabel) {
                ForEach(AppLanguage.allCases) { language in
                    BookclubChip(
                        label: language.displayName,
                        isSelected: settings.language == language
                    ) {
                        settings.setLanguage(language)
                    }
                }
            }

            BookclubRowDivider()

            ChoiceRow(title: copy.themeLabel) {
                ForEach(themeLabels, id: \.0) { theme, label in
                    BookclubChip(label: label, isSelected: settings.theme == theme) {
                        settings.theme = theme
                    }
                }
            }

            BookclubRowDivider()

            BookclubAppIconPicker(
                title: copy.appIconLabel,
                items: iconItems,
                selectedID: settings.icon.id
            ) { selectedID in
                guard let icon = AppIcon(rawValue: selectedID) else { return }
                Task { await settings.setIcon(icon) }
            }
        }
    }
}
