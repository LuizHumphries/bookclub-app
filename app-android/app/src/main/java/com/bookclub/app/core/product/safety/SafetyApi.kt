package com.bookclub.app.core.product.safety

import com.bookclub.app.feature.clubs.services.contract.*

import com.bookclub.app.core.product.ProductRepository.Companion.mutationId
import com.bookclub.app.core.product.reactions.*

interface SafetyApi {
    suspend fun submitSafetyReport(
        target: SafetyReportTarget,
        reason: SafetyReportReason,
        explanation: String? = null,
        mutationId: String,
    ): APISafetyReportReceipt

    suspend fun getSafetyReport(reportId: String): APISafetyReportReceipt
}
