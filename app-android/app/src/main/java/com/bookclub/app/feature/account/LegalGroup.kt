package com.bookclub.app.feature.account

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.legal.LegalAccessConfiguration
import com.bookclub.app.core.legal.toAndroidUri
import com.bookclub.app.ui.components.BookclubNotice
import com.bookclub.app.ui.theme.BookclubSpace

@Composable
internal fun LegalGroup(
    configuration: LegalAccessConfiguration,
    copy: ProductCopy,
    language: ProductLanguage,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val privacyUri = configuration.privacyPolicyUri(language)?.toAndroidUri()
    val termsUri = configuration.termsUri(language)?.toAndroidUri()
    var feedback by remember { mutableStateOf<String?>(null) }
    com.bookclub.app.ui.components.BookclubSettingsGroup(copy.text("accountSectionLegal", language)) {
        com.bookclub.app.ui.components.BookclubSettingsRow(
            title = copy.text("privacyPolicy", language),
            actionTone = true,
            onClick = { privacyUri?.let { uri ->
                feedback = if (openExternalDestination(context, uri)) null else copy.text("legalLinkOpenFailed", language)
            } ?: run { feedback = copy.text("legalLinkUnavailable", language) } },
        )
        com.bookclub.app.ui.components.BookclubDivider()
        com.bookclub.app.ui.components.BookclubSettingsRow(
            title = copy.text("termsAndCommunityStandards", language),
            actionTone = true,
            onClick = { termsUri?.let { uri ->
                feedback = if (openExternalDestination(context, uri)) null else copy.text("legalLinkOpenFailed", language)
            } ?: run { feedback = copy.text("legalLinkUnavailable", language) } },
        )
        com.bookclub.app.ui.components.BookclubDivider()
        com.bookclub.app.ui.components.BookclubSettingsRow(
            title = copy.text("support", language),
            actionTone = true,
            onClick = { configuration.supportUri?.let { uri ->
                feedback = if (openExternalDestination(context, uri)) null else copy.text("legalLinkOpenFailed", language)
            } ?: run { feedback = copy.text("supportUnavailable", language) } },
        )
        feedback?.let {
            BookclubNotice(it, isError = true, modifier = Modifier.padding(horizontal = BookclubSpace.cardPadding).padding(bottom = BookclubSpace.stackSm))
        }
    }
}
