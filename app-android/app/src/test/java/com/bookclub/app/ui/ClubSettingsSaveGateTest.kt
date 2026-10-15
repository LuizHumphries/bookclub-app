package com.bookclub.app.ui

import com.bookclub.app.feature.clubs.settings.isClubSettingsSaveEnabled
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ClubSettingsSaveGateTest {
    @Test
    fun unchangedRestrictedNameAllowsSaveIncludingEmptyUiValue() {
        assertTrue(
            isClubSettingsSaveEnabled(
                canSettings = true,
                isRestricted = true,
                nameWasEdited = false,
                name = "Masked name",
            )
        )
        assertTrue(
            isClubSettingsSaveEnabled(
                canSettings = true,
                isRestricted = true,
                nameWasEdited = false,
                name = "",
            )
        )
    }

    @Test
    fun editedBlankRestrictedNameDeniesSave() {
        assertFalse(
            isClubSettingsSaveEnabled(
                canSettings = true,
                isRestricted = true,
                nameWasEdited = true,
                name = "  ",
            )
        )
    }

    @Test
    fun nonblankEditedRestrictedNameAllowsSave() {
        assertTrue(
            isClubSettingsSaveEnabled(
                canSettings = true,
                isRestricted = true,
                nameWasEdited = true,
                name = "New name",
            )
        )
    }
}
