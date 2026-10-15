package com.bookclub.app.core.product.userbook

import com.bookclub.app.core.product.clubs.Club

enum class UserBookAnnotationVisibility(val wireValue: String) {
    AllClubs("all_clubs"),
    Private("private"),
    Club("club"),
    Unknown("unknown"),
    ;

    val isSharableWithCommunity: Boolean get() = this == AllClubs || this == Club

    companion object {
        fun fromWire(value: String): UserBookAnnotationVisibility =
            entries.firstOrNull { it.wireValue == value } ?: Unknown
    }
}
