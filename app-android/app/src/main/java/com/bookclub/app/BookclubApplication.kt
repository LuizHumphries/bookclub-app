package com.bookclub.app

import android.app.Application
import com.bookclub.app.core.auth.AuthRepository
import com.bookclub.app.app.MutationIntentStore
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.network.ApiClient
import com.bookclub.app.feature.push.services.PushInstallationSynchronizer
import com.bookclub.app.core.product.ProductRepository
import com.bookclub.app.core.security.AndroidKeystoreCredentialStore
import com.bookclub.app.core.security.ResilientCredentialStore
import com.bookclub.app.core.settings.AppPreferences
import com.bookclub.app.core.settings.AppIconManager
import com.bookclub.app.feature.readinggoal.services.ReadingGoalFetching
import com.bookclub.app.feature.readinggoal.services.ReadingGoalService
import com.bookclub.app.core.entitlements.services.EntitlementFetching
import com.bookclub.app.core.entitlements.services.EntitlementService
import com.bookclub.app.feature.readinginsights.services.ReadingInsightsFetching
import com.bookclub.app.feature.readinginsights.services.ReadingInsightsService
import com.bookclub.app.feature.libraryimport.services.LibraryImportService
import com.bookclub.app.feature.libraryimport.services.LibraryImportServing
import okhttp3.OkHttpClient
import okhttp3.HttpUrl.Companion.toHttpUrl

data class BookclubDependencies(
    val apiClient: ApiClient,
    val authRepository: AuthRepository,
    val productRepository: ProductRepository,
    val readingGoalService: ReadingGoalFetching,
    val entitlementService: EntitlementFetching,
    val readingInsightsService: ReadingInsightsFetching,
    val libraryImportService: LibraryImportServing,
    val copy: ProductCopy,
    val pushTokenSynchronizer: PushInstallationSynchronizer,
    val preferences: AppPreferences,
    val appIconManager: AppIconManager,
    val mutationIntentStore: MutationIntentStore,
)

class BookclubApplication : Application() {
    lateinit var dependencies: BookclubDependencies
        private set

    override fun onCreate() {
        super.onCreate()

        val credentials = ResilientCredentialStore(AndroidKeystoreCredentialStore(this))
        val apiClient = ApiClient(
            baseUrl = BuildConfig.API_BASE_URL.toHttpUrl(),
            httpClient = OkHttpClient.Builder().build(),
            credentials = credentials,
        )
        dependencies = BookclubDependencies(
            apiClient = apiClient,
            authRepository = AuthRepository(apiClient, credentials),
            productRepository = ProductRepository(apiClient),
            readingGoalService = ReadingGoalService(apiClient),
            entitlementService = EntitlementService(apiClient),
            readingInsightsService = ReadingInsightsService(apiClient),
            libraryImportService = LibraryImportService(apiClient),
            copy = ProductCopy.load(this),
            pushTokenSynchronizer = PushInstallationSynchronizer(
                credentials = credentials,
                client = apiClient,
                installationIdProvider = com.bookclub.app.feature.push.services.FirebasePushInstallationIDProvider(this),
            ),
            preferences = AppPreferences(this),
            appIconManager = AppIconManager(this),
            mutationIntentStore = MutationIntentStore(credentialStore = credentials),
        )
    }
}
