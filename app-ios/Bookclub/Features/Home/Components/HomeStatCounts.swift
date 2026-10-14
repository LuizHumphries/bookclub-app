import SwiftUI

struct HomeStatCounts: Equatable {
    var onTheGo = 0
    var wantToRead = 0
    var finished = 0
    var pages = 0

    init(books: [LibraryBook]) {
        for book in books {
            if LibraryFilter.onTheGo.matches(book) { onTheGo += 1 }
            if LibraryFilter.finished.matches(book) { finished += 1 }
            if LibraryFilter.wantToRead.matches(book) { wantToRead += 1 }
            pages += max(0, book.currentPage)
        }
    }
}
