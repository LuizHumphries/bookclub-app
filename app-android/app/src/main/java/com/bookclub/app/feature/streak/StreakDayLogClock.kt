package com.bookclub.app.feature.streak

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * The reader's "today" at submission: the current instant read in the profile time zone
 * (`reading-stats.timeZone`), never earlier than the profile today seen at open. Falls back to
 * the device zone when the profile zone is missing or unknown.
 */
internal fun streakTodayAtSubmit(openToday: LocalDate, profileZone: ZoneId?, now: Instant): LocalDate =
    maxOf(openToday, now.atZone(profileZone ?: ZoneId.systemDefault()).toLocalDate())

internal fun streakProfileZone(id: String?): ZoneId? = id?.let { runCatching { ZoneId.of(it) }.getOrNull() }
