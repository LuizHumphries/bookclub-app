package com.bookclub.app.core.product.reactions

/**
 * An explicit ClubBook destination is authoritative. Only the non-explicit reactions route may
 * use a reader-selected or loaded audience target to expose the Club scope.
 */
internal fun hasClubReactionsChoice(
    hasExplicitClubRoute: Boolean,
    validExplicitContext: Boolean,
    hasSelectedTarget: Boolean,
    validSelectedTarget: Boolean,
    hasLoadedTarget: Boolean,
): Boolean = if (hasExplicitClubRoute) {
    validExplicitContext
} else if (hasSelectedTarget) {
    validSelectedTarget
} else {
    hasLoadedTarget
}

/** A typed destination that can carry one or both independently valid scopes. */
data class ReactionsRoute(
    val userBookId: String? = null,
    val clubId: String? = null,
    val clubBookId: String? = null,
    val initialScope: ReactionsScope,
) {
    val hasPersonalScope: Boolean get() = !userBookId.isNullOrBlank()
    val hasClubScope: Boolean get() = !clubId.isNullOrBlank() && !clubBookId.isNullOrBlank()
    val isValid: Boolean get() = hasPersonalScope || hasClubScope
}
