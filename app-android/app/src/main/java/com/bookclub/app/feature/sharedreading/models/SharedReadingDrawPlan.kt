package com.bookclub.app.feature.sharedreading.models

import androidx.compose.foundation.layout.size

internal data class SharedReadingDrawPlan(val bookIds: List<String>, val landingIndex: Int) {
    fun bookIdAt(index: Int): String = bookIds[Math.floorMod(index, bookIds.size)]
    val winnerId: String get() = bookIdAt(landingIndex)

    companion object {
        fun create(bookIds: List<String>, winnerId: String): SharedReadingDrawPlan? {
            val index = bookIds.indexOf(winnerId)
            if (index < 0) return null
            return SharedReadingDrawPlan(bookIds, if (bookIds.size == 1) 0 else bookIds.size * 4 + index)
        }
    }
}
