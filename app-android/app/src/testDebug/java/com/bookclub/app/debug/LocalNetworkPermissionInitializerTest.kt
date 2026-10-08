package com.bookclub.app.debug

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalNetworkPermissionInitializerTest {
    @Test
    fun localAndPrivateHostsRequestPermission() {
        listOf(
            "http://10.0.2.2:3000", "http://localhost:3000", "http://127.0.0.1:3000",
            "http://192.168.1.20:3000", "http://172.20.0.5", "http://mac.local:3000",
        ).forEach { assertTrue(it, LocalNetworkPermissionInitializer.isLocalHost(it)) }
    }

    @Test
    fun publicHostsDoNot() {
        listOf(
            "https://bookclub-api-staging.vercel.app", "http://172.32.0.1", "http://8.8.8.8", "not a url",
        ).forEach { assertFalse(it, LocalNetworkPermissionInitializer.isLocalHost(it)) }
    }
}
