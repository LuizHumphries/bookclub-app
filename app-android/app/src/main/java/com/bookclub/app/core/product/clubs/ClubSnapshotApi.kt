package com.bookclub.app.core.product.clubs

import com.bookclub.app.feature.badges.models.*

import com.bookclub.app.core.product.badges.*
import com.bookclub.app.core.product.catalog.*
import com.bookclub.app.core.product.reactions.*
import com.bookclub.app.core.product.sharedreading.*
import com.bookclub.app.core.product.userbook.*

interface ClubSnapshotApi {
    suspend fun getClubSnapshot(id: String): ClubSnapshot

    /**
     * Mirrors the iOS club-list fan-out: the list response remains useful even when one
     * of its supporting member/book/reading requests fails. Detail refreshes stay strict
     * through [getClubSnapshot].
     */
    suspend fun getClubSummarySnapshot(club: Club): ClubSnapshot
}
