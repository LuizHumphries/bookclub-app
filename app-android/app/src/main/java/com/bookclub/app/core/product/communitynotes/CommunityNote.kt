package com.bookclub.app.core.product.communitynotes

import kotlinx.serialization.Serializable

/** Anonymous by design: no author, avatar or club. `text` is null when the note is restricted. */
@Serializable
data class CommunityNote(
    val noteId: String,
    val text: String? = null,
    val restricted: Boolean = false,
    val createdAt: String = "",
    val updatedAt: String = "",
    /** `note` or `review`: they share one list, newest first, and the kind only drives a label. */
    val kind: String = "note",
)
