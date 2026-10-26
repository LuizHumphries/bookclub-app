package com.bookclub.app.feature.streak.daylog

sealed interface StreakDayLogValidation {
    data object Empty : StreakDayLogValidation
    data object Invalid : StreakDayLogValidation
    data class NotHigher(val current: Long) : StreakDayLogValidation
    data class TooHigh(val total: Long) : StreakDayLogValidation
    data class Valid(override val page: Long) : StreakDayLogValidation
    val page: Long? get() = null

    companion object {
        private val decimalInteger = Regex("[+-]?[0-9]+")
        const val maxTransportPage = 9_007_199_254_740_991L
        fun validate(input: String, mode: StreakDayLogMode, current: Long, total: Long): StreakDayLogValidation {
            val trimmed = input.trim()
            if (trimmed.isEmpty()) return Empty
            if (!decimalInteger.matches(trimmed)) return Invalid
            val number = trimmed.toLongOrNull()?.takeIf { it > 0 && it <= maxTransportPage } ?: return Invalid
            val target = if (mode == StreakDayLogMode.PagesRead) {
                val sum = try { Math.addExact(current, number) } catch (_: ArithmeticException) {
                    return if (total > 0) TooHigh(total) else Invalid
                }
                if (sum > maxTransportPage) return if (total > 0) TooHigh(total) else Invalid
                sum
            } else number
            if (target <= current) return NotHigher(current)
            if (total > 0 && target > total) return TooHigh(total)
            return Valid(target)
        }
    }
}
