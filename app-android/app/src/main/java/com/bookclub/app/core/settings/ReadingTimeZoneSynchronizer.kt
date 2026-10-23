package com.bookclub.app.core.settings

import com.bookclub.app.core.product.ProductRepository
import java.time.ZoneId
import java.util.TimeZone
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex

/** Reports the account-wide reading timezone on first use and when this device changes zones. */
internal class ReadingTimeZoneSynchronizer(
    private val productRepository: ProductRepository,
    private val lastReportedTimeZone: (String) -> String?,
    private val saveReportedTimeZone: (String, String) -> Unit,
    private val currentTimeZone: () -> String = { TimeZone.getDefault().id },
    private val nowMillis: () -> Long = System::currentTimeMillis,
) {
    private data class Key(
        val accountID: String,
        val sessionGeneration: Long,
        val deviceTimeZone: String,
    )

    private data class Cached(
        val key: Key,
        val settings: EngagementSettings,
        val refreshedAtMillis: Long,
    )

    private val mutex = Mutex()
    private var cached: Cached? = null

    suspend fun synchronize(
        accountID: String,
        sessionGeneration: Long,
        forceRefresh: Boolean = false,
        isCurrent: () -> Boolean,
    ): EngagementSettings {
        mutex.lock()
        try {
            if (!isCurrent()) throw CancellationException("Reading timezone session changed")
            val deviceZone = currentTimeZone()
            // Offset-only device zones such as "GMT+05:30" have no IANA name the API accepts.
            // Keep the account's stored zone instead of blocking reading on them.
            val canReportDeviceZone = isValidIanaTimeZone(deviceZone)
            val key = Key(accountID, sessionGeneration, deviceZone)
            cached?.takeIf { it.key == key }?.let { value ->
                if (!forceRefresh || nowMillis() - value.refreshedAtMillis < RefreshDeduplicationMillis) {
                    ensureDeviceZoneCurrent(deviceZone)
                    return value.settings
                }
            }

            // A stale successful read cannot remain eligible while a refresh is in
            // progress. If the request fails, later activity preparation must retry it.
            cached = null
            val stored = productRepository.getEngagementSettings()
            if (!isCurrent()) throw CancellationException("Reading timezone session changed")
            ensureDeviceZoneCurrent(deviceZone)
            if (!isValidIanaTimeZone(stored.timeZone)) {
                throw IllegalStateException("API returned an invalid reading timezone")
            }

            val settings = if (
                canReportDeviceZone &&
                lastReportedTimeZone(accountID) != deviceZone &&
                stored.timeZone != deviceZone
            ) {
                if (!isCurrent()) throw CancellationException("Reading timezone session changed")
                productRepository.updateEngagementSettings(timeZone = deviceZone).also { updated ->
                    if (!isCurrent()) throw CancellationException("Reading timezone session changed")
                    ensureDeviceZoneCurrent(deviceZone)
                    if (!isValidIanaTimeZone(updated.timeZone)) {
                        throw IllegalStateException("API returned an invalid reading timezone")
                    }
                }
            } else {
                stored
            }

            if (!isCurrent()) throw CancellationException("Reading timezone session changed")
            ensureDeviceZoneCurrent(deviceZone)
            if (canReportDeviceZone) saveReportedTimeZone(accountID, deviceZone)
            cached = Cached(key, settings, nowMillis())
            return settings
        } finally {
            mutex.unlock()
        }
    }

    private fun isValidIanaTimeZone(identifier: String): Boolean =
        identifier == "UTC" || identifier in ZoneId.getAvailableZoneIds()

    private fun ensureDeviceZoneCurrent(deviceZone: String) {
        if (currentTimeZone() != deviceZone) throw DeviceReadingTimeZoneChangedException()
    }

    private companion object {
        const val RefreshDeduplicationMillis = 10_000L
    }
}

internal class DeviceReadingTimeZoneChangedException :
    IllegalStateException("The device timezone changed during synchronization; retry the reading action")
