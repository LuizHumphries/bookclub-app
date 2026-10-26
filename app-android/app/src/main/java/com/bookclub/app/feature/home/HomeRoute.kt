package com.bookclub.app.feature.home

import com.bookclub.app.feature.library.models.LibraryFilter

/** Routing contract for Home and Library; the app shell translates each route to navigation state. */
sealed interface HomeRoute {
    data object Search : HomeRoute
    data class Library(val filter: LibraryFilter) : HomeRoute
    data object CreateClub : HomeRoute
    data class Club(val clubID: String) : HomeRoute
}
