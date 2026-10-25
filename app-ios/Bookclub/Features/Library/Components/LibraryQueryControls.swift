import SwiftUI

struct LibraryQueryControls: View {
    @Binding var query: LibraryQuery
    let categories: [LibraryCategoryOption]
    let copy: BookclubCopy
    let years: [Int]
    /// Years that at least one Want-to-read book is planned for. Empty hides the filter.
    var plannedYears: [Int] = []
    @Binding var customRangeStart: Date
    @Binding var customRangeEnd: Date
    @Binding var isDateRangePresented: Bool

    @Environment(\.dynamicTypeSize) private var dynamicTypeSize

    private var filterCount: Int {
        [query.genre != .all, query.date != .all, query.plannedYear != .any].filter { $0 }.count
    }

    var body: some View {
        Group {
            if dynamicTypeSize.isBookclubAccessibilitySize {
                VStack(spacing: BookclubSpace.s1) {
                    sortMenu
                    filterMenu
                }
            } else {
                HStack(spacing: BookclubSpace.s1) {
                    sortMenu
                    filterMenu
                }
            }
        }
        .sheet(isPresented: $isDateRangePresented) {
            LibraryDateRangeSheet(
                copy: copy,
                start: $customRangeStart,
                end: $customRangeEnd,
                onApply: { start, end in
                    query.date = .custom(start: start, end: end)
                    isDateRangePresented = false
                },
                onCancel: { isDateRangePresented = false }
            )
        }
    }

    private var sortValue: String {
        switch query.sort {
        case .latestActivity: return copy.librarySortLatestActivity
        case .dateAdded: return copy.librarySortDateAdded
        case .titleAZ: return copy.librarySortTitleAZ
        case .titleZA: return copy.librarySortTitleZA
        }
    }

    private var genreValue: String {
        switch query.genre {
        case .all: return copy.libraryGenreAll
        case .unknown: return copy.libraryGenreUnknown
        case let .category(key): return categories.first { $0.key == key }?.label ?? copy.libraryGenreAll
        }
    }

    private var dateValue: String {
        switch query.date {
        case .all: return copy.libraryDateAll
        case let .year(year): return "\(copy.libraryDateYear) \(year)"
        case .custom: return copy.libraryDateCustom
        }
    }

    private var plannedYearValue: String {
        switch query.plannedYear {
        case .any: return copy.plannedYearFilterAll
        case .none: return copy.plannedYearFilterNone
        case let .year(year): return copy.plannedYearOption(year)
        }
    }

    private var showsPlannedYearFilter: Bool {
        !plannedYears.isEmpty || query.plannedYear != .any
    }

    private var plannedYearMenu: some View {
        Menu {
            queryOption(copy.plannedYearFilterAll, isSelected: query.plannedYear == .any) {
                query.plannedYear = .any
            }
            queryOption(copy.plannedYearFilterNone, isSelected: query.plannedYear == .none) {
                query.plannedYear = .none
            }
            ForEach(plannedYears, id: \.self) { year in
                queryOption(copy.plannedYearOption(year), isSelected: query.plannedYear == .year(year)) {
                    query.plannedYear = .year(year)
                }
            }
        } label: {
            filterGroupLabel(copy.plannedYearFilterLabel, value: plannedYearValue)
        }
    }

    private var sortMenu: some View {
        Menu {
            queryOption(copy.librarySortLatestActivity, isSelected: query.sort == .latestActivity) {
                query.sort = .latestActivity
            }
            queryOption(copy.librarySortDateAdded, isSelected: query.sort == .dateAdded) {
                query.sort = .dateAdded
            }
            queryOption(copy.librarySortTitleAZ, isSelected: query.sort == .titleAZ) {
                query.sort = .titleAZ
            }
            queryOption(copy.librarySortTitleZA, isSelected: query.sort == .titleZA) {
                query.sort = .titleZA
            }
        } label: {
            utilityLabel(
                title: copy.librarySortLabel,
                systemImage: "arrow.up.arrow.down",
                isActive: query.sort != .latestActivity
            )
        }
        .accessibilityLabel(copy.librarySortLabel)
        .accessibilityValue(sortValue)
    }

