package com.bookclub.app.app.links

import com.bookclub.app.core.network.*
import com.bookclub.app.feature.clubs.models.*
import java.io.IOException
import kotlinx.coroutines.*
import kotlinx.coroutines.test.*
import org.junit.Assert.*
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AppLinkCoordinatorTests {
    @Test fun responseLostRetryRetainsOneIntentAndRejectsConcurrentConsumption() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val coordinator = AppLinkCoordinator()
        try {
            coordinator.stageInvitation("a".repeat(32))
            val intentID = requireNotNull(coordinator.pendingInvitationIntentID)
            val ids = mutableListOf<String>()
            var attempts = 0
            var accepted = 0
            val held = CompletableDeferred<Unit>()
            val accept: suspend (String, String) -> APIClub = { token, id ->
                assertEquals("a".repeat(32), token); ids += id
                if (++attempts == 1) { held.await(); throw ApiCallException(ApiFailure.Transport(IOException("response lost"))) }
                APIClub("club", "Readers", null, null, ClubState.Open)
            }
            assertTrue(coordinator.acceptCurrentInvitation(intentID, accept, {}, {}, { accepted++ }))
            runCurrent()
            assertFalse(coordinator.acceptCurrentInvitation(intentID, accept, {}, {}, { accepted++ }))
            assertFalse(coordinator.cancelInvitation())
            held.complete(Unit); runCurrent()
            assertTrue(coordinator.acceptanceState is InvitationAcceptanceState.Failed)
            assertTrue(coordinator.acceptCurrentInvitation(intentID, accept, {}, {}, { accepted++ }))
            runCurrent()
            assertEquals(2, ids.size); assertEquals(ids[0], ids[1])
            assertEquals(1, accepted); assertNull(coordinator.pendingInvitation)
        } finally { coordinator.scope.cancel(); Dispatchers.resetMain() }
    }

    @Test fun explicitSignOutRetiresAnAcceptedPrivateResultBeforePublication() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val coordinator = AppLinkCoordinator()
        try {
            coordinator.stageInvitation("a".repeat(32))
            val held = CompletableDeferred<APIClub>()
            var published = 0; var reloads = 0
            coordinator.acceptCurrentInvitation(requireNotNull(coordinator.pendingInvitationIntentID),
                accept = { _, _ -> held.await() }, reload = { reloads++ }, onRequiresAuthentication = {},
                onAccepted = { published++ }, upsertAcceptedClub = { published++ })
            runCurrent(); coordinator.explicitSignOut()
            held.complete(APIClub("club", "Readers", null, null, ClubState.Open)); runCurrent()
            assertEquals(0, published); assertEquals(0, reloads)
            assertNull(coordinator.pendingInvitation); assertFalse(coordinator.isAccepting)
        } finally { coordinator.scope.cancel(); Dispatchers.resetMain() }
    }
}
