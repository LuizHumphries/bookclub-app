package com.bookclub.app.core.product.safety

import com.bookclub.app.feature.badges.models.*

import com.bookclub.app.core.network.ApiClient
import com.bookclub.app.core.network.OperationId
import com.bookclub.app.core.network.executeDecoded
import com.bookclub.app.core.product.ProductRepository.Companion.mutationId
import com.bookclub.app.core.product.badges.*
import com.bookclub.app.core.product.catalog.*
import com.bookclub.app.core.product.clubs.*
import com.bookclub.app.core.product.communitynotes.*
import com.bookclub.app.core.product.reactions.*
import com.bookclub.app.core.product.sharedreading.*
import com.bookclub.app.core.product.streak.*
import com.bookclub.app.core.product.userbook.*
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

internal class SafetyRepository(
    private val client: ApiClient,
) : SafetyApi {
    override suspend fun submitSafetyReport(
        target: SafetyReportTarget,
        reason: SafetyReportReason,
        explanation: String?,
        mutationId: String,
    ): SafetyReportReceipt {
        require(target.clubId?.isNotBlank() != false)
        return client.executeDecoded(
            OperationId.CREATE_SAFETY_REPORT,
            jsonBody = buildJsonObject {
                put("target", buildJsonObject {
                    put("type", target.type)
                    target.clubId?.let { put("clubId", it) }
                    when (target) {
                        is SafetyReportTarget.CommunityNote -> {
                            put("bookId", target.bookId)
                            put("noteId", target.noteId)
                        }
                        is SafetyReportTarget.SharedNote -> {
                            put("clubBookId", target.clubBookId)
                            put("membershipId", target.membershipId)
                            put("annotationId", target.annotationId)
                        }
                        is SafetyReportTarget.PageReaction -> {
                            put("clubBookId", target.clubBookId)
                            put("membershipId", target.membershipId)
                            put("reactionId", target.reactionId)
                        }
                        is SafetyReportTarget.MemberProfile -> put("membershipId", target.membershipId)
                        is SafetyReportTarget.ClubDetails -> Unit
                    }
                })
                put("reason", reason.wireValue)
                explanation?.let { put("explanation", it) }
                put("clientMutationId", mutationId)
            }.toString(),
            requiredResponseFields = setOf("closedAt"),
        )
    }

    override suspend fun getSafetyReport(reportId: String): SafetyReportReceipt = client.executeDecoded(
        OperationId.GET_SAFETY_REPORT,
        pathParameters = mapOf("reportId" to reportId),
        requiredResponseFields = setOf("closedAt"),
    )
}
