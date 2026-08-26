package com.bookclub.app.app

import com.bookclub.app.core.network.ApiCallException
import com.bookclub.app.core.network.ApiFailure
import java.io.IOException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MutationIntentStoreTest {
    private var nextId = 0
    private val store = MutationIntentStore { "mutation-${++nextId}" }

    @Test
    fun responseLessRetryReusesTheSameMutationId() {
        val first = store.idFor("close:club-1")

        store.fail(
            "close:club-1",
            ApiCallException(ApiFailure.Transport(IOException("response lost"))),
        )

        assertEquals(first, store.idFor("close:club-1"))
    }

    @Test
    fun deterministicFailureStartsANewAttempt() {
        val first = store.idFor("close:club-1")

        store.fail(
            "close:club-1",
            ApiCallException(ApiFailure.UnexpectedStatus(409, null, "conflict")),
        )

        assertNotEquals(first, store.idFor("close:club-1"))
    }

    @Test
    fun successAndDismissalDiscardTheRetryContext() {
        store.idFor("leave:club-1")
        store.complete("leave:club-1")
        assertNull(store.pendingId("leave:club-1"))

        store.idFor("leave:club-2")
        store.abandon("leave:club-2")
        assertNull(store.pendingId("leave:club-2"))
    }
}
