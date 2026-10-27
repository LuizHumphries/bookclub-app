package com.bookclub.app.feature.clubs.detail.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.feature.clubs.detail.models.ClubDetailSurfaceCapabilities
import com.bookclub.app.ui.components.*
import com.bookclub.app.ui.theme.*

import com.bookclub.app.feature.clubs.models.ClubState

@Composable
internal fun ClubReadOnlyNotice(state: ClubState, copy: BookclubCopy) { BookclubNotice(copy.text(if (state == ClubState.Closed) "clubClosedNotice" else "clubUnknownStateNotice"), false) }
