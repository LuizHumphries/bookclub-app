package com.bookclub.app.core.product.clubs

import kotlinx.serialization.Serializable

@Serializable
data class ClubUser(
    val id: String = "",
    val name: String? = null,
    val avatarPreset: String? = null,
    /** Restricted profiles remain visible in roster context but their content is withheld. */
    val isRestricted: Boolean = false,
) {
    /** The server's masked response retires any previously visible identity. */
    val visibleName: String? get() = name?.takeUnless { isRestricted }
    val visibleAvatarPreset: String? get() = avatarPreset?.takeUnless { isRestricted }
}
