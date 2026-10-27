package com.bookclub.app.feature.library.store

import com.bookclub.app.core.product.reactions.PageReactionContentInput
import com.bookclub.app.core.product.reactions.toJsonElement
import java.security.MessageDigest

/** Matches iOS's LibraryStore fingerprint over the canonical PageReaction content JSON. */
internal fun pageReactionFingerprint(content: PageReactionContentInput?): String {
    if (content == null) return "none"
    return MessageDigest.getInstance("SHA-256")
        .digest(content.toJsonElement().toString().toByteArray(Charsets.UTF_8))
        .joinToString("") { byte -> "%02x".format(byte) }
}
