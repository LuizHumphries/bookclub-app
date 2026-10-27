package com.bookclub.app.feature.badges.models

internal fun List<BadgeDefinition>.groupedByFamily(): List<Pair<BadgeFamily, List<BadgeDefinition>>> {
    val groups = linkedMapOf<BadgeFamily, MutableList<BadgeDefinition>>()
    for (item in this) groups.getOrPut(item.family.canonicalized) { mutableListOf() }.add(item)
    return groups.entries.mapIndexed { index, entry -> index to (entry.key to entry.value.toList()) }
        .sortedWith(compareBy({ it.second.first.displayOrder }, { it.first })).map { it.second }
}

internal fun <Item> List<Item>.chunked(into: Int): List<List<Item>> =
    if (into <= 0) emptyList() else (indices step into).map { subList(it, minOf(size, it + into)) }
