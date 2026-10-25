package com.bookclub.app.core.avatar

import java.util.Locale
import org.junit.Test
import org.junit.Assert.assertEquals

class AvatarPresetTest {
    @Test
    fun keysAreAsciiRegardlessOfDefaultLocale() {
        val original = Locale.getDefault()
        try {
            Locale.setDefault(Locale.forLanguageTag("ar-EG"))
            val keys = (1..24).map { "book-${it.toString().padStart(2, '0')}" }
            assertEquals(keys, AvatarPreset.keys)
            assertEquals("book-01", AvatarPreset.keys.first())
            assertEquals("book-24", AvatarPreset.keys.last())
        } finally {
            Locale.setDefault(original)
        }
    }
}
