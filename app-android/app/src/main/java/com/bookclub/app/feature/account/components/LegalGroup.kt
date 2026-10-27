package com.bookclub.app.feature.account.components

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.feature.account.openExternalDestination
import com.bookclub.app.core.legal.LegalAccessConfiguration
import com.bookclub.app.core.legal.toAndroidUri
import com.bookclub.app.ui.components.BookclubNotice
import com.bookclub.app.ui.theme.BookclubSpace

@Composable
internal fun LegalGroup(
    copy: BookclubCopy,
    legalAccess: LegalAccessConfiguration,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val privacyUri = legalAccess.privacyPolicyUri(copy.language)?.toAndroidUri()
    val termsUri = legalAccess.termsUri(copy.language)?.toAndroidUri()
    var feedback by remember { mutableStateOf<String?>(null) }
    com.bookclub.app.ui.components.BookclubSettingsGroup(copy.text("accountSectionLegal")) {
        com.bookclub.app.ui.components.BookclubSettingsRow(
            title = copy.text("privacyPolicy"),
            actionTone = true,
            onClick = { privacyUri?.let { uri ->
                feedback = if (openExternalDestination(context, uri)) null else copy.text("legalLinkOpenFailed")
            } ?: run { feedback = copy.text("legalLinkUnavailable") } },
        )
        com.bookclub.app.ui.components.BookclubDivider()
        com.bookclub.app.ui.components.BookclubSettingsRow(
            title = copy.text("termsAndCommunityStandards"),
            actionTone = true,
            onClick = { termsUri?.let { uri ->
                feedback = if (openExternalDestination(context, uri)) null else copy.text("legalLinkOpenFailed")
            } ?: run { feedback = copy.text("legalLinkUnavailable") } },
        )
        com.bookclub.app.ui.components.BookclubDivider()
        com.bookclub.app.ui.components.BookclubSettingsRow(
            title = copy.text("support"),
            actionTone = true,
            onClick = { legalAccess.supportUri?.let { uri ->
                feedback = if (openExternalDestination(context, uri)) null else copy.text("legalLinkOpenFailed")
            } ?: run { feedback = copy.text("supportUnavailable") } },
        )
        feedback?.let {
            BookclubNotice(it, isError = true, modifier = Modifier.padding(horizontal = BookclubSpace.cardPadding).padding(bottom = BookclubSpace.stackSm))
        }
    }
}
