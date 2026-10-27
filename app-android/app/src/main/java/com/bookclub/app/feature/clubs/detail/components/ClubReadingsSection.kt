package com.bookclub.app.feature.clubs.detail.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.feature.clubs.models.*
import com.bookclub.app.feature.clubs.detail.models.*
import com.bookclub.app.ui.components.*
import com.bookclub.app.ui.theme.*

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoStories

@Composable
internal fun ClubReadingsSection(readings: List<APIClubReading>, books: List<APIClubBook>, memberships: List<APIClubMembership>, copy: BookclubCopy) {
    ClubDetailSection(copy.text("clubReadingsTitle"), count = readings.size) {
        if (readings.isEmpty()) ClubDetailEmptyRow(Icons.Outlined.AutoStories, copy.text("clubNoReadings"))
        else {
            val booksByID = books.groupBy { it.id }.mapValues { it.value.first() }
            val membersByID = memberships.groupBy { it.id }.mapValues { it.value.first() }
            BookclubCard(contentPadding = BookclubSpace.zero, contentSpacing = BookclubSpace.zero) {
                readings.forEachIndexed { index, reading ->
                    val user = membersByID[reading.clubMembershipId]?.user
                    val memberName = if (user?.isRestricted == true) copy.text("clubMemberRestrictedFallback") else user?.name
                    ClubReadingRow(reading, booksByID[reading.clubBookId], memberName, copy)
                    if (index < readings.lastIndex) BookclubDivider()
                }
            }
        }
    }
}
