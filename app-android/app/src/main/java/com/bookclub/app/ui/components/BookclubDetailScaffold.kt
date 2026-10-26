package com.bookclub.app.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.bookclub.app.ui.theme.BookclubThemeValues

/** Maps SwiftUI inline navigation titles into the Android detail routes, whose shell has no top bar. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun BookclubDetailScaffold(
    title: String,
    backLabel: String,
    onBack: () -> Unit,
    content: @Composable () -> Unit,
) {
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = BookclubThemeValues.colors.surface,
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(title, style = BookclubThemeValues.type.labelBold) },
                navigationIcon = {
                    BookclubIconButton(
                        icon = Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = backLabel,
                        onClick = onBack,
                    )
                },
            )
        },
    ) { insets ->
        Box(Modifier.fillMaxSize().padding(insets).consumeWindowInsets(insets)) { content() }
    }
}
