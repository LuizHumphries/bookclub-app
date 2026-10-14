package com.bookclub.app.feature.streak

internal enum class StreakDayLogMode { NewPage, PagesRead }

internal sealed interface StreakDayLogValidation {
    data object Empty : StreakDayLogValidation
    data object Invalid : StreakDayLogValidation
    data class NotHigher(val current: Int) : StreakDayLogValidation
    data class TooHigh(val total: Int) : StreakDayLogValidation
    data class Valid(val page: Int) : StreakDayLogValidation

    companion object {
        /**
         * The API takes an absolute page that must exceed the record's current page, and the page
         * cannot pass the total when it is known (`total <= 0` means unknown).
         */
        fun validate(input: String, mode: StreakDayLogMode, current: Int, total: Int): StreakDayLogValidation {
            val trimmed = input.trim()
            if (trimmed.isEmpty()) return Empty
            if (!trimmed.all { it in '0'..'9' }) return Invalid
            val number = trimmed.toIntOrNull()?.takeIf { it > 0 } ?: return Invalid // also caps at Int.MAX (< transport max 2^53-1)
            val target = if (mode == StreakDayLogMode.PagesRead) {
                // Int addition wraps silently; treat an overflowing sum as out of range.
                if (number > Int.MAX_VALUE - current) {
                    return if (total > 0) TooHigh(total) else Invalid
                }
                current + number
            } else {
                number
            }
            if (target <= current) return NotHigher(current)
            if (total > 0 && target > total) return TooHigh(total)
            return Valid(target)
        }
    }
}
