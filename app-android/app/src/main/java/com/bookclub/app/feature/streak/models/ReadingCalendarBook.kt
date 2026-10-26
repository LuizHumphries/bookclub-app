package com.bookclub.app.feature.streak.models

import kotlinx.serialization.Serializable

@Serializable
data class ReadingCalendarBook(val bookId: String, val title: String, val coverUrl: String? = null)
