package com.bookclub.app.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.legal.LegalAccessConfiguration
import com.bookclub.app.ui.components.BookclubInlineLink
import com.bookclub.app.ui.components.BookclubNotice
import com.bookclub.app.ui.theme.BookclubSpace

internal fun openExternalDestination(context: Context, uri: Uri): Boolean = try {
    val intent = Intent(Intent.ACTION_VIEW, uri)
    if (intent.resolveActivity(context.packageManager) == null) return false
    context.startActivity(intent)
    true
} catch (_: ActivityNotFoundException) {
    false
}

@Composable
internal fun LegalAccessLinks(
    configuration: LegalAccessConfiguration,
    copy: ProductCopy,
    language: ProductLanguage,
    introductoryText: String? = null,
    centered: Boolean = false,
    showsSupport: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var feedback by remember { mutableStateOf<String?>(null) }
    // Three legal actions do not fit beside one another at the phone widths used by the
    // landing screen. Keep each action at its intrinsic width instead of letting the last
    // link collapse to one character per line when Row is width constrained.
    val stackLinks = showsSupport || LocalDensity.current.fontScale >= 1.3f

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = if (centered) androidx.compose.ui.Alignment.CenterHorizontally else androidx.compose.ui.Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(BookclubSpace.tightGap),
    ) {
        introductoryText?.let {
            androidx.compose.material3.Text(
                text = it,
                style = com.bookclub.app.ui.theme.BookclubThemeValues.type.labelSmall,
                color = com.bookclub.app.ui.theme.BookclubThemeValues.colors.onSurfaceVariant,
                modifier = Modifier.padding(bottom = BookclubSpace.micro),
            )
        }
        val links: @Composable () -> Unit = {
            LegalLink(
                title = copy.text("privacyPolicy", language),
                uri = configuration.privacyPolicyUri,
                copy = copy,
                language = language,
                onFeedback = { feedback = it },
                onOpen = { uri -> feedback = if (openExternalDestination(context, uri)) null else copy.text("legalLinkOpenFailed", language) },
                centered = centered,
            )
            LegalLink(
                title = copy.text("termsAndCommunityStandards", language),
                uri = configuration.termsUri,
                copy = copy,
                language = language,
                onFeedback = { feedback = it },
                onOpen = { uri -> feedback = if (openExternalDestination(context, uri)) null else copy.text("legalLinkOpenFailed", language) },
                centered = centered,
            )
            if (showsSupport) {
                LegalLink(
                    title = copy.text("support", language),
                    uri = configuration.supportUri,
                    copy = copy,
                    language = language,
                    unavailableMessage = copy.text("supportUnavailable", language),
                    onFeedback = { feedback = it },
                    onOpen = { uri -> feedback = if (openExternalDestination(context, uri)) null else copy.text("legalLinkOpenFailed", language) },
                    centered = centered,
                )
            }
        }
        if (stackLinks) {
            Column(
                horizontalAlignment = if (centered) androidx.compose.ui.Alignment.CenterHorizontally else androidx.compose.ui.Alignment.Start,
                verticalArrangement = Arrangement.spacedBy(BookclubSpace.tightGap),
            ) { links() }
        } else {
            Row(
                horizontalArrangement = Arrangement.spacedBy(
                    BookclubSpace.relatedSiblings,
                    alignment = if (centered) androidx.compose.ui.Alignment.CenterHorizontally else androidx.compose.ui.Alignment.Start,
                ),
            ) { links() }
        }
        feedback?.let { BookclubNotice(it, isError = true) }
    }
}

@Composable
private fun LegalLink(
    title: String,
    uri: Uri?,
    copy: ProductCopy,
    language: ProductLanguage,
    unavailableMessage: String = copy.text("legalLinkUnavailable", language),
    onFeedback: (String) -> Unit,
    onOpen: (Uri) -> Unit,
    centered: Boolean,
) {
    BookclubInlineLink(
        label = title,
        textAlign = if (centered) androidx.compose.ui.text.style.TextAlign.Center else null,
    ) {
        if (uri == null) onFeedback(unavailableMessage) else onOpen(uri)
    }
}

@Composable
internal fun AccountLegalGroup(
    configuration: LegalAccessConfiguration,
    copy: ProductCopy,
    language: ProductLanguage,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var feedback by remember { mutableStateOf<String?>(null) }
    com.bookclub.app.ui.components.BookclubSettingsGroup(copy.text("accountSectionLegal", language)) {
        com.bookclub.app.ui.components.BookclubSettingsRow(
            title = copy.text("privacyPolicy", language),
            actionTone = true,
            onClick = { configuration.privacyPolicyUri?.let { uri ->
                feedback = if (openExternalDestination(context, uri)) null else copy.text("legalLinkOpenFailed", language)
            } ?: run { feedback = copy.text("legalLinkUnavailable", language) } },
        )
        com.bookclub.app.ui.components.BookclubDivider()
        com.bookclub.app.ui.components.BookclubSettingsRow(
            title = copy.text("termsAndCommunityStandards", language),
            actionTone = true,
            onClick = { configuration.termsUri?.let { uri ->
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
            BookclubNotice(it, isError = true, modifier = Modifier.padding(BookclubSpace.cardPadding))
        }
    }
}
