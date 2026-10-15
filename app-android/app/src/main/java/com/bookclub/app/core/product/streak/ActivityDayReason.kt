package com.bookclub.app.core.product.streak

import com.bookclub.app.core.product.PartialDate

/**
 * The API's verdict on whether a claimed past day became an activity day
 * (`activityDayReason` on the progress response). Unknown future values degrade to [Unknown],
 * whose copy claims nothing about the streak.
 */
enum class ActivityDayReason(val wire: String) {
    Counted("counted"),
    NoAdvancement("no_advancement"),
    PartialDate("partial_date"),
    OutsideWindow("outside_window"),
    NotAdjacent("not_adjacent"),
    Unknown("unknown");

    companion object {
        fun fromWire(value: String?): ActivityDayReason = entries.firstOrNull { it.wire == value } ?: Unknown
    }
}
