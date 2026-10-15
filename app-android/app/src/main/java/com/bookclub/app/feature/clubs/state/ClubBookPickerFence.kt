package com.bookclub.app.feature.clubs.state

import com.bookclub.app.app.*
import com.bookclub.app.core.product.changelog.*
import com.bookclub.app.core.product.clubs.*
import com.bookclub.app.core.product.library.*
import com.bookclub.app.core.product.reactions.*
import com.bookclub.app.core.product.safety.*
import com.bookclub.app.core.product.userbook.*

/** Fence for the one in-flight Club book picker mutation, shared by the add flows. */
internal class ClubBookPickerFence {
    internal var bookPickerMutationGeneration = 0L

    internal var bookPickerMutationIntent: MutationIntent? = null
}
