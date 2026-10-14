package com.bookclub.app.core.product.userbook

data class UserBookAnnotationAudience(
    val visibility: UserBookAnnotationVisibility,
    val clubBookIds: List<String> = emptyList(),
) {
    init {
        require(
            when (visibility) {
                UserBookAnnotationVisibility.AllClubs,
                UserBookAnnotationVisibility.Private -> clubBookIds.isEmpty()
                UserBookAnnotationVisibility.Club -> clubBookIds.isNotEmpty()
                UserBookAnnotationVisibility.Unknown -> false
            }
        ) { "Invalid annotation audience" }
    }

    val canonicalClubBookIds: List<String> get() = clubBookIds.distinct().sorted()
    val mutationKey: String get() = "${visibility.wireValue}:${canonicalClubBookIds.joinToString(",")}"

    companion object {
        val AllClubs = UserBookAnnotationAudience(UserBookAnnotationVisibility.AllClubs)
        val Private = UserBookAnnotationAudience(UserBookAnnotationVisibility.Private)
        fun selectedClubs(ids: List<String>): UserBookAnnotationAudience =
            UserBookAnnotationAudience(UserBookAnnotationVisibility.Club, ids.distinct().sorted())
    }
}
