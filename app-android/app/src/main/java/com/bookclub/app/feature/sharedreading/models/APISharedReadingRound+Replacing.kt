package com.bookclub.app.feature.sharedreading.models

import com.bookclub.app.feature.clubs.models.APIClubReading
import com.bookclub.app.feature.clubs.services.contract.APISharedReadingRound

internal fun APISharedReadingRound.replacing(reading: APIClubReading): APISharedReadingRound =
    copy(readings = readings.map { if (it.id == reading.id) reading else it })
