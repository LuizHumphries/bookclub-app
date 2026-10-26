package com.bookclub.app.feature.clubs.detail.models

import com.bookclub.app.feature.clubs.models.ClubSummary

data class ClubSummaryFetch(val summaries: List<ClubSummary>, val snapshots: Map<String, ClubSnapshot>)
enum class ClubLateJoinPolicy(val rawValue: String) { WaitForNext("wait_for_next"), JoinCurrent("join_current") }
