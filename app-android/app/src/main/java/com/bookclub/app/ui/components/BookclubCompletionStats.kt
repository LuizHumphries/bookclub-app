package com.bookclub.app.ui.components

data class BookclubCompletionStats(
    val pagesRead: Long,
    val durationDays: Int?,
    val dayStreak: Int? = null,
)
