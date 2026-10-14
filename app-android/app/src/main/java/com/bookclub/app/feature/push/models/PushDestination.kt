package com.bookclub.app.feature.push.models

sealed interface PushDestination {
    data object Home : PushDestination
    data class Club(val clubId: String) : PushDestination
    data class ClubBook(val clubId: String, val clubBookId: String) : PushDestination
    data class UserBook(val userBookId: String) : PushDestination
}
