package com.bookclub.app.app

import com.bookclub.app.core.product.clubs.Club
import com.bookclub.app.core.product.clubs.ClubBook
import com.bookclub.app.core.product.reactions.ReactionsRoute

/** Android inventory corresponding to AppTab/AppRoute plus every signed-out iOS destination. */
sealed interface AppRoute {
    data object Launch : AppRoute
    data object AccountLanding : AppRoute
    data object SignIn : AppRoute
    data object CreateAccount : AppRoute
    data object UnderAge : AppRoute
    data object PasswordResetRequest : AppRoute
    data object EmailVerificationInstructions : AppRoute
    data object VerificationRecovery : AppRoute
    data object EmailNotVerified : AppRoute
    data class VerifyEmail(val token: String) : AppRoute
    data class ResetPassword(val token: String) : AppRoute

    data object Home : AppRoute
    data object Library : AppRoute
    data object Clubs : AppRoute
    data object Search : AppRoute
    data object Account : AppRoute
    data class Badges(val selectedId: String? = null, val expanded: Boolean = false) : AppRoute
    data object ReadingGoal : AppRoute
    data object AdvancedStats : AppRoute
    data object Retrospectiva : AppRoute
    data object LibraryImport : AppRoute

    data class PersonalBook(val userBookId: String) : AppRoute
    data class Reactions(val route: com.bookclub.app.core.product.reactions.ReactionsRoute) : AppRoute
    data class SearchBookDetail(val searchBookId: String) : AppRoute
    data class BookDetails(val userBookId: String) : AppRoute
    data object CreateClub : AppRoute
    data class Club(val clubId: String) : AppRoute
    data class SharedReading(val clubId: String) : AppRoute
    data class ClubBook(val clubId: String, val clubBookId: String) : AppRoute
    data class ClubMembers(val clubId: String) : AppRoute
    data class ClubInvitations(val clubId: String) : AppRoute
    data class ClubOwnershipTransfer(val clubId: String) : AppRoute
    data class EnterClub(val invitationToken: String) : AppRoute
}

enum class AppTab {
    Home,
    Library,
    Clubs,
    Search,
    Account,
}
