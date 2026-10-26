package com.bookclub.app.feature.streak.models

import kotlinx.serialization.Serializable

@Serializable
data class ReadingCalendarResponse(val days: List<ReadingCalendarDay>)
