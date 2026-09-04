package com.bookclub.app.core.settings

import org.junit.Assert.assertEquals
import org.junit.Test

class AppIconManagerTest {
    @Test
    fun `launcher aliases map to the six Nookling choices`() {
        assertEquals(BookclubAppIcon.NooklingA1, BookclubAppIcon.forAlias(null))
        assertEquals(BookclubAppIcon.NooklingA1, BookclubAppIcon.forAlias("IconA1"))
        assertEquals(BookclubAppIcon.NooklingA2, BookclubAppIcon.forAlias("IconA2"))
        assertEquals(BookclubAppIcon.NooklingA3, BookclubAppIcon.forAlias("IconA3"))
        assertEquals(BookclubAppIcon.NooklingA4, BookclubAppIcon.forAlias("IconA4"))
        assertEquals(BookclubAppIcon.NooklingA5, BookclubAppIcon.forAlias("IconA5"))
        assertEquals(BookclubAppIcon.NooklingA6, BookclubAppIcon.forAlias("IconA6"))
        assertEquals(BookclubAppIcon.NooklingA1, BookclubAppIcon.forAlias("Unknown"))
    }

    @Test
    fun `only A1 is enabled by default`() {
        assertEquals(
            listOf(BookclubAppIcon.NooklingA1),
            BookclubAppIcon.entries.filter(BookclubAppIcon::enabledByDefault),
        )
    }
}
