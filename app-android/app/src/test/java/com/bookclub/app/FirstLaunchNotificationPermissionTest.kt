package com.bookclub.app

import android.os.Build
import org.junit.Assert.assertEquals
import org.junit.Test

class FirstLaunchNotificationPermissionTest {
    @Test
    fun `fresh Android 13 launch records before requesting`() {
        val events = mutableListOf<String>()

        val action = firstLaunchNotificationPermissionAction(
            apiLevel = Build.VERSION_CODES.TIRAMISU,
            postNotificationsPermissionGranted = false,
            promptAttempted = false,
            claimPrompt = {
                events += "claim"
                true
            },
            requestPermission = { events += "request" },
        )

        assertEquals(FirstLaunchNotificationPermissionAction.Requested, action)
        assertEquals(listOf("claim", "request"), events)
    }

    @Test
    fun `already granted Android 13 permission records completion without requesting`() {
        var requestCount = 0

        val action = firstLaunchNotificationPermissionAction(
            apiLevel = Build.VERSION_CODES.TIRAMISU,
            postNotificationsPermissionGranted = true,
            promptAttempted = false,
            claimPrompt = { true },
            requestPermission = { requestCount += 1 },
        )

        assertEquals(FirstLaunchNotificationPermissionAction.RecordedOnly, action)
        assertEquals(0, requestCount)
    }

    @Test
    fun `denied Android 13 permission requests once and result does not change the gate`() {
        var requestCount = 0
        var simulatedResult: Boolean? = null

        val action = firstLaunchNotificationPermissionAction(
            apiLevel = Build.VERSION_CODES.TIRAMISU,
            postNotificationsPermissionGranted = false,
            promptAttempted = false,
            claimPrompt = { true },
            requestPermission = {
                requestCount += 1
                simulatedResult = false
            },
        )

        assertEquals(FirstLaunchNotificationPermissionAction.Requested, action)
        assertEquals(1, requestCount)
        assertEquals(false, simulatedResult)
    }

    @Test
    fun `accepted Android 13 permission still goes through one native request`() {
        var requestCount = 0
        var simulatedResult: Boolean? = null

        val action = firstLaunchNotificationPermissionAction(
            apiLevel = Build.VERSION_CODES.TIRAMISU,
            postNotificationsPermissionGranted = false,
            promptAttempted = false,
            claimPrompt = { true },
            requestPermission = {
                requestCount += 1
                simulatedResult = true
            },
        )

        assertEquals(FirstLaunchNotificationPermissionAction.Requested, action)
        assertEquals(1, requestCount)
        assertEquals(true, simulatedResult)
    }

    @Test
    fun `older Android records completion without a runtime dialog`() {
        var requestCount = 0

        val action = firstLaunchNotificationPermissionAction(
            apiLevel = Build.VERSION_CODES.S,
            postNotificationsPermissionGranted = false,
            promptAttempted = false,
            claimPrompt = { true },
            requestPermission = { requestCount += 1 },
        )

        assertEquals(FirstLaunchNotificationPermissionAction.RecordedOnly, action)
        assertEquals(0, requestCount)
    }

    @Test
    fun `relaunch or duplicate launch never requests after the attempted flag`() {
        var requestCount = 0
        val action = firstLaunchNotificationPermissionAction(
            apiLevel = Build.VERSION_CODES.TIRAMISU,
            postNotificationsPermissionGranted = false,
            promptAttempted = true,
            claimPrompt = {
                error("the persisted flag should prevent a second claim")
            },
            requestPermission = { requestCount += 1 },
        )

        assertEquals(FirstLaunchNotificationPermissionAction.AlreadyCompleted, action)
        assertEquals(0, requestCount)
    }
}
