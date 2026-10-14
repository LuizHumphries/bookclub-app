package com.bookclub.app.feature.push.models

/**
 * Opaque session identity supplied by the session owner. The callback must only answer whether
 * this generation is still current; it must never expose a bearer or other credential here.
 */
data class PushSessionBinding(
    val accountId: String,
    val generation: Long,
    val isCurrent: () -> Boolean,
)
