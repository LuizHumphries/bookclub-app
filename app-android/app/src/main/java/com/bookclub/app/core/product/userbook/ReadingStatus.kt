package com.bookclub.app.core.product.userbook

enum class ReadingStatus(val wireValue: String) {
    Reading("reading"),
    Paused("paused"),
    Completed("completed"),
    Abandoned("abandoned"),
    Unknown("unknown");

    companion object {
        fun fromWire(value: String): ReadingStatus = entries.firstOrNull { it.wireValue == value } ?: Unknown
    }
}
