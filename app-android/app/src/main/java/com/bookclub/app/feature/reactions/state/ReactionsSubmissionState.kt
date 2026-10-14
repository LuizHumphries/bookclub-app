package com.bookclub.app.feature.reactions.state

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** Hoisted open/submit/observed-saving flags of one Reactions composer dialog. */
internal class ReactionsSubmissionState {
    var open by mutableStateOf(false)
    var submissionStarted by mutableStateOf(false)
    var observedSaving by mutableStateOf(false)
}
