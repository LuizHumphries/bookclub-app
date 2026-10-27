package com.bookclub.app.feature.account.components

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
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.feature.account.AccountExportRequest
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
    copy: BookclubCopy,
    email: String?,
    isEmailVerified: Boolean,
    request: AccountExportRequest?,
    isLoading: Boolean,
    isRequesting: Boolean,
    needsStatusRefresh: Boolean,
    errorMessage: String?,
    onRequest: (String) -> Unit,
    onRefreshStatus: () -> Unit,
) {
    var chooseFormat by remember { mutableStateOf(false) }
    val deadline = request?.nextAllowedAt?.let { runCatching { Instant.parse(it) }.getOrNull() }
    val lifecycleOwner = LocalLifecycleOwner.current
    var cooldownClock by remember(email, request?.id, request?.nextAllowedAt) {
        mutableStateOf(Instant.now())
    }
    LaunchedEffect(lifecycleOwner, email, request?.id, request?.nextAllowedAt) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            cooldownClock = Instant.now()
            val nextAllowedAt = deadline ?: return@repeatOnLifecycle
            val remainingMillis = Duration.between(Instant.now(), nextAllowedAt).toMillis()
            if (remainingMillis > 0) delay(remainingMillis + 1)
            cooldownClock = Instant.now()
        }
    }
    val cooldown = deadline?.takeIf { it.isAfter(cooldownClock) }
    val busy = isLoading || isRequesting || request?.status == "processing"
    val requiresStatusRefresh = needsStatusRefresh || request?.let {
        it.status == "processing" || it.status !in setOf("sent", "failed", "delivery_unknown")
    } == true
    val enabled = isEmailVerified && cooldown == null && !busy && !requiresStatusRefresh
    val note = if (isEmailVerified) {
        copy.text("accountExportDeliveryNote", parameters = mapOf("email" to email.orEmpty()))
    } else {
        copy.text("accountExportVerificationRequired")
    }

    BookclubSettingsGroup(copy.text("accountSectionData")) {
        BookclubSettingsRow(
            title = copy.text("accountExportRow"),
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
                                if (isLoading) "accountExportLoading" else "accountExportPending",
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

        statusMessage(request, isLoading, copy)?.let { (text, tone, leading) ->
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
        errorMessage?.let { error ->
            BookclubDivider()
            BookclubNotice(error, tone = BookclubNoticeTone.Error,
                modifier = Modifier.testTag("account.data-export.error").padding(
                    horizontal = BookclubSpace.cardPadding, vertical = BookclubSpace.stackSm))
        }
        if (requiresStatusRefresh) {
            BookclubDivider()
            TextButton(
                onClick = onRefreshStatus,
                enabled = !isLoading && !isRequesting,
                modifier = Modifier.testTag("account.data-export.refresh"),
            ) {
                Text(copy.text("accountExportRefreshStatus"))
            }
        }
    }

    if (chooseFormat) {
        com.bookclub.app.ui.NativeSheetPresentationEffect()
        AlertDialog(
            onDismissRequest = { chooseFormat = false },
            title = { Text(copy.text("accountExportChooseFormatTitle")) },
            text = { Text(copy.text("accountExportFormatMessage")) },
            confirmButton = {
                Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.micro)) {
                    TextButton(
                        onClick = { chooseFormat = false; onRequest("csv") },
                        modifier = Modifier.testTag("account.data-export.csv"),
                    ) { Text(copy.text("accountExportCSV")) }
                    TextButton(
                        onClick = { chooseFormat = false; onRequest("json") },
                        modifier = Modifier.testTag("account.data-export.json"),
                    ) { Text(copy.text("accountExportJSON")) }
                }
            },
            dismissButton = {
                TextButton(onClick = { chooseFormat = false }) {
                    Text(copy.text("cancelAction"))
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
    isLoading: Boolean,
    copy: BookclubCopy,
): ExportNotice? {
    if (isLoading && request == null) {
        return ExportNotice(
            copy.text("accountExportLoading"),
            BookclubNoticeTone.Info,
            BookclubNoticeLeading.None,
        )
    }
    if (request == null) return null
    val base = when (request.status) {
        "processing" -> copy.text("accountExportPending")
        "sent" -> copy.text("accountExportSent")
        "failed" -> copy.text(
            when (request.failureCode) {
                "export_too_large" -> "accountExportTooLarge"
                "daily_capacity_reached" -> "accountExportDailyCapacityReached"
                else -> "accountExportFailed"
            },
        )
        "delivery_unknown" -> copy.text("accountExportDeliveryUnknown")
        else -> copy.text("accountExportStatusUnavailable")
    }
    val cooldown = request.nextAllowedAt.let { runCatching { Instant.parse(it) }.getOrNull() }
        ?.takeIf { it.isAfter(Instant.now()) }
    val message = if (cooldown == null) base else {
        val locale = if (copy.language == ProductLanguage.PortugueseBR) Locale.forLanguageTag("pt-BR") else Locale.US
        val date = DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM)
            .withLocale(locale)
            .format(cooldown.atZone(ZoneId.systemDefault()))
        "${base}\n\n${copy.text("accountExportCooldownPrefix")}$date."
    }
    val tone = when (request.status) {
        "sent" -> BookclubNoticeTone.Success
        "failed" -> BookclubNoticeTone.Error
        else -> BookclubNoticeTone.Info
    }
    return ExportNotice(message, tone)
}
