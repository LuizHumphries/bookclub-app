package com.bookclub.app.feature.age

import android.content.Context
import com.bookclub.app.core.auth.models.AccountAge
import com.google.android.play.agesignals.AgeSignalsManagerFactory
import com.google.android.play.agesignals.AgeSignalsRequest
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/**
 * What the store told us about the 18 boundary. `null` from a provider means "no signal":
 * the API is unavailable, the person declined, or the request failed. Nothing is posted.
 */
enum class AgeSignalResult(val raw: String) {
    Adult("adult"),
    Minor("minor"),
}

interface AgeSignalProviding {
    suspend fun requestAdultSignal(): AgeSignalResult?
}

/**
 * Reads Google's Play Age Signals, interpreting only the 18 boundary of the returned range.
 * Any failure (Play services missing, API unavailable, user not in a regulated region)
 * reports no signal and the app behaves as before.
 */
class PlayAgeSignalsProvider(context: Context) : AgeSignalProviding {
    private val appContext = context.applicationContext

    override suspend fun requestAdultSignal(): AgeSignalResult? = suspendCancellableCoroutine { continuation ->
        val task = runCatching {
            AgeSignalsManagerFactory.create(appContext).checkAgeSignals(AgeSignalsRequest.builder().build())
        }.getOrNull()
        if (task == null) {
            continuation.resume(null)
            return@suspendCancellableCoroutine
        }
        task.addOnSuccessListener { result ->
            if (continuation.isActive) continuation.resume(adultSignalFor(result.ageLower(), result.ageUpper()))
        }
        task.addOnFailureListener {
            if (continuation.isActive) continuation.resume(null)
        }
        task.addOnCanceledListener {
            if (continuation.isActive) continuation.resume(null)
        }
    }
}

/** Maps a store age range onto the 18 boundary; a range that straddles 18 is no signal. */
internal fun adultSignalFor(lower: Int?, upper: Int?): AgeSignalResult? = when {
    lower != null && lower >= ADULT_AGE -> AgeSignalResult.Adult
    upper != null && upper < ADULT_AGE -> AgeSignalResult.Minor
    else -> null
}

private const val ADULT_AGE = 18
internal const val PLAY_AGE_SIGNAL_SOURCE = "google_play_age_signals"

/**
 * Decides when to ask. Only a complete account whose age is self-declared adult gains anything
 * from the signal; it is asked at most once per account per process.
 */
class AgeSignalCoordinator(private val provider: AgeSignalProviding) {
    private val askedAccountIds = mutableSetOf<String>()

    fun shouldAsk(age: AccountAge?, accountId: String?): Boolean {
        if (age == null || accountId == null || accountId in askedAccountIds) return false
        return age.ageStatus == "complete" &&
            age.ageBand == "18_plus" &&
            age.ageAssurance == "self_declared"
    }

    /** Posts nothing unless the provider produced a signal. */
    suspend fun run(
        age: AccountAge?,
        accountId: String?,
        record: suspend (source: String, result: String) -> Unit,
    ) {
        if (!shouldAsk(age, accountId) || accountId == null) return
        askedAccountIds.add(accountId)
        val result = provider.requestAdultSignal() ?: return
        record(PLAY_AGE_SIGNAL_SOURCE, result.raw)
    }
}

/** Used when no provider is wired (tests, previews): never produces a signal. */
object NoAgeSignalProvider : AgeSignalProviding {
    override suspend fun requestAdultSignal(): AgeSignalResult? = null
}
