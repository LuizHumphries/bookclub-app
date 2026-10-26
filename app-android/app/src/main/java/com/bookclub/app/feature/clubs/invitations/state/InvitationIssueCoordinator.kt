package com.bookclub.app.feature.clubs.invitations.state

import androidx.compose.runtime.*
import com.bookclub.app.core.network.ApiCallException
import com.bookclub.app.core.network.ApiFailure
import kotlinx.coroutines.CancellationException
import java.util.UUID

class InvitationIssueCoordinator {
    var isCreating by mutableStateOf(false); private set
    var clientMutationID: String? = null; private set
    val canDismiss get() = !isCreating
    fun reserve(): String? {
        if (isCreating) return null
        val id = clientMutationID ?: UUID.randomUUID().toString(); clientMutationID = id; isCreating = true; return id
    }
    suspend fun <Value> execute(operation: suspend (String) -> Value): Value {
        val mutationID = clientMutationID?.takeIf { isCreating } ?: throw CancellationException()
        try {
            val value = operation(mutationID); isCreating = false; clientMutationID = null; return value
        } catch (error: CancellationException) { isCreating = false; throw error }
        catch (error: ApiCallException) { isCreating = false; if (error.failure !is ApiFailure.Transport) clientMutationID = null; throw error }
        catch (error: Throwable) { isCreating = false; clientMutationID = null; throw error }
    }
}
