package com.bookclub.app.app

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import com.bookclub.app.app.AppRoute
import com.bookclub.app.app.BookclubUiState
import com.bookclub.app.app.SessionState
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.feature.age.AgeConfirmationScreen
import com.bookclub.app.feature.age.AgeLoadFailedScreen
import com.bookclub.app.core.legal.LegalAccessConfiguration
import com.bookclub.app.feature.readinggoal.store.ReadingGoalStore
import com.bookclub.app.core.entitlements.store.EntitlementStore
import com.bookclub.app.feature.readinginsights.store.ReadingInsightsStore
import com.bookclub.app.feature.libraryimport.store.LibraryImportStore
import com.bookclub.app.ui.LocalProductCopy
import com.bookclub.app.ui.LocalProductLanguage

@Composable
internal fun BookclubApp(
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
    readingGoalStore: ReadingGoalStore,
    entitlementStore: EntitlementStore,
    readingInsightsStore: ReadingInsightsStore,
    libraryImportStore: LibraryImportStore,
    legalAccess: LegalAccessConfiguration = LegalAccessConfiguration.fromBuildConfig,
) {
    val isExternalAuthRoute = state.authRoute is AppRoute.VerifyEmail ||
        state.authRoute is AppRoute.ResetPassword
    CompositionLocalProvider(
        LocalProductCopy provides copy,
        LocalProductLanguage provides state.language,
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .semantics { testTagsAsResourceId = true },
        ) {
            when {
                isExternalAuthRoute -> SignedOutFlow(state, copy, actions, legalAccess)
                state.session is SessionState.Restoring -> LaunchScreen(state, copy)
                state.session is SessionState.Authenticated && state.age.age?.requiresBirthDate == true ->
                    AgeConfirmationScreen(state, copy, actions)
                state.session is SessionState.Authenticated && state.age.age == null ->
                    AgeLoadFailedScreen(state, copy, actions)
                state.session is SessionState.Authenticated -> SignedInApp(
                    state = state,
                    user = state.session.user,
                    copy = copy,
                    actions = actions,
                    readingGoalStore = readingGoalStore,
                    entitlementStore = entitlementStore,
                    readingInsightsStore = readingInsightsStore,
                    libraryImportStore = libraryImportStore,
                    legalAccess = legalAccess,
                )
                else -> SignedOutFlow(state, copy, actions, legalAccess)
            }
            state.product.mutationReconciliation?.let {
                AlertDialog(
                    onDismissRequest = actions.dismissMutationReconciliation,
                    title = { Text(copy.text("mutationReconciliationTitle", state.language)) },
                    text = { Text(copy.text("mutationReconciliationMessage", state.language)) },
                    confirmButton = {
                        TextButton(onClick = actions.reconcileExpiredMutation) {
                            Text(copy.text("mutationReconciliationAction", state.language))
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = actions.dismissMutationReconciliation) {
                            Text(copy.text("mutationReconciliationCancel", state.language))
                        }
                    }
                )
            }
        }
    }
}
