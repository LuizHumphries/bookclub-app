package com.bookclub.app

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.IntentFilter
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.ViewModelProvider
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.bookclub.app.app.SessionViewModel
import com.bookclub.app.feature.push.services.AndroidNotificationPermissionRuntime
import com.bookclub.app.feature.age.ForegroundActivityHolder
import com.bookclub.app.feature.age.PlayAgeSignalsProvider
import com.bookclub.app.core.legal.LegalAccessConfiguration
import com.bookclub.app.core.settings.BookclubAppearance
import com.bookclub.app.app.BookclubApp
import com.bookclub.app.app.debug.FixtureDeviceTimeZone
import com.bookclub.app.ui.theme.BookclubTheme

class MainActivity : ComponentActivity() {
    private lateinit var sessionViewModel: SessionViewModel
    private val timeZoneChangeReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action == Intent.ACTION_TIMEZONE_CHANGED && ::sessionViewModel.isInitialized) {
                sessionViewModel.onDeviceTimeZoneChanged()
            }
        }
    }
    private var timeZoneReceiverRegistered = false
    private var unbindNotificationPermission: (() -> Unit)? = null

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<String>,
        grantResults: IntArray,
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == NotificationPermissionRequestCode && ::sessionViewModel.isInitialized) {
            // Permission acceptance/denial is the lifecycle boundary for the existing
            // account-scoped synchronizer. The first-launch prompt itself never grants
            // server consent.
            (sessionViewModel.pushSettingsModel.runtime as? AndroidNotificationPermissionRuntime)?.completeRequest(notificationsPermissionGranted())
            sessionViewModel.onAppResume(notificationsPermissionGranted())
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        FixtureDeviceTimeZone.applyLaunchOverride(intent)

        val dependencies = (application as BookclubApplication).dependencies
        sessionViewModel = ViewModelProvider(
            this,
            SessionViewModel.Factory(
                repository = dependencies.authRepository,
                productRepository = dependencies.productRepository,
                readingGoalService = dependencies.readingGoalService,
                entitlementService = dependencies.entitlementService,
                readingInsightsService = dependencies.readingInsightsService,
                libraryImportService = dependencies.libraryImportService,
                copy = dependencies.copy,
                preferences = dependencies.preferences,
                appIconManager = dependencies.appIconManager,
                mutationIntents = dependencies.mutationIntentStore,
                pushTokenSynchronizer = dependencies.pushTokenSynchronizer,
                ageSignalProvider = PlayAgeSignalsProvider(applicationContext),
                notificationRuntime = AndroidNotificationPermissionRuntime(applicationContext),
            ),
        )[SessionViewModel::class.java]
        unbindNotificationPermission = (sessionViewModel.pushSettingsModel.runtime as? AndroidNotificationPermissionRuntime)?.bindRequest {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), NotificationPermissionRequestCode)
        }
        dependencies.apiClient.onSessionInvalidated = { requestToken ->
            sessionViewModel.invalidateSession(requestToken)
        }
        dependencies.apiClient.onMutationSucceeded = sessionViewModel::onAuthenticatedMutationSucceeded
        sessionViewModel.handleIntent(intent)

        setContent {
            val state by sessionViewModel.state.collectAsState()
            // Stable for the activity's life: a fresh instance per state change would re-run every
            // composable that takes `actions` (the whole screen) on each streak page / refresh.
            val actions = remember { sessionViewModel.bookclubActions() }
            BookclubTheme(darkTheme = state.appearance == BookclubAppearance.Dark) {
                BookclubApp(
                    state = state,
                    copy = dependencies.copy,
                    legalAccess = LegalAccessConfiguration.fromBuildConfig,
                    actions = actions,
                    readingGoalStore = sessionViewModel.readingGoalStore,
                    entitlementStore = sessionViewModel.entitlementStore,
                    readingInsightsStore = sessionViewModel.readingInsightsStore,
                    libraryImportStore = sessionViewModel.libraryImportStore,
                                streakStore = sessionViewModel.streakStore,
            libraryStore = sessionViewModel.libraryStore,
            clubService = sessionViewModel.clubService,
            bookSearchService = sessionViewModel.bookSearchService,
            searchModel = sessionViewModel.searchModel,
            invitationCoordinator = sessionViewModel.invitationCoordinator,
            navigation = sessionViewModel.shellNavigation,
            bookCommunityServices = sessionViewModel.bookCommunityServices,
            accountModel = sessionViewModel.accountTabViewModel,
                    appSettings = sessionViewModel.appSettings,
                    authService = sessionViewModel.authService,
                    taskScope = sessionViewModel.taskScope,
                    routeStates = sessionViewModel.routeStates,
                    badgesStore = sessionViewModel.badgesStore,
                    pushSettingsModel = sessionViewModel.pushSettingsModel,
                    sessionIsMemoryOnly = sessionViewModel.authService.sessionIsMemoryOnly,
                    onSignOut = sessionViewModel::signOutAccount,
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        sessionViewModel.handleIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        if (::sessionViewModel.isInitialized) {
            val promptRequested = requestFirstLaunchNotificationPermission()
            if (!promptRequested) {
                sessionViewModel.onAppResume(notificationsPermissionGranted())
            }
        }
    }

    override fun onStart() {
        super.onStart()
        ForegroundActivityHolder.onStart(this)
        if (!timeZoneReceiverRegistered) {
            ContextCompat.registerReceiver(
                this,
                timeZoneChangeReceiver,
                IntentFilter(Intent.ACTION_TIMEZONE_CHANGED),
                ContextCompat.RECEIVER_NOT_EXPORTED,
            )
            timeZoneReceiverRegistered = true
        }
    }

    override fun onStop() {
        if (timeZoneReceiverRegistered) {
            unregisterReceiver(timeZoneChangeReceiver)
            timeZoneReceiverRegistered = false
        }
        ForegroundActivityHolder.onStop(this)
        super.onStop()
    }

    override fun onDestroy() {
        unbindNotificationPermission?.invoke()
        unbindNotificationPermission = null
        super.onDestroy()
    }

    private fun requestFirstLaunchNotificationPermission(): Boolean {
        return when (
            firstLaunchNotificationPermissionAction(
                apiLevel = Build.VERSION.SDK_INT,
                postNotificationsPermissionGranted = postNotificationsPermissionGranted(),
                promptAttempted = sessionViewModel.appSettings.notificationPermissionPromptV1Attempted,
                claimPrompt = sessionViewModel.appSettings::claimNotificationPermissionPromptV1,
                requestPermission = { requestPermissions(
                    arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                    NotificationPermissionRequestCode,
                ) },
            )
        ) {
            FirstLaunchNotificationPermissionAction.Requested -> true
            FirstLaunchNotificationPermissionAction.AlreadyCompleted,
            FirstLaunchNotificationPermissionAction.RecordedOnly,
            FirstLaunchNotificationPermissionAction.NotRecorded -> false
        }
    }

    private fun postNotificationsPermissionGranted(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    private fun notificationsPermissionGranted(): Boolean =
        notificationsPermissionGranted(
            apiLevel = Build.VERSION.SDK_INT,
            postNotificationsPermissionGranted =
                Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                    checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED,
            notificationsEnabled = NotificationManagerCompat.from(this).areNotificationsEnabled(),
        )

    private companion object {
        const val NotificationPermissionRequestCode = 1201
    }
}

/** Pure permission policy so API-level and channel-disabled cases can be unit-tested. */
internal fun notificationsPermissionGranted(
    apiLevel: Int,
    postNotificationsPermissionGranted: Boolean,
    notificationsEnabled: Boolean,
): Boolean = notificationsEnabled &&
    (apiLevel < Build.VERSION_CODES.TIRAMISU || postNotificationsPermissionGranted)

internal enum class FirstLaunchNotificationPermissionAction {
    AlreadyCompleted,
    RecordedOnly,
    Requested,
    NotRecorded,
}

/**
 * Pure first-launch policy. Recording happens before the callback that launches the
 * native dialog; API 26–32 deterministically record eligibility without requesting a
 * runtime permission that those releases do not expose.
 */
internal fun firstLaunchNotificationPermissionAction(
    apiLevel: Int,
    postNotificationsPermissionGranted: Boolean,
    promptAttempted: Boolean,
    claimPrompt: () -> Boolean,
    requestPermission: () -> Unit,
): FirstLaunchNotificationPermissionAction {
    if (promptAttempted) return FirstLaunchNotificationPermissionAction.AlreadyCompleted
    if (!claimPrompt()) return FirstLaunchNotificationPermissionAction.NotRecorded
    if (apiLevel < Build.VERSION_CODES.TIRAMISU || postNotificationsPermissionGranted) {
        return FirstLaunchNotificationPermissionAction.RecordedOnly
    }
    requestPermission()
    return FirstLaunchNotificationPermissionAction.Requested
}
