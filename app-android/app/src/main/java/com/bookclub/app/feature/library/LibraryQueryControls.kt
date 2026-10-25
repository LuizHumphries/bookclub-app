package com.bookclub.app.feature.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.DropdownMenu
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.copy.plannedYearFilterAll
import com.bookclub.app.core.copy.plannedYearFilterLabel
import com.bookclub.app.core.copy.plannedYearFilterNone
import com.bookclub.app.core.copy.plannedYearOption
import com.bookclub.app.core.product.library.LibraryCategoryOption
import com.bookclub.app.core.product.library.LibraryDateFilter
import com.bookclub.app.feature.library.models.LibraryBook
import com.bookclub.app.core.product.library.LibraryGenreFilter
import com.bookclub.app.feature.library.models.LibraryQuery
import com.bookclub.app.feature.library.models.LibraryPlannedYearFilter
import com.bookclub.app.core.product.library.LibrarySortOption
import com.bookclub.app.ui.theme.BookclubLayout
import com.bookclub.app.ui.theme.BookclubSpace

@Composable
internal fun LibraryQueryControls(
    query: LibraryQuery,
    onQueryChange: (LibraryQuery) -> Unit,
    categories: List<com.bookclub.app.core.product.library.LibraryCategoryOption>,
    years: List<Int>,
    plannedYears: List<Int>,
    copy: ProductCopy,
    language: ProductLanguage,
    isDateRangePickerPresented: Boolean,
    onDateRangePickerPresentedChange: (Boolean) -> Unit,
) {
    var openMenu by remember { mutableStateOf<LibraryQueryMenu?>(null) }
    var filterMenuPage by remember { mutableStateOf(LibraryFilterMenuPage.Root) }
    val filterCount = listOf(
        query.genre != com.bookclub.app.core.product.library.LibraryGenreFilter.All,
        query.date != com.bookclub.app.core.product.library.LibraryDateFilter.All,
        query.plannedYear != LibraryPlannedYearFilter.Any,
    ).count { it }
    val stackControls = LocalDensity.current.fontScale >= BookclubLayout.accessibilityStackFontScale
    val sortTitle = copy.text("librarySortLabel", language)
    val filterTitle = if (filterCount == 0) {
        copy.text("libraryQueryFilterLabel", language)
    } else {
        copy.text(
            "libraryQueryFilterActive",
            language,
            parameters = mapOf("count" to filterCount.toString()),
        )
    }
    val sortValue = librarySortValue(query, copy, language)
    val genreValue = libraryGenreValue(query, categories, copy, language)
    val dateValue = libraryDateValue(query, copy, language)
    val plannedYearValue = when (val selected = query.plannedYear) {
        LibraryPlannedYearFilter.Any -> copy.plannedYearFilterAll(language)
        LibraryPlannedYearFilter.None -> copy.plannedYearFilterNone(language)
        is LibraryPlannedYearFilter.Year -> copy.plannedYearOption(selected.year)
    }
    val showsPlannedYearFilter = plannedYears.isNotEmpty() || query.plannedYear != LibraryPlannedYearFilter.Any

    fun dismissMenu() {
        openMenu = null
        filterMenuPage = LibraryFilterMenuPage.Root
    }

    @Composable
    fun SortMenu() {
        DropdownMenu(
            expanded = openMenu == LibraryQueryMenu.Sort,
            onDismissRequest = ::dismissMenu,
        ) {
            LibraryQueryOptionItem(
                title = copy.text("librarySortLatestActivity", language),
                selected = query.sort == com.bookclub.app.core.product.library.LibrarySortOption.LatestActivity,
                selectedLabel = copy.text("selectedOption", language),
                onClick = {
                    onQueryChange(query.copy(sort = com.bookclub.app.core.product.library.LibrarySortOption.LatestActivity))
                    dismissMenu()
                },
            )
            LibraryQueryOptionItem(
                title = copy.text("librarySortDateAdded", language),
                selected = query.sort == com.bookclub.app.core.product.library.LibrarySortOption.DateAdded,
                selectedLabel = copy.text("selectedOption", language),
                onClick = {
                    onQueryChange(query.copy(sort = com.bookclub.app.core.product.library.LibrarySortOption.DateAdded))
                    dismissMenu()
                },
            )
            LibraryQueryOptionItem(
                title = copy.text("librarySortTitleAZ", language),
                selected = query.sort == com.bookclub.app.core.product.library.LibrarySortOption.TitleAz,
                selectedLabel = copy.text("selectedOption", language),
                onClick = {
                    onQueryChange(query.copy(sort = com.bookclub.app.core.product.library.LibrarySortOption.TitleAz))
                    dismissMenu()
                },
            )
            LibraryQueryOptionItem(
                title = copy.text("librarySortTitleZA", language),
                selected = query.sort == com.bookclub.app.core.product.library.LibrarySortOption.TitleZa,
                selectedLabel = copy.text("selectedOption", language),
                onClick = {
                    onQueryChange(query.copy(sort = com.bookclub.app.core.product.library.LibrarySortOption.TitleZa))
                    dismissMenu()
                },
            )
        }
    }

    @Composable
    fun FilterMenu() {
        DropdownMenu(
            expanded = openMenu == LibraryQueryMenu.Filter,
            onDismissRequest = ::dismissMenu,
        ) {
            when (filterMenuPage) {
                LibraryFilterMenuPage.Root -> {
                    LibraryFilterGroupItem(
                        title = copy.text("libraryGenreLabel", language),
                        value = genreValue,
                        icon = Icons.Outlined.AutoStories,
                        onClick = { filterMenuPage = LibraryFilterMenuPage.Genre },
                    )
                    LibraryFilterGroupItem(
                        title = copy.text("libraryDateLabel", language),
                        value = dateValue,
                        icon = Icons.Outlined.CalendarMonth,
                        onClick = { filterMenuPage = LibraryFilterMenuPage.Date },
                    )
                    if (showsPlannedYearFilter) LibraryFilterGroupItem(
                        title = copy.plannedYearFilterLabel(language),
                        value = plannedYearValue,
                        icon = Icons.Outlined.CalendarMonth,
                        onClick = { filterMenuPage = LibraryFilterMenuPage.PlannedYear },
                    )
                    LibraryClearFiltersItem(query, onQueryChange, copy, language, ::dismissMenu)
                }

                LibraryFilterMenuPage.Genre -> {
                    LibraryFilterMenuHeader(copy.text("libraryGenreLabel", language)) {
                        filterMenuPage = LibraryFilterMenuPage.Root
                    }
                    LibraryQueryOptionItem(
                        title = copy.text("libraryGenreAll", language),
                        selected = query.genre == com.bookclub.app.core.product.library.LibraryGenreFilter.All,
                        selectedLabel = copy.text("selectedOption", language),
                        onClick = {
                            onQueryChange(query.copy(genre = com.bookclub.app.core.product.library.LibraryGenreFilter.All))
                            dismissMenu()
                        },
                    )
                    LibraryQueryOptionItem(
                        title = copy.text("libraryGenreUnknown", language),
                        selected = query.genre == com.bookclub.app.core.product.library.LibraryGenreFilter.Unknown,
                        selectedLabel = copy.text("selectedOption", language),
                        onClick = {
                            onQueryChange(query.copy(genre = com.bookclub.app.core.product.library.LibraryGenreFilter.Unknown))
                            dismissMenu()
                        },
                    )
                    categories.forEach { category ->
                        LibraryQueryOptionItem(
                            title = category.label,
                            selected = query.genre == com.bookclub.app.core.product.library.LibraryGenreFilter.Category(category.key),
                            selectedLabel = copy.text("selectedOption", language),
                            onClick = {
                                onQueryChange(
                                    query.copy(
                                        genre = com.bookclub.app.core.product.library.LibraryGenreFilter.Category(category.key),
                                    ),
                                )
                                dismissMenu()
                            },
                        )
                    }
                }

                LibraryFilterMenuPage.Date -> {
                    LibraryFilterMenuHeader(copy.text("libraryDateLabel", language)) {
                        filterMenuPage = LibraryFilterMenuPage.Root
                    }
                    LibraryQueryOptionItem(
                        title = copy.text("libraryDateAll", language),
                        selected = query.date == com.bookclub.app.core.product.library.LibraryDateFilter.All,
                        selectedLabel = copy.text("selectedOption", language),
                        onClick = {
                            onQueryChange(query.copy(date = com.bookclub.app.core.product.library.LibraryDateFilter.All))
                            dismissMenu()
                        },
                    )
                    years.forEach { year ->
                        LibraryQueryOptionItem(
                            title = "${copy.text("libraryDateYear", language)} $year",
                            selected = query.date == com.bookclub.app.core.product.library.LibraryDateFilter.Year(year),
                            selectedLabel = copy.text("selectedOption", language),
                            onClick = {
                                onQueryChange(
                                    query.copy(date = com.bookclub.app.core.product.library.LibraryDateFilter.Year(year)),
                                )
                                dismissMenu()
                            },
                        )
                    }
                    LibraryQueryOptionItem(
                        title = copy.text("libraryDateCustom", language),
                        selected = query.date is com.bookclub.app.core.product.library.LibraryDateFilter.Custom,
                        selectedLabel = copy.text("selectedOption", language),
                        onClick = {
                            dismissMenu()
                            onDateRangePickerPresentedChange(true)
                        },
                    )
                }

                LibraryFilterMenuPage.PlannedYear -> {
                    LibraryFilterMenuHeader(copy.plannedYearFilterLabel(language)) {
                        filterMenuPage = LibraryFilterMenuPage.Root
                    }
                    LibraryQueryOptionItem(
                        title = copy.plannedYearFilterAll(language),
                        selected = query.plannedYear == LibraryPlannedYearFilter.Any,
                        selectedLabel = copy.text("selectedOption", language),
                        onClick = {
                            onQueryChange(query.copy(plannedYear = LibraryPlannedYearFilter.Any))
                            dismissMenu()
                        },
                    )
                    LibraryQueryOptionItem(
                        title = copy.plannedYearFilterNone(language),
                        selected = query.plannedYear == LibraryPlannedYearFilter.None,
                        selectedLabel = copy.text("selectedOption", language),
                        onClick = {
                            onQueryChange(query.copy(plannedYear = LibraryPlannedYearFilter.None))
                            dismissMenu()
                        },
                    )
                    plannedYears.forEach { year ->
                        LibraryQueryOptionItem(
                            title = copy.plannedYearOption(year),
                            selected = query.plannedYear == LibraryPlannedYearFilter.Year(year),
                            selectedLabel = copy.text("selectedOption", language),
                            onClick = {
                                onQueryChange(query.copy(plannedYear = LibraryPlannedYearFilter.Year(year)))
                                dismissMenu()
                            },
                        )
                    }
                }
            }
        }
    }

    if (stackControls) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1),
        ) {
            // Keep the popup anchor's measured geometry independent from its menu content. This
            // matters at accessibility font scales, where a collapsed DropdownMenu must not
            // collapse the utility surface around the label.
            Box(Modifier.fillMaxWidth().heightIn(min = BookclubSpace.minimumTouchTarget)) {
                LibraryUtilityControl(
                    title = sortTitle,
                    value = sortValue,
                    leadingIcon = Icons.Outlined.SwapVert,
                    isActive = query.sort != com.bookclub.app.core.product.library.LibrarySortOption.LatestActivity,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        filterMenuPage = LibraryFilterMenuPage.Root
                        openMenu = LibraryQueryMenu.Sort
                    },
                )
                if (openMenu == LibraryQueryMenu.Sort) SortMenu()
            }
            Box(Modifier.fillMaxWidth().heightIn(min = BookclubSpace.minimumTouchTarget)) {
                LibraryUtilityControl(
                    title = filterTitle,
                    value = if (showsPlannedYearFilter) "$genreValue, $dateValue, $plannedYearValue" else "$genreValue, $dateValue",
                    leadingIcon = Icons.Outlined.Tune,
                    isActive = filterCount > 0,
                    accessibilityTitle = copy.text("libraryQueryFilterLabel", language),
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        filterMenuPage = LibraryFilterMenuPage.Root
                        openMenu = LibraryQueryMenu.Filter
                    },
                )
                if (openMenu == LibraryQueryMenu.Filter) FilterMenu()
            }
        }
    } else {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(BookclubSpace.s1),
        ) {
            Box(Modifier.weight(1f).heightIn(min = BookclubSpace.minimumTouchTarget)) {
                LibraryUtilityControl(
                    title = sortTitle,
                    value = sortValue,
                    leadingIcon = Icons.Outlined.SwapVert,
                    isActive = query.sort != com.bookclub.app.core.product.library.LibrarySortOption.LatestActivity,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        filterMenuPage = LibraryFilterMenuPage.Root
                        openMenu = LibraryQueryMenu.Sort
                    },
                )
                if (openMenu == LibraryQueryMenu.Sort) SortMenu()
            }
            Box(Modifier.weight(1f).heightIn(min = BookclubSpace.minimumTouchTarget)) {
                LibraryUtilityControl(
                    title = filterTitle,
                    value = "$genreValue, $dateValue",
                    leadingIcon = Icons.Outlined.Tune,
                    isActive = filterCount > 0,
                    accessibilityTitle = copy.text("libraryQueryFilterLabel", language),
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        filterMenuPage = LibraryFilterMenuPage.Root
                        openMenu = LibraryQueryMenu.Filter
                    },
                )
                if (openMenu == LibraryQueryMenu.Filter) FilterMenu()
            }
        }
    }

    if (isDateRangePickerPresented) {
        LibraryDateRangeSheet(
            query = query,
            copy = copy,
            language = language,
            onDismiss = { onDateRangePickerPresentedChange(false) },
            onApply = {
                onQueryChange(query.copy(date = it))
                onDateRangePickerPresentedChange(false)
            },
        )
    }
}

