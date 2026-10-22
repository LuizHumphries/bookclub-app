package com.bookclub.app.feature.account

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.bookclub.app.app.AccountExportError
import com.bookclub.app.app.AccountUiState
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.core.auth.AuthUser
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.accountexport.AccountExportRequest
import com.bookclub.app.ui.components.BookclubDivider
import com.bookclub.app.ui.components.BookclubNotice
import com.bookclub.app.ui.components.BookclubNoticeLeading
import com.bookclub.app.ui.components.BookclubNoticeTone
import com.bookclub.app.ui.components.BookclubSettingsGroup
import com.bookclub.app.ui.components.BookclubSettingsRow
import com.bookclub.app.ui.theme.BookclubRadius
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues
import kotlinx.coroutines.delay
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

@Composable
internal fun AccountDataExportGroup(
    user: AuthUser,
    account: AccountUiState,
    copy: ProductCopy,
    language: ProductLanguage,
    actions: BookclubActions,
) {
    var chooseFormat by remember { mutableStateOf(false) }
    val request = account.accountExportRequest
    val deadline = request?.nextAllowedAt?.let { runCatching { Instant.parse(it) }.getOrNull() }
    val lifecycleOwner = LocalLifecycleOwner.current
    var cooldownClock by remember(user.id, request?.id, request?.nextAllowedAt) {
        mutableStateOf(Instant.now())
    }
    LaunchedEffect(lifecycleOwner, user.id, request?.id, request?.nextAllowedAt) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            cooldownClock = Instant.now()
            val nextAllowedAt = deadline ?: return@repeatOnLifecycle
            val remainingMillis = Duration.between(Instant.now(), nextAllowedAt).toMillis()
            if (remainingMillis > 0) delay(remainingMillis + 1)
            cooldownClock = Instant.now()
        }
    }
    val cooldown = deadline?.takeIf { it.isAfter(cooldownClock) }
    val busy = account.isLoadingAccountExport || account.isRequestingAccountExport || request?.status == "processing"
    val requiresStatusRefresh = account.accountExportNeedsStatusRefresh || request?.let {
        it.status == "processing" || it.status !in setOf("sent", "failed", "delivery_unknown")
    } == true
    val enabled = user.emailVerified == true && cooldown == null && !busy && !requiresStatusRefresh
    val note = if (user.emailVerified == true) {
        copy.text("accountExportDeliveryNote", language, parameters = mapOf("email" to user.email.orEmpty()))
    } else {
        copy.text("accountExportVerificationRequired", language)
    }

    BookclubSettingsGroup(copy.text("accountSectionData", language)) {
        BookclubSettingsRow(
            title = copy.text("accountExportRow", language),
            note = note,
            actionTone = enabled,
            showsChevron = enabled,
            enabled = enabled,
            onClick = if (enabled) ({ chooseFormat = true }) else null,
            modifier = Modifier.testTag("account.data-export.open"),
            trailing = if (busy) ({
                CircularProgressIndicator(
                    modifier = Modifier
                        .testTag("account.data-export.progress")
                        .semantics {
                            contentDescription = copy.text(
                                if (account.isLoadingAccountExport) "accountExportLoading" else "accountExportPending",
                                language,
                            )
                        },
                    strokeWidth = BookclubRadius.ghostBorder,
                    color = BookclubThemeValues.colors.primary,
                )
            }) else if (cooldown != null) ({
                Icon(
                    Icons.Outlined.Schedule,
                    contentDescription = null,
                    modifier = Modifier.testTag("account.data-export.cooldown").padding(BookclubSpace.micro),
                    tint = BookclubThemeValues.colors.onSurfaceVariant,
                )
            }) else null,
        )

        statusMessage(request, account, copy, language)?.let { (text, tone, leading) ->
            BookclubDivider()
            BookclubNotice(
                text = text,
                tone = tone,
                leading = leading,
                modifier = Modifier.testTag("account.data-export.status").padding(
                    horizontal = BookclubSpace.cardPadding,
                    vertical = BookclubSpace.stackSm,
                ),
            )
        }
        account.accountExportError?.let { error ->
            BookclubDivider()
            BookclubNotice(
                copy.text(
                    when (error) {
                        AccountExportError.StatusUnavailable -> "accountExportStatusUnavailable"
                        AccountExportError.RequestFailed -> "accountExportRequestFailed"
                    },
                    language,
                ),
                tone = BookclubNoticeTone.Error,
                modifier = Modifier.testTag("account.data-export.error").padding(
                    horizontal = BookclubSpace.cardPadding,
                    vertical = BookclubSpace.stackSm,
                ),
            )
        }
        if (requiresStatusRefresh) {
            BookclubDivider()
            TextButton(
                onClick = actions.refreshAccountExportStatus,
                enabled = !account.isLoadingAccountExport && !account.isRequestingAccountExport,
                modifier = Modifier.testTag("account.data-export.refresh"),
            ) {
                Text(copy.text("accountExportRefreshStatus", language))
            }
        }
    }

    if (chooseFormat) {
        AlertDialog(
            onDismissRequest = { chooseFormat = false },
            title = { Text(copy.text("accountExportChooseFormatTitle", language)) },
            text = { Text(copy.text("accountExportFormatMessage", language)) },
            confirmButton = {
                Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.micro)) {
                    TextButton(
                        onClick = { chooseFormat = false; actions.requestAccountExport("csv") },
                        modifier = Modifier.testTag("account.data-export.csv"),
                    ) { Text(copy.text("accountExportCSV", language)) }
                    TextButton(
                        onClick = { chooseFormat = false; actions.requestAccountExport("json") },
                        modifier = Modifier.testTag("account.data-export.json"),
                    ) { Text(copy.text("accountExportJSON", language)) }
                }
            },
            dismissButton = {
                TextButton(onClick = { chooseFormat = false }) {
                    Text(copy.text("cancelAction", language))
                }
            },
            modifier = Modifier.testTag("account.data-export.format-dialog"),
        )
    }
}

