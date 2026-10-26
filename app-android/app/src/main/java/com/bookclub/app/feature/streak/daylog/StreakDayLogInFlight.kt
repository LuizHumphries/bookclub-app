package com.bookclub.app.feature.streak.daylog

/** Kotlin synchronizes the actor's short admission/removal operations, never the suspended work. */
class StreakDayLogInFlight {
    private val ids = mutableSetOf<String>()
    class Busy : Exception()
    suspend fun <T> run(id: String, work: suspend () -> T): T {
        synchronized(ids) { if (!ids.add(id)) throw Busy() }
        try { return work() } finally { synchronized(ids) { ids.remove(id) } }
    }
}