    /// Genre and date are submenus, not sections. A library of any size pushes the date
    /// rows off the bottom of a flat menu — one category per book read — so the two
    /// filters are peers here and each opens onto its own short list.
    private var filterMenu: some View {
        Menu {
            Menu {
                queryOption(copy.libraryGenreAll, isSelected: query.genre == .all) {
                    query.genre = .all
                }
                queryOption(copy.libraryGenreUnknown, isSelected: query.genre == .unknown) {
                    query.genre = .unknown
                }
                ForEach(categories) { category in
                    queryOption(category.label, isSelected: query.genre == .category(category.key)) {
                        query.genre = .category(category.key)
                    }
                }
            } label: {
                filterGroupLabel(copy.libraryGenreLabel, value: genreValue)
            }

            Menu {
                queryOption(copy.libraryDateAll, isSelected: query.date == .all) {
                    query.date = .all
                }
                ForEach(years, id: \.self) { year in
                    queryOption("\(copy.libraryDateYear) \(year)", isSelected: query.date == .year(year)) {
                        query.date = .year(year)
                    }
                }
                queryOption(copy.libraryDateCustom, isSelected: query.date.isCustom) {
                    isDateRangePresented = true
                }
            } label: {
                filterGroupLabel(copy.libraryDateLabel, value: dateValue)
            }

            if showsPlannedYearFilter {
                plannedYearMenu
            }

            // Reaching a filter's own All row costs two taps and has to be repeated per
            // filter, so the reset that undoes every content filter stays on the first
            // level, and only while there is something to undo.
            if filterCount > 0 {
                Section {
                    Button {
                        query = query.withoutContentFilters
                    } label: {
                        Label(copy.libraryQueryClearFilters, systemImage: "arrow.counterclockwise")
                    }
                }
            }
        } label: {
            utilityLabel(
                title: filterCount == 0
                    ? copy.libraryQueryFilterLabel
                    : copy.libraryQueryFilterActive(filterCount),
                systemImage: "line.3.horizontal.decrease.circle",
                isActive: filterCount > 0
            )
        }
        .accessibilityLabel(copy.libraryQueryFilterLabel)
        .accessibilityValue(
            showsPlannedYearFilter
                ? "\(genreValue), \(dateValue), \(plannedYearValue)"
                : "\(genreValue), \(dateValue)"
        )
    }

    /// A submenu row states the filter and what it is currently set to, so the reader
    /// does not have to open both to see where they are. Two `Text` views in a menu row
    /// are the platform's title-and-subtitle pair.
    private func filterGroupLabel(_ title: String, value: String) -> some View {
        VStack(alignment: .leading) {
            Text(title)
            Text(value)
        }
    }

    private func queryOption(
        _ title: String,
        isSelected: Bool,
        action: @escaping () -> Void
    ) -> some View {
        Button(action: action) {
            if isSelected {
                Label(title, systemImage: "checkmark")
            } else {
                Text(title)
            }
        }
        .accessibilityAddTraits(isSelected ? .isSelected : [])
    }

    private func utilityLabel(
        title: String,
        systemImage: String,
        isActive: Bool
    ) -> some View {
        HStack(alignment: .center, spacing: BookclubSpace.s1) {
            Image(systemName: systemImage)
                .bookclubIcon(BookclubIcon.md)
                .foregroundStyle(BookclubColor.onSurfaceVariant)

            Text(title)
                .bookclubText(.labelBold)
                .foregroundStyle(BookclubColor.onSurface)
                .frame(maxWidth: .infinity, alignment: .leading)

            Image(systemName: "chevron.down")
                .bookclubIcon(BookclubIcon.xs)
                .foregroundStyle(BookclubColor.onSurfaceVariant)
        }
        .padding(.horizontal, BookclubSpace.s2)
        .padding(.vertical, BookclubSpace.s1)
        .frame(maxWidth: .infinity, minHeight: BookclubSpace.tapTarget, alignment: .leading)
        .background(isActive ? BookclubColor.surfaceContainerHigh : BookclubColor.surfaceContainerLow)
        .overlay {
            RoundedRectangle(cornerRadius: BookclubRadius.sm, style: .continuous)
                .stroke(BookclubColor.outlineVariant, lineWidth: BookclubRadius.hairline)
        }
        .clipShape(RoundedRectangle(cornerRadius: BookclubRadius.sm, style: .continuous))
    }
}
