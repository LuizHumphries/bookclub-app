package com.bookclub.app.core.network

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Test

class OperationIdContractTest {
    @Test
    fun registryExactlyMirrorsTheVersionedOpenApiContract() {
        val contractText = requireNotNull(
            javaClass.classLoader?.getResourceAsStream("bookclub-api-v1.openapi.json")
        ).bufferedReader().use { it.readText() }
        val root = Json.parseToJsonElement(contractText).jsonObject
        val paths = root.getValue("paths").jsonObject
        val contractOperations = buildSet {
            paths.forEach { (path, pathValue) ->
                pathValue.jsonObject.forEach operationLoop@{ (method, operationValue) ->
                    if (method.uppercase() !in HttpMethod.entries.map(Enum<*>::name)) {
                        return@operationLoop
                    }
                    val operation = operationValue.jsonObject
                    val responses = operation.getValue("responses").jsonObject
                    val successes = responses.keys
                        .filter { it.length == 3 && it.startsWith('2') }
                        .map(String::toInt)
                        .toSet()
                    val empty = successes.all successLoop@{ status ->
                        val response = responses.getValue(status.toString()).jsonObject
                        val content = response["content"]?.jsonObject ?: return@successLoop true
                        content.values.all mediaLoop@{ media ->
                            val schema = media.jsonObject["schema"]?.jsonObject ?: return@mediaLoop true
                            schema.keys.all { it == "description" || it == "title" }
                        }
                    }
                    add(
                        ContractOperation(
                            wireName = operation.getValue("operationId").toString().trim('"'),
                            method = method.uppercase(),
                            path = path,
                            successStatuses = successes,
                            expectsEmptyBody = empty,
                        )
                    )
                }
            }
        }

        val androidOperations = OperationId.entries.mapTo(mutableSetOf()) { operation ->
            ContractOperation(
                wireName = operation.wireName,
                method = operation.method.name,
                path = operation.pathTemplate,
                successStatuses = operation.successStatuses,
                expectsEmptyBody = operation.expectsEmptyBody,
            )
        }
        assertEquals(contractOperations, androidOperations)
    }

    private data class ContractOperation(
        val wireName: String,
        val method: String,
        val path: String,
        val successStatuses: Set<Int>,
        val expectsEmptyBody: Boolean,
    )
}
