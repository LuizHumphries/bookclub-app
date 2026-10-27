package com.bookclub.app.feature.clubs.books.models

import com.bookclub.app.feature.clubs.models.APIClubReading
import com.bookclub.app.feature.userbook.models.ReadingStatus

data class ClubBookParticipationPresentation(val status: Status, val action: Action?) {
    enum class Status { Archived, PastRead, Unavailable, Pending, NotStarted, Reading, Paused, Read, Abandoned, Withdrawn, UnknownOutcome }
    enum class Action { Start, Resume }
    companion object {
        fun resolve(bookState: ClubBookState, activeReading: APIClubReading?, latestReading: APIClubReading?, personalStatus: ReadingStatus?): ClubBookParticipationPresentation {
            when (bookState.rawValue) { "archived" -> return ClubBookParticipationPresentation(Status.Archived, null); "past_read" -> return ClubBookParticipationPresentation(Status.PastRead, null); "available" -> Unit; else -> return ClubBookParticipationPresentation(Status.Unavailable, null) }
            if (activeReading != null) return ClubBookParticipationPresentation(if (personalStatus == ReadingStatus.paused) Status.Paused else Status.Reading, null)
            if (latestReading == null) return ClubBookParticipationPresentation(Status.NotStarted, Action.Start)
            val status = when (latestReading.outcome) {
                "read" -> Status.Read
                "abandoned", "not_read" -> Status.Abandoned
                "withdrawn" -> Status.Withdrawn
                null -> {
                    if (latestReading.lifecycle == "suspended") return ClubBookParticipationPresentation(Status.Paused, Action.Resume)
                    if (latestReading.lifecycle == "pending") return ClubBookParticipationPresentation(Status.Pending, null)
                    if (personalStatus == ReadingStatus.paused) Status.Paused else Status.Reading
                }
                else -> Status.UnknownOutcome
            }
            return ClubBookParticipationPresentation(status, null)
        }
    }
}
fun latestOpenClubReadingsByMembership(readings: List<APIClubReading>): Map<String, APIClubReading> {
    val latest = linkedMapOf<String, APIClubReading>()
    for (reading in readings) {
        if (reading.outcome != null || !reading.isLifecycleActive) continue
        val held = latest[reading.clubMembershipId]
        if (held == null || compareValuesBy(reading, held, { it.startedAt.orEmpty() }, { it.id }) > 0) latest[reading.clubMembershipId] = reading
    }
    return latest
}
