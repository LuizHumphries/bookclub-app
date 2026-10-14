package com.bookclub.app.ui.components

data class BookclubCompletionStats(
    val pagesRead: Int,
    val durationDays: Int?,
    val dayStreak: Int? = null,
)
