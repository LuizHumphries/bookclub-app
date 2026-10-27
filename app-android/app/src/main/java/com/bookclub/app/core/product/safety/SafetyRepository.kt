package com.bookclub.app.core.product.safety

import com.bookclub.app.core.network.ApiClient
import com.bookclub.app.feature.clubs.services.contract.APISafetyReportReceipt
import com.bookclub.app.feature.clubs.services.contract.ClubContractService
import com.bookclub.app.feature.clubs.services.contract.SafetyReportReason
import com.bookclub.app.feature.clubs.services.contract.SafetyReportTarget
import com.bookclub.app.feature.clubs.services.contract.safetyReport
import com.bookclub.app.feature.clubs.services.contract.submitSafetyReport

/** Existing transport facade delegates to the feature-owned contract and decoder. */
internal class SafetyRepository(client: ApiClient) : SafetyApi {
    private val service = ClubContractService(client)
    override suspend fun submitSafetyReport(target: SafetyReportTarget, reason: SafetyReportReason,
        explanation: String?, mutationId: String): APISafetyReportReceipt =
        service.submitSafetyReport(target, reason, explanation, mutationId)

    override suspend fun getSafetyReport(reportId: String): APISafetyReportReceipt = service.safetyReport(reportId)
}
