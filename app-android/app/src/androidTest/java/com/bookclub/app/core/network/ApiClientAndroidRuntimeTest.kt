package com.bookclub.app.core.network

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ApiClientAndroidRuntimeTest {
    @Test
    fun initializesWithAndroidRegexEngine() {
        assertEquals(
            ApiClient::class.java,
            Class.forName("com.bookclub.app.core.network.ApiClient"),
        )
    }
}
