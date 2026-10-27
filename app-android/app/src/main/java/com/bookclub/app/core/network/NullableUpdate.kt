package com.bookclub.app.core.network

/** Kotlin representation of Swift Optional<Optional<T>>: omitted, explicit null, or value. */
sealed interface NullableUpdate<out T> {
    data object Omit : NullableUpdate<Nothing>
    data class Value<T>(val value: T?) : NullableUpdate<T>
}
