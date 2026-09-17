package com.bookclub.app.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class ClubReactionsCardTest {
    @Test
    fun labelBecomesOpaqueForHighContrast() {
        assertEquals(0.96f, clubReactionLabelOpacity(increasedContrast = false))
        assertEquals(1f, clubReactionLabelOpacity(increasedContrast = true))
    }
}
