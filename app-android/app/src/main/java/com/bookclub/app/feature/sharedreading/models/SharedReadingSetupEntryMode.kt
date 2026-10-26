package com.bookclub.app.feature.sharedreading.models

enum class SharedReadingSetupEntryMode(val rawValue: String) { Manual("manual"), Random("random"); val id get() = rawValue }
