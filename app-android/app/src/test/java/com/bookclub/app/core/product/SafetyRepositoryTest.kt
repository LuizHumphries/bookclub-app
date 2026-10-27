package com.bookclub.app.core.product

import com.bookclub.app.core.network.ApiCallException
import com.bookclub.app.core.network.ApiFailure
import com.bookclub.app.core.product.clubs.*
import com.bookclub.app.feature.library.models.*
import com.bookclub.app.core.product.safety.*
import com.bookclub.app.feature.clubs.services.contract.*
import com.bookclub.app.core.product.sharedreading.*
import com.bookclub.app.core.product.userbook.*
import java.time.*
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.*
import mockwebserver3.*
import org.junit.Assert.*
import org.junit.Test

class SafetyRepositoryTest : ProductRepositoryTestBase() {
    @Test
    fun safetyReportReceiptRejectsOmittedNullableClosedAt(): Unit = runBlocking {
        server.enqueue(MockResponse.Builder().code(200).body(
            """{"reportId":"report-1","status":"open","submittedAt":"2026-01-01T00:00:00Z","expiresAt":"2026-01-31T00:00:00Z"}"""
        ).build())

        val error = assertThrows(ApiCallException::class.java) {
            runBlocking { repository.getSafetyReport("report-1") }
        }

        assertTrue(error.failure is ApiFailure.UnexpectedBody)
    }

    @Test
    fun safetyReportReceiptAcceptsExplicitNullClosedAt(): Unit = runBlocking {
        server.enqueue(MockResponse.Builder().code(200).body(
            """{"reportId":"report-1","status":"open","submittedAt":"2026-01-01T00:00:00Z","closedAt":null,"expiresAt":"2026-01-31T00:00:00Z"}"""
        ).build())

        val receipt = repository.getSafetyReport("report-1")

        assertEquals(null, receipt.closedAt)
        val request = server.takeRequest()
        assertEquals("GET", request.method)
        assertEquals("/v1/safety/reports/report-1", request.url.encodedPath)
    }

    @Test
    fun createSafetyReportRequiresExact201Status(): Unit = runBlocking {
        server.enqueue(MockResponse.Builder().code(200).body(safetyReportReceipt()).build())

        val error = assertThrows(ApiCallException::class.java) {
            runBlocking {
                repository.submitSafetyReport(
                    target = SafetyReportTarget.ClubDetails("club-1"),
                    reason = SafetyReportReason.Spam,
                    mutationId = "report-create-1",
                )
            }
        }

        assertTrue(error.failure is ApiFailure.UnexpectedStatus)
    }

    @Test
    fun createSafetyReportSendsEachTypedTargetPayload(): Unit = runBlocking {
        val targets = listOf(
            SafetyReportTarget.SharedNote("club-1", "book-1", "membership-1", "annotation-1") to
                setOf("type", "clubId", "clubBookId", "membershipId", "annotationId"),
            SafetyReportTarget.PageReaction("club-1", "book-2", "membership-2", "reaction-2") to
                setOf("type", "clubId", "clubBookId", "membershipId", "reactionId"),
            SafetyReportTarget.MemberProfile("club-2", "membership-3") to
                setOf("type", "clubId", "membershipId"),
            SafetyReportTarget.ClubDetails("club-3") to
                setOf("type", "clubId"),
        )

        targets.forEachIndexed { index, (target, expectedKeys) ->
            server.enqueue(MockResponse.Builder().code(201).body(safetyReportReceipt()).build())

            repository.submitSafetyReport(
                target = target,
                reason = SafetyReportReason.Other,
                explanation = "context",
                mutationId = "report-create-${index + 1}",
            )

            val request = server.takeRequest()
            assertEquals("POST", request.method)
            assertEquals("/v1/safety/reports", request.url.encodedPath)
            val body = Json.parseToJsonElement(requireNotNull(request.body).utf8()).jsonObject
            val targetBody = requireNotNull(body["target"]).jsonObject
            assertEquals(expectedKeys, targetBody.keys)
            assertEquals(target.type, targetBody["type"]?.toString()?.trim('"'))
            assertEquals(target.clubID, targetBody["clubId"]?.toString()?.trim('"'))
            when (target) {
                is SafetyReportTarget.SharedNote -> {
                    assertEquals("book-${index + 1}", targetBody["clubBookId"]?.toString()?.trim('"'))
                    assertEquals("membership-${index + 1}", targetBody["membershipId"]?.toString()?.trim('"'))
                    assertEquals("annotation-${index + 1}", targetBody["annotationId"]?.toString()?.trim('"'))
                }
                is SafetyReportTarget.PageReaction -> {
                    assertEquals("book-2", targetBody["clubBookId"]?.toString()?.trim('"'))
                    assertEquals("membership-2", targetBody["membershipId"]?.toString()?.trim('"'))
                    assertEquals("reaction-2", targetBody["reactionId"]?.toString()?.trim('"'))
                }
                is SafetyReportTarget.MemberProfile ->
                    assertEquals("membership-${index + 1}", targetBody["membershipId"]?.toString()?.trim('"'))
                is SafetyReportTarget.ClubDetails -> Unit
                is SafetyReportTarget.CommunityNote -> Unit
            }
            assertEquals("other", body["reason"]?.toString()?.trim('"'))
            assertEquals("context", body["explanation"]?.toString()?.trim('"'))
            assertEquals("report-create-${index + 1}", body["clientMutationId"]?.toString()?.trim('"'))
        }
    }
}
