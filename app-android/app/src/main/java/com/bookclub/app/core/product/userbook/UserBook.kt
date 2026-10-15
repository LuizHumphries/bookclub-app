package com.bookclub.app.core.product.userbook

import com.bookclub.app.core.product.catalog.CatalogBook
import kotlinx.serialization.Serializable

@Serializable
data class UserBook(
    val id: String,
    val origin: String = "personal",
    val rating: Double? = null,
    val notes: List<String>? = null,
    val annotations: List<UserBookAnnotation>? = null,
    val createdAt: String = "",
    val updatedAt: String = "",
    val book: CatalogBook,
)
