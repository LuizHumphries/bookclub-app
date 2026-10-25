package com.bookclub.app.core.avatar

import androidx.annotation.DrawableRes
import com.bookclub.app.R

/**
 * The fixed set of preset avatars the API accepts (`avatarPreset`). `null` means initials on a
 * token colour derived from the owner's id. Keys are stable and map to `avatar_book_NN` drawables,
 * so the final art can be swapped without code changes. Mirrors iOS `AvatarPreset`.
 */
object AvatarPreset {
    val keys: List<String> = (1..24).map { "book-${it.toString().padStart(2, '0')}" }

    private val drawables: Map<String, Int> = mapOf(
        "book-01" to R.drawable.avatar_book_01, "book-02" to R.drawable.avatar_book_02,
        "book-03" to R.drawable.avatar_book_03, "book-04" to R.drawable.avatar_book_04,
        "book-05" to R.drawable.avatar_book_05, "book-06" to R.drawable.avatar_book_06,
        "book-07" to R.drawable.avatar_book_07, "book-08" to R.drawable.avatar_book_08,
        "book-09" to R.drawable.avatar_book_09, "book-10" to R.drawable.avatar_book_10,
        "book-11" to R.drawable.avatar_book_11, "book-12" to R.drawable.avatar_book_12,
        "book-13" to R.drawable.avatar_book_13, "book-14" to R.drawable.avatar_book_14,
        "book-15" to R.drawable.avatar_book_15, "book-16" to R.drawable.avatar_book_16,
        "book-17" to R.drawable.avatar_book_17, "book-18" to R.drawable.avatar_book_18,
        "book-19" to R.drawable.avatar_book_19, "book-20" to R.drawable.avatar_book_20,
        "book-21" to R.drawable.avatar_book_21, "book-22" to R.drawable.avatar_book_22,
        "book-23" to R.drawable.avatar_book_23, "book-24" to R.drawable.avatar_book_24,
    )

    fun isValid(key: String?): Boolean = key != null && key in drawables

    /** An unknown key (a newer server set) renders as initials instead of a missing image. */
    fun resolved(key: String?): String? = key?.takeIf(::isValid)

    @DrawableRes
    fun drawable(key: String?): Int? = key?.let(drawables::get)
}
