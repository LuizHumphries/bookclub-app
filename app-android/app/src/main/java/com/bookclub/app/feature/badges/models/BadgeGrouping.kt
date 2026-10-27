package com.bookclub.app.feature.badges.models

val BadgeFamily.canonicalized: BadgeFamily get() = BadgeFamily.fromWire(wireValue)
val BadgeFamily.displayOrder: Int get() = when (this) {
    BadgeFamily.FirstEvents -> 0; BadgeFamily.Specials -> 1; BadgeFamily.LibraryMilestones -> 2
    BadgeFamily.ReadingMilestones -> 3; BadgeFamily.Duration -> 4; BadgeFamily.StreakMilestones -> 5; else -> 6
}
val BadgesResponse.groupedItems: List<Pair<BadgeFamily, List<BadgeDefinition>>> get() = items.groupedByFamily()
