package com.bookclub.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.ViewModelProvider
import com.bookclub.app.app.SessionViewModel
import com.bookclub.app.core.settings.BookclubAppearance
import com.bookclub.app.ui.BookclubActions
import com.bookclub.app.ui.BookclubApp
import com.bookclub.app.ui.theme.BookclubTheme

class MainActivity : ComponentActivity() {
    private lateinit var sessionViewModel: SessionViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val dependencies = (application as BookclubApplication).dependencies
        sessionViewModel = ViewModelProvider(
            this,
            SessionViewModel.Factory(
                repository = dependencies.authRepository,
                copy = dependencies.copy,
                preferences = dependencies.preferences,
            ),
        )[SessionViewModel::class.java]
        sessionViewModel.handleIntent(intent)

        setContent {
            val state by sessionViewModel.state.collectAsState()
            BookclubTheme(darkTheme = state.appearance == BookclubAppearance.Dark) {
                BookclubApp(
                    state = state,
                    copy = dependencies.copy,
                    actions = BookclubActions(
                        navigate = sessionViewModel::navigate,
                        backToLanding = sessionViewModel::backToLanding,
                        updateName = sessionViewModel::updateName,
                        updateEmail = sessionViewModel::updateEmail,
                        updatePassword = sessionViewModel::updatePassword,
                        updateConfirmPassword = sessionViewModel::updateConfirmPassword,
                        togglePasswordVisibility = sessionViewModel::togglePasswordVisibility,
                        signIn = sessionViewModel::signIn,
                        createAccount = sessionViewModel::createAccount,
                        requestPasswordReset = sessionViewModel::requestPasswordReset,
                        resetPassword = sessionViewModel::resetPassword,
                        selectTab = sessionViewModel::selectTab,
                        signOut = sessionViewModel::signOut,
                        setLanguage = sessionViewModel::setLanguage,
                        setAppearance = sessionViewModel::setAppearance,
                    ),
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        sessionViewModel.handleIntent(intent)
    }
}
