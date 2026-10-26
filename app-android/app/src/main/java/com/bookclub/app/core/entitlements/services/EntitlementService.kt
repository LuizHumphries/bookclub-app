package com.bookclub.app.core.entitlements.services

import com.bookclub.app.core.entitlements.models.EntitlementCapabilities
import com.bookclub.app.core.network.ApiClient
import com.bookclub.app.core.network.OperationId
import com.bookclub.app.core.network.executeDecoded

interface EntitlementFetching {
    suspend fun getCapabilities(): EntitlementCapabilities
}

/** GET /v1/entitlements; only the operation-bound API client owns transport. */
class EntitlementService(private val client: ApiClient) : EntitlementFetching {
    override suspend fun getCapabilities(): EntitlementCapabilities = client.executeDecoded(
        operation = OperationId.GET_ENTITLEMENT_CAPABILITIES,
    )
}
