package com.bookclub.app.feature.account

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
import com.bookclub.app.core.legal.toAndroidUri
import com.bookclub.app.ui.theme.BookclubSpace

@Composable
internal fun LegalAccessLinks(
    configuration: LegalAccessConfiguration,
    copy: ProductCopy,
    language: ProductLanguage,
    introductoryText: String? = null,
    centered: Boolean = false,
    showsSupport: Boolean = false,
    showsTerms: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val privacyUri = configuration.privacyPolicyUri(language)?.toAndroidUri()
    val termsUri = configuration.termsUri(language)?.toAndroidUri()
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
                uri = privacyUri,
                copy = copy,
                language = language,
                onFeedback = { feedback = it },
                onOpen = { uri -> feedback = if (openExternalDestination(context, uri)) null else copy.text("legalLinkOpenFailed", language) },
                centered = centered,
            )
            if (showsTerms) {
                LegalLink(
                    title = copy.text("termsAndCommunityStandards", language),
                    uri = termsUri,
                    copy = copy,
                    language = language,
                    onFeedback = { feedback = it },
                    onOpen = { uri -> feedback = if (openExternalDestination(context, uri)) null else copy.text("legalLinkOpenFailed", language) },
                    centered = centered,
                )
            }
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
        feedback?.let {
            androidx.compose.material3.Text(
                text = it,
                style = com.bookclub.app.ui.theme.BookclubThemeValues.type.labelSmall,
                color = com.bookclub.app.ui.theme.BookclubThemeValues.colors.onSurfaceVariant,
            )
        }
    }
}
