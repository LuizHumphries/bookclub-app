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
import androidx.compose.material.icons.outlined.Groups
import com.bookclub.app.feature.clubs.members.components.ClubMembersList

@Composable
internal fun ClubMembersSection(memberships: List<APIClubMembership>, copy: BookclubCopy, isManageable: Boolean,
    canReport: (APIClubMembership) -> Boolean, onSelect: (APIClubMembership) -> Unit) {
    ClubDetailSection(copy.text("clubMembersTitle")) {
        if (memberships.isEmpty()) ClubDetailEmptyRow(Icons.Outlined.Groups, copy.text("clubNoMembers"))
        else ClubMembersList(memberships, copy, isManageable, canReport, onSelect)
    }
}
