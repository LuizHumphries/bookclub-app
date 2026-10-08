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
            "http://[::1]:3000", "http://[2001:db8::1]", "http://[2a00:1450::1]", "http://[fd00::1]:3000", "http://[fc00::1]", "http://[fe80::1]", "http://[febf::1]",
            "http://100.64.0.1", "http://100.127.255.254",
        ).forEach { assertTrue(it, LocalNetworkPermissionInitializer.isLocalHost(it)) }
    }

    @Test
    fun publicHostsDoNot() {
        listOf(
            "https://bookclub-api-staging.vercel.app", "http://172.32.0.1", "http://8.8.8.8",
            "http://api.example.com", "http://100.128.0.1", "http://100.63.0.1", "not a url",
        ).forEach { assertFalse(it, LocalNetworkPermissionInitializer.isLocalHost(it)) }
    }

    @Test
    fun gateBlocksWhileAnotherPermissionDialogPausedTheActivity() {
        val gate = LocalNetworkRequestGate()
        gate.onResumed()
        gate.onPaused() // notification dialog took over before the settle delay elapsed
        assertFalse(gate.shouldRequest())
        gate.onResumed() // dialog dismissed
        assertTrue(gate.shouldRequest())
    }
}
