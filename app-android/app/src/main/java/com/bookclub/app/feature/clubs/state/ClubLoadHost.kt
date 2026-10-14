package com.bookclub.app.feature.clubs.state

import com.bookclub.app.feature.clubs.state.ClubsController
import com.bookclub.app.feature.clubs.state.ClubsHost

/** Club host plus the loader owned by [ClubsController], routed through the composition root. */
internal interface ClubLoadHost : ClubsHost {
    fun loadClub(clubId: String, force: Boolean = false)
}
