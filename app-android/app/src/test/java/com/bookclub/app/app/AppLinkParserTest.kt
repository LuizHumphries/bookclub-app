package com.bookclub.app.app

import com.bookclub.app.core.product.clubs.ClubInvitation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AppLinkParserTest {
    private val parser = AppLinkParser("https://bookclub-api-staging.vercel.app")
    private val invitation = "a".repeat(32)

    @Test
    fun acceptsEveryIosAuthGrammar() {
        assertEquals(
            DeepLinkDestination.VerifyEmail("mail-token"),
            parser.parse("bookclub://auth/verify-email?token=mail-token"),
        )
        assertEquals(
            DeepLinkDestination.PasswordReset("reset-token"),
            parser.parse("https://bookclub-api-staging.vercel.app/auth/password-reset?token=reset-token"),
        )
        assertEquals(
            DeepLinkDestination.VerifyEmail("mail-token"),
            parser.parse("https://bookclub-api-staging.vercel.app/verify-email?token=mail-token"),
        )
        assertEquals(
            DeepLinkDestination.ClubInvitation(invitation),
            parser.parse("bookclub://invite?token=$invitation"),
        )
    }

    @Test
    fun rejectsOriginsPortsFragmentsAndAmbiguousQueries() {
        assertNull(parser.parse("https://evil.example/verify-email?token=mail-token"))
        assertNull(parser.parse("https://bookclub-api-staging.vercel.app:444/verify-email?token=x"))
        assertNull(parser.parse("bookclub://auth/verify-email?token=x#fragment"))
        assertNull(parser.parse("bookclub://auth/verify-email?token=x&token=y"))
        assertNull(parser.parse("bookclub://invite?token=short"))
    }

    @Test
    fun rejectsMalformedAuthLinksBeforeNavigation() {
        assertNull(parser.parse("bookclub://auth/verify-email"))
        assertNull(parser.parse("bookclub://auth/verify-email?token="))
        assertNull(parser.parse("bookclub://auth/unknown?token=opaque"))
        assertNull(parser.parse("https://bookclub-api-staging.vercel.app/password-reset?token=one&token=two"))
    }

    @Test
    fun manualInvitationNormalizationUsesTheSamePolicy() {
        assertEquals(invitation, InvitationTokenPolicy.normalizeManualValue("  $invitation  "))
        assertNull(InvitationTokenPolicy.normalizeManualValue("contains a space".repeat(3)))
    }
}
