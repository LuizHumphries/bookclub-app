package com.bookclub.app.feature.userbook.models

import com.bookclub.app.core.product.catalog.CatalogBook
import com.bookclub.app.core.product.userbook.UserBookAnnotation
import kotlinx.serialization.Serializable

@Serializable
data class APIUserBook(
    val id: String,
    val origin: String = "personal",
    val rating: Double? = null,
    val plannedYear: Int? = null,
    val notes: List<String>? = null,
    val annotations: List<UserBookAnnotation>? = null,
    val createdAt: String = "",
    val updatedAt: String = "",
    val book: CatalogBook,
)
