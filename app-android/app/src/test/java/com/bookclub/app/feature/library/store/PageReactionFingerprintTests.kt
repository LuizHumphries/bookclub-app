package com.bookclub.app.feature.library.store

import com.bookclub.app.core.product.reactions.PageReactionContentInput
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class PageReactionFingerprintTests {
    @Test
    fun canonicalContentKeepsRetryIdentityStableAndSeparatesEditedDrafts() {
        val first = PageReactionContentInput.Text("hello", emoji = "📚")
        val edited = PageReactionContentInput.Text("hello", emoji = "🔥")

        assertEquals(pageReactionFingerprint(first), pageReactionFingerprint(first))
        assertNotEquals(pageReactionFingerprint(first), pageReactionFingerprint(edited))
    }

    @Test
    fun textAndEmojiContentHaveDistinctRetryIdentities() {
        assertNotEquals(
            pageReactionFingerprint(PageReactionContentInput.Text("a|b", emoji = "c")),
            pageReactionFingerprint(PageReactionContentInput.Text("a", emoji = "b|c")),
        )
        assertNotEquals(
            pageReactionFingerprint(PageReactionContentInput.Text("📚")),
            pageReactionFingerprint(PageReactionContentInput.Emoji("📚")),
        )
    }
}
