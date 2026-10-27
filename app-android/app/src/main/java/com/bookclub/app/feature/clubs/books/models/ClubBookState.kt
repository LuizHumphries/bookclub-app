package com.bookclub.app.feature.clubs.books.models

import com.bookclub.app.feature.clubs.models.APIClubBook

@kotlinx.serialization.Serializable
@JvmInline value class ClubBookState(val rawValue: String) {
    val isKnown get() = this == Available || this == Archived || this == PastRead
    companion object { val Available = ClubBookState("available"); val Archived = ClubBookState("archived"); val PastRead = ClubBookState("past_read") }
}
val APIClubBook.typedState: ClubBookState get() = ClubBookState(state)
val APIClubBook.clubBookState: ClubBookState get() = typedState