/** Genres sort in the reader's language, since that is the order the list is read in. */
internal fun libraryCategoryOptions(
    entries: List<com.bookclub.app.feature.library.models.LibraryBook>,
    copy: ProductCopy,
    language: ProductLanguage,
): List<com.bookclub.app.core.product.library.LibraryCategoryOption> {
    val localizedLabel = { raw: String -> copy.libraryCategoryLabel(raw, language) }
    return entries
        .flatMap { it.categoryOptions(localizedLabel) }
        .groupBy(com.bookclub.app.core.product.library.LibraryCategoryOption::key)
        .mapNotNull { (key, values) -> values.minByOrNull(com.bookclub.app.core.product.library.LibraryCategoryOption::label)?.copy(key = key) }
        .sortedWith(
            compareBy<com.bookclub.app.core.product.library.LibraryCategoryOption>(
                { it.label.lowercase() },
                { it.key },
            ),
        )
}

private fun librarySortValue(query: LibraryQuery, copy: ProductCopy, language: ProductLanguage): String = when (query.sort) {
    com.bookclub.app.core.product.library.LibrarySortOption.LatestActivity -> copy.text("librarySortLatestActivity", language)
    com.bookclub.app.core.product.library.LibrarySortOption.DateAdded -> copy.text("librarySortDateAdded", language)
    com.bookclub.app.core.product.library.LibrarySortOption.TitleAz -> copy.text("librarySortTitleAZ", language)
    com.bookclub.app.core.product.library.LibrarySortOption.TitleZa -> copy.text("librarySortTitleZA", language)
}

private fun libraryGenreValue(
    query: LibraryQuery,
    categories: List<com.bookclub.app.core.product.library.LibraryCategoryOption>,
    copy: ProductCopy,
    language: ProductLanguage,
): String = when (val genre = query.genre) {
    com.bookclub.app.core.product.library.LibraryGenreFilter.All -> copy.text("libraryGenreAll", language)
    com.bookclub.app.core.product.library.LibraryGenreFilter.Unknown -> copy.text("libraryGenreUnknown", language)
    is com.bookclub.app.core.product.library.LibraryGenreFilter.Category -> categories.firstOrNull { it.key == genre.key }?.label
        ?: copy.text("libraryGenreAll", language)
}

private fun libraryDateValue(query: LibraryQuery, copy: ProductCopy, language: ProductLanguage): String = when (val date = query.date) {
    com.bookclub.app.core.product.library.LibraryDateFilter.All -> copy.text("libraryDateAll", language)
    is com.bookclub.app.core.product.library.LibraryDateFilter.Year -> "${copy.text("libraryDateYear", language)} ${date.year}"
    is com.bookclub.app.core.product.library.LibraryDateFilter.Custom -> copy.text("libraryDateCustom", language)
}
