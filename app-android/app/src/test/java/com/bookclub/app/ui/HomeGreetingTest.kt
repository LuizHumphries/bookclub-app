package com.bookclub.app.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class HomeGreetingTest {
    @Test
    fun matchesIOSGreetingBoundaries() {
        assertEquals(3, homeGreetingVariant(0))
        assertEquals(3, homeGreetingVariant(4))
        assertEquals(1, homeGreetingVariant(5))
        assertEquals(1, homeGreetingVariant(11))
        assertEquals(2, homeGreetingVariant(12))
        assertEquals(2, homeGreetingVariant(17))
        assertEquals(3, homeGreetingVariant(18))
        assertEquals(3, homeGreetingVariant(23))
    }
}
