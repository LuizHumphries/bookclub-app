package com.bookclub.app.feature.clubs.books.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.bookclub.app.ui.LocalDismiss
import com.bookclub.app.ui.components.*
import com.bookclub.app.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ClubBooksDrawer(title: String, closeLabel: String, content: @Composable () -> Unit) {
    val dismiss = LocalDismiss.current
    Scaffold(topBar = { CenterAlignedTopAppBar(title = { Text(title, style = BookclubThemeValues.type.labelBold) },
        actions = { BookclubIconButton(Icons.Outlined.Close, closeLabel, dismiss) }) }) { insets ->
        Box(Modifier.padding(insets)) { BookclubPage(flow = BookclubPageFlow.Form, backdrop = PageBackdrop.None, topPadding = BookclubSpace.s2, bottomPadding = BookclubSpace.s3) { content() } }
    }
}
