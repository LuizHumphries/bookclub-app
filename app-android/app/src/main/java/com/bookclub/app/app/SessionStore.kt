package com.bookclub.app.app

import kotlinx.coroutines.CoroutineScope
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.changelog.ChangelogPresentationState
import com.bookclub.app.core.product.ProductRepository
import com.bookclub.app.core.settings.AppPreferences
import com.bookclub.app.core.settings.EngagementSettings
import com.bookclub.app.core.settings.ReadingTimeZoneSynchronizer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

/**
 * Shared state holder for the feature controllers extracted from [SessionViewModel].
 * Every controller reads and writes the same single [BookclubUiState] flow.
 */
internal class SessionStore(
    val mutableState: MutableStateFlow<BookclubUiState>,
    val scope: CoroutineScope,
    productRepository: ProductRepository,
    preferences: AppPreferences,
    readingTimeZoneSynchronizer: ReadingTimeZoneSynchronizer? = null,
) {
    /** Bumped on every sign-in or sign-out so stale async results can be discarded. */
    var sessionGeneration = 0L

    var changelogPresentationState = ChangelogPresentationState()

    private val readingTimeZoneSynchronizer = readingTimeZoneSynchronizer ?: ReadingTimeZoneSynchronizer(
        productRepository = productRepository,
        lastReportedTimeZone = preferences::lastReportedReadingTimeZone,
        saveReportedTimeZone = preferences::setLastReportedReadingTimeZone,
    )

    fun itLanguage(): ProductLanguage = mutableState.value.language

    suspend fun synchronizeReadingTimeZone(
        accountID: String,
        generation: Long,
        forceRefresh: Boolean = false,
    ): EngagementSettings = readingTimeZoneSynchronizer.synchronize(
        accountID = accountID,
        sessionGeneration = generation,
        forceRefresh = forceRefresh,
    ) {
        (mutableState.value.session as? SessionState.Authenticated)?.user?.id == accountID &&
            sessionGeneration == generation
    }

    fun updateAccountState(transform: (AccountUiState) -> AccountUiState) {
        mutableState.update { current ->
            current.copy(
                product = current.product.copy(account = transform(current.product.account))
            )
        }
    }
}
