package com.bookclub.app.feature.clubs.books.models

enum class ClubBookCollectionPresentation { Empty, Single, Deck;
    companion object { fun resolve(bookCount: Int): ClubBookCollectionPresentation = if (bookCount < 1) Empty else if (bookCount == 1) Single else Deck }
}
