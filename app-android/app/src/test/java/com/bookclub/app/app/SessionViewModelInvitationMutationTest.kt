package com.bookclub.app.app

import com.bookclub.app.core.security.CredentialKey
import com.bookclub.app.core.security.InMemoryCredentialStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

class SessionViewModelInvitationMutationTest {
    @Test
    fun expiredIssueAndRevokeIntentsReconcileWithoutBusyStateOrRequest() {
        val intents = listOf(
            invitationIssueIntent("club-1"),
            invitationRevokeIntent("club-1", "invitation-1"),
        )

        intents.forEach { intent ->
            var now = 1_000L
            val credentials = InMemoryCredentialStore()
            val store = MutationIntentStore(
                idProvider = { "expired-mutation-id" },
                credentialStore = credentials,
                nowEpochMillis = { now },
            )
            store.setAccount("reader-1")
            store.idFor(intent)
            now += THREE_DAYS_MILLIS + 1

            var reconciliationRequested: MutationIntent? = null
            store.onExpired = { reconciliationRequested = it }
            var isAcceptingInvitation = false
            var isMutating = false
            var requestCount = 0

            val mutationId = beginInvitationMutation(
                mutationId = {
                    try {
                        store.idFor(intent)
                    } catch (_: MutationIntentExpiredException) {
                        null
                    }
                },
                setBusy = {
                    if (intent.operation == "invitation.accept") {
                        isAcceptingInvitation = true
                    } else {
                        isMutating = true
                    }
                },
            )
            if (mutationId != null) requestCount += 1

            assertNull("${intent.operation} must not start with an expired ID", mutationId)
            assertEquals(intent.operation, reconciliationRequested?.operation)
            assertEquals(intent.target, reconciliationRequested?.target)
            assertEquals(0, requestCount)
            assertFalse(isAcceptingInvitation)
            assertFalse(isMutating)
        }
    }

    @Test
    fun acceptIntentStaysMemoryOnlyAndUnavailableIdDoesNotSetBusyOrContinue() {
        val credentials = InMemoryCredentialStore()
        val intent = invitationAcceptIntent("a".repeat(32))
        val store = MutationIntentStore(
            idProvider = { "memory-only-id" },
            credentialStore = credentials,
        )
        store.setAccount("reader-1")
        assertEquals("memory-only-id", store.idFor(intent))
        assertNull(credentials.read(CredentialKey.PendingMutationJournal))
        assertFalse(store.isExpired(intent))

        var isAcceptingInvitation = false
        var requestCount = 0

        val mutationId = beginInvitationMutation(
            mutationId = { null },
            setBusy = { isAcceptingInvitation = true },
        )
        if (mutationId != null) requestCount += 1

        assertNull(mutationId)
        assertEquals(0, requestCount)
        assertFalse(isAcceptingInvitation)
    }

    private companion object {
        const val THREE_DAYS_MILLIS = 3L * 24 * 60 * 60 * 1_000
    }
}
