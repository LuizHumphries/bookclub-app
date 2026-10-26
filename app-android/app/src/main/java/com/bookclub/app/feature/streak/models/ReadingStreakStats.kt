package com.bookclub.app.feature.streak.models

import kotlinx.serialization.Serializable
import kotlinx.serialization.KSerializer
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder

@Serializable(with = ReadingStreakStatsSerializer::class)
data class ReadingStreakStats(val timeZone: String? = null, val asOfDate: String? = null,
    val currentStreak: Int, val longestStreak: Int = 0, val flameTier: FlameTier = FlameTier.None)

@Serializable
private data class ReadingStreakStatsWire(val timeZone: String? = null, val asOfDate: String? = null,
    val currentStreak: Int, val longestStreak: Int? = null, val flameTier: FlameTier? = null)

internal object ReadingStreakStatsSerializer : KSerializer<ReadingStreakStats> {
    override val descriptor = ReadingStreakStatsWire.serializer().descriptor
    override fun deserialize(decoder: Decoder): ReadingStreakStats {
        val value = decoder.decodeSerializableValue(ReadingStreakStatsWire.serializer())
        return ReadingStreakStats(value.timeZone, value.asOfDate, value.currentStreak, value.longestStreak ?: 0, value.flameTier ?: FlameTier.None)
    }
    override fun serialize(encoder: Encoder, value: ReadingStreakStats) = encoder.encodeSerializableValue(
        ReadingStreakStatsWire.serializer(), ReadingStreakStatsWire(value.timeZone, value.asOfDate, value.currentStreak, value.longestStreak, value.flameTier))
}
