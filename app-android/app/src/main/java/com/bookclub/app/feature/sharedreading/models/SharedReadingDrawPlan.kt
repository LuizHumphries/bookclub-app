package com.bookclub.app.feature.sharedreading.models

import androidx.compose.foundation.layout.size

internal data class SharedReadingDrawPlan(val bookIDs: List<String>, val landingIndex: Int) {
    fun bookID(index: Int): String = bookIDs[Math.floorMod(index, bookIDs.size)]
    val winnerID: String get() = bookID(landingIndex)

    companion object {
        fun create(bookIDs: List<String>, winnerID: String): SharedReadingDrawPlan? {
            val index = bookIDs.indexOf(winnerID)
            if (index < 0) return null
            return SharedReadingDrawPlan(bookIDs, if (bookIDs.size == 1) 0 else bookIDs.size * 4 + index)
        }
    }
}
