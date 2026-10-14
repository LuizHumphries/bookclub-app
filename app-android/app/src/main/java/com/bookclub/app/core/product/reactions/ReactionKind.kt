package com.bookclub.app.core.product.reactions

/** The contract reaction vocabulary with an additive fallback for newer server values. */
sealed interface ReactionKind {
    val wireValue: String

    data object Excited : ReactionKind { override val wireValue = "excited" }
    data object Moved : ReactionKind { override val wireValue = "moved" }
    data object Surprised : ReactionKind { override val wireValue = "surprised" }
    data object Confused : ReactionKind { override val wireValue = "confused" }
    data object Sad : ReactionKind { override val wireValue = "sad" }
    data class Unknown(override val wireValue: String) : ReactionKind

    companion object {
        fun fromWire(value: String): ReactionKind = when (value) {
            "excited" -> Excited
            "moved" -> Moved
            "surprised" -> Surprised
            "confused" -> Confused
            "sad" -> Sad
            else -> Unknown(value)
        }
    }
}
