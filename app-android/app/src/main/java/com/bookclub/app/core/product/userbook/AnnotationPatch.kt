package com.bookclub.app.core.product.userbook

/** PATCH fields intentionally distinguish an unchanged value from an explicit null. */
sealed interface AnnotationPatch {
    data object Omit : AnnotationPatch
    data object Null : AnnotationPatch
    data class Value(val value: String) : AnnotationPatch
}
