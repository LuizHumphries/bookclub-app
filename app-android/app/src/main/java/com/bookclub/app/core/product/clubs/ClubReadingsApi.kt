package com.bookclub.app.core.product.clubs

import com.bookclub.app.feature.badges.models.*

import com.bookclub.app.core.product.ProductRepository.Companion.mutationId
import com.bookclub.app.core.product.badges.*
import com.bookclub.app.core.product.catalog.*
import com.bookclub.app.core.product.reactions.*
import com.bookclub.app.core.product.safety.*
import com.bookclub.app.feature.clubs.services.contract.*
import com.bookclub.app.core.product.sharedreading.*
import com.bookclub.app.core.product.userbook.*

interface ClubReadingsApi {
    suspend fun listClubReadings(id: String): List<ClubReading>

    suspend fun createClubReading(
        clubId: String,
        clubBookId: String,
        selection: String,
        readingRecordId: String?,
        mutationId: String = mutationId(),
    ): ClubReading

    suspend fun selectPendingClubReading(
        clubId: String,
        readingId: String,
        selection: String,
        readingRecordId: String? = null,
        mutationId: String = mutationId(),
    ): ClubReading

    suspend fun activateClubReading(
        clubId: String,
        readingId: String,
        mutationId: String = mutationId(),
    ): ClubReading

    suspend fun withdrawClubReading(
        clubId: String,
        readingId: String,
        mutationId: String,
    ): ClubReading
}