private data class ExportNotice(
    val text: String,
    val tone: BookclubNoticeTone,
    val leading: BookclubNoticeLeading = BookclubNoticeLeading.Automatic,
)

@Composable
private fun statusMessage(
    request: AccountExportRequest?,
    account: AccountUiState,
    copy: ProductCopy,
    language: ProductLanguage,
): ExportNotice? {
    if (account.isLoadingAccountExport && request == null) {
        return ExportNotice(
            copy.text("accountExportLoading", language),
            BookclubNoticeTone.Info,
            BookclubNoticeLeading.None,
        )
    }
    if (request == null) return null
    val base = when (request.status) {
        "processing" -> copy.text("accountExportPending", language)
        "sent" -> copy.text("accountExportSent", language)
        "failed" -> copy.text(
            when (request.failureCode) {
                "export_too_large" -> "accountExportTooLarge"
                "daily_capacity_reached" -> "accountExportDailyCapacityReached"
                else -> "accountExportFailed"
            },
            language,
        )
        "delivery_unknown" -> copy.text("accountExportDeliveryUnknown", language)
        else -> copy.text("accountExportStatusUnavailable", language)
    }
    val cooldown = request.nextAllowedAt.let { runCatching { Instant.parse(it) }.getOrNull() }
        ?.takeIf { it.isAfter(Instant.now()) }
    val message = if (cooldown == null) base else {
        val locale = if (language == ProductLanguage.PortugueseBR) Locale.forLanguageTag("pt-BR") else Locale.US
        val date = DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM)
            .withLocale(locale)
            .format(cooldown.atZone(ZoneId.systemDefault()))
        "${base}\n\n${copy.text("accountExportCooldownPrefix", language)}$date."
    }
    val tone = when (request.status) {
        "sent" -> BookclubNoticeTone.Success
        "failed" -> BookclubNoticeTone.Error
        else -> BookclubNoticeTone.Info
    }
    return ExportNotice(message, tone)
}
