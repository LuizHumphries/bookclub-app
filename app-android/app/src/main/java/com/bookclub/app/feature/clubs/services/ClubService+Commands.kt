package com.bookclub.app.feature.clubs.services

import kotlinx.coroutines.CancellationException

suspend fun <Value> ClubService.command(key: String, work: suspend () -> Value): Value {
    val now = System.nanoTime()
    if (key in inFlight || settled[key]?.let { now - it < ClubService.CommandCooldownNanos } == true) {
        throw CancellationException("Duplicate Club command")
    }
    val generation = sessionGeneration
    inFlight.add(key)
    try {
        val value = work()
        if (generation != sessionGeneration) throw CancellationException("Club session changed")
        settled[key] = System.nanoTime()
        onAcceptedMutation()
        return value
    } finally {
        if (generation == sessionGeneration) {
            inFlight.remove(key)
            val finished = System.nanoTime()
            settled.entries.removeAll { finished - it.value >= ClubService.CommandCooldownNanos }
        }
    }
}

internal suspend fun <Value> ClubService.acceptCommand(work: suspend () -> Value): Value {
    if (activeAccepts != 0) throw CancellationException("Invitation acceptance is already active")
    activeAccepts = 1
    maxConcurrentAccepts = maxOf(maxConcurrentAccepts, activeAccepts)
    try { return work() } finally { activeAccepts = 0 }
}
