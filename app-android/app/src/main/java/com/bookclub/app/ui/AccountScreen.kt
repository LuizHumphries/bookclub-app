package com.bookclub.app.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.Switch
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Verified
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.core.app.NotificationManagerCompat
import com.bookclub.app.R
import com.bookclub.app.app.BookclubUiState
import com.bookclub.app.app.ProductSheet
import com.bookclub.app.core.auth.AuthUser
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.legal.LegalAccessConfiguration
import com.bookclub.app.core.settings.BookclubAppearance
import com.bookclub.app.core.settings.BookclubAppIcon
import com.bookclub.app.ui.components.BookclubAppIconPicker
import com.bookclub.app.ui.components.BookclubAppIconPickerItem
import com.bookclub.app.ui.components.BookclubAvatar
import com.bookclub.app.ui.components.BookclubIdentityName
import com.bookclub.app.ui.components.BookclubStatusBadge
import com.bookclub.app.ui.components.BookclubStatusBadgeTone
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonVariant
import com.bookclub.app.ui.components.BookclubChip
import com.bookclub.app.ui.components.BookclubDivider
import com.bookclub.app.ui.components.BookclubField
import com.bookclub.app.ui.components.BookclubNotice
import com.bookclub.app.ui.components.BookclubPage
import com.bookclub.app.ui.components.BookclubSettingsGroup
import com.bookclub.app.ui.components.BookclubSettingsRow
import com.bookclub.app.ui.components.BookclubTextButton
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubIconSize
import com.bookclub.app.ui.theme.BookclubLayout
import com.bookclub.app.ui.theme.BookclubPageFlow
import com.bookclub.app.ui.theme.PageBackdrop
import com.bookclub.app.ui.theme.BookclubRadius
import com.bookclub.app.ui.theme.BookclubThemeValues
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun AccountScreen(
    state: BookclubUiState,
    user: AuthUser,
    copy: ProductCopy,
    actions: BookclubActions,
    legalAccess: LegalAccessConfiguration = LegalAccessConfiguration.fromBuildConfig,
) {
    val language = state.language
    val account = state.product.account
    val stackIdentity = LocalDensity.current.fontScale >= BookclubLayout.accessibilityStackFontScale
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                val bytes = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                }
                bytes?.let(actions.selectProfileImage)
            }
        }
    }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        actions.enableNotifications(granted && NotificationManagerCompat.from(context).areNotificationsEnabled())
    }

    BookclubPage(flow = BookclubPageFlow.Page, backdrop = PageBackdrop.Literary) {
        if (stackIdentity) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(BookclubSpace.relatedSiblings),
            ) {
                BookclubAvatar(
                    name = user.displayName,
                    localPath = account.localImagePath,
                    remoteReference = user.image,
                )
                AccountIdentity(user, copy, language)
            }
        } else Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(BookclubSpace.gutter),
            verticalAlignment = Alignment.Top,
        ) {
            BookclubAvatar(
                name = user.displayName,
                localPath = account.localImagePath,
                remoteReference = user.image,
            )
            AccountIdentity(user, copy, language, Modifier.weight(1f))
        }

        if (account.sessionIsMemoryOnly) {
            BookclubNotice(copy.text("sessionNotPersisted", language), isError = true)
        }
        account.message?.let { BookclubNotice(it, account.messageIsError) }

        BookclubSettingsGroup(copy.text("accountSectionProfile", language)) {
            BookclubSettingsRow(
                title = copy.text("photoLabel", language),
                note = account.profileError,
                trailing = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (!user.image.isNullOrBlank() || account.localImagePath != null) {
                            BookclubTextButton(
                                label = copy.text("photoRemove", language),
                                onClick = actions.removeProfileImage,
                                enabled = !account.isUpdatingProfile,
                            )
                        }
                        BookclubTextButton(
                            label = copy.text(
                                if (!user.image.isNullOrBlank() || account.localImagePath != null) {
                                    "photoChange"
                                } else {
                                    "photoAdd"
                                },
                                language,
                            ),
                            onClick = {
                                picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            enabled = !account.isUpdatingProfile,
                            isLoading = account.isUpdatingProfile,
                        )
                    }
                },
            )
            BookclubDivider()
            BookclubSettingsRow(
                title = copy.text("accountNameRow", language),
                value = user.displayName,
                onClick = actions.startNameEdit,
                showsChevron = true,
            )
            BookclubDivider()
            BookclubSettingsRow(
                title = copy.text("accountEmailRow", language),
                value = user.email.orEmpty(),
            )
            if (user.emailVerified != true) {
                BookclubDivider()
                BookclubSettingsRow(
                    title = copy.text("verifyEmailRow", language),
                    note = account.verificationMessage,
                    actionTone = true,
                    enabled = !account.isSendingVerification,
                    onClick = actions.sendVerificationEmail,
                    trailing = if (account.isSendingVerification) {
                        { Text(copy.text("sendingValue", language), color = BookclubThemeValues.colors.onSurfaceVariant) }
                    } else null,
                    modifier = Modifier.testTag("account.verify-email.submit"),
                )
            }
            BookclubDivider()
            BookclubSettingsRow(
                title = copy.text("badgeRow", language),
                note = copy.text("badgeRowNote", language),
                actionTone = true,
                onClick = { actions.openDetail(com.bookclub.app.app.AppRoute.Badges()) },
                showsChevron = true,
            )
        }

        BookclubSettingsGroup(copy.text("accountSectionSecurity", language)) {
            BookclubSettingsRow(
                title = copy.text("changePasswordRow", language),
                note = if (user.emailVerified == true) null else copy.text("changePasswordNeedsEmail", language),
                enabled = user.emailVerified == true,
                onClick = if (user.emailVerified == true) actions.startPasswordChange else null,
                showsChevron = user.emailVerified == true,
                modifier = Modifier.testTag("account.change-password.open"),
            )
        }

        NotificationsSettings(
            state = state,
            copy = copy,
            actions = actions,
            requestPermission = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    actions.enableNotifications(NotificationManagerCompat.from(context).areNotificationsEnabled())
                }
            },
        )

        BookclubSettingsGroup(copy.text("accountSectionPreferences", language)) {
            Column(
                modifier = Modifier.padding(
                    horizontal = BookclubSpace.cardPadding,
                    vertical = BookclubSpace.stackSm,
                ),
                verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1),
            ) {
                Text(
                    copy.text("languageLabel", language),
                    style = BookclubThemeValues.type.bodyMedium,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
                    ProductLanguage.entries.forEach { option ->
                        BookclubChip(
                            label = option.displayName,
                            selected = option == language,
                            onClick = { actions.setLanguage(option) },
                        )
                    }
                }
            }
            BookclubDivider()
            Column(
                modifier = Modifier.padding(
                    horizontal = BookclubSpace.cardPadding,
                    vertical = BookclubSpace.stackSm,
                ),
                verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1),
            ) {
                Text(
                    copy.text("themeLabel", language),
                    style = BookclubThemeValues.type.bodyMedium,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
                    BookclubChip(
                        copy.text("themeLight", language),
                        state.appearance == BookclubAppearance.Light,
                        onClick = { actions.setAppearance(BookclubAppearance.Light) },
                    )
                    BookclubChip(
                        copy.text("themeDark", language),
                        state.appearance == BookclubAppearance.Dark,
                        onClick = { actions.setAppearance(BookclubAppearance.Dark) },
                    )
                }
            }
            BookclubDivider()
            BookclubAppIconPicker(
                title = copy.text("appIconLabel", language),
                items = listOf(
                    BookclubAppIconPickerItem(
                        BookclubAppIcon.NooklingA1.id,
                        copy.text("appIconOriginal", language),
                        R.drawable.app_icon_preview_a1,
                    ),
                    BookclubAppIconPickerItem(
                        BookclubAppIcon.NooklingA2.id,
                        copy.text("appIconSpark", language),
                        R.drawable.app_icon_preview_a2,
                    ),
                    BookclubAppIconPickerItem(
                        BookclubAppIcon.NooklingA3.id,
                        copy.text("appIconTide", language),
                        R.drawable.app_icon_preview_a3,
                    ),
                    BookclubAppIconPickerItem(
                        BookclubAppIcon.NooklingA4.id,
                        copy.text("appIconGarden", language),
                        R.drawable.app_icon_preview_a4,
                    ),
                    BookclubAppIconPickerItem(
                        BookclubAppIcon.NooklingA5.id,
                        copy.text("appIconCozy", language),
                        R.drawable.app_icon_preview_a5,
                    ),
                    BookclubAppIconPickerItem(
                        BookclubAppIcon.NooklingA6.id,
                        copy.text("appIconNight", language),
                        R.drawable.app_icon_preview_a6,
                    ),
                ),
                selectedId = state.appIcon.id,
                onSelect = { selectedId ->
                    BookclubAppIcon.entries
                        .firstOrNull { it.id == selectedId }
                        ?.let(actions.setAppIcon)
                },
            )
        }

        AccountLegalGroup(legalAccess, copy, language)

        BookclubSettingsGroup(copy.text("accountSectionDanger", language)) {
            BookclubSettingsRow(
                title = copy.text("signOutAction", language),
                actionTone = true,
                enabled = !state.form.isSubmitting,
                onClick = actions.signOut,
                trailing = if (state.form.isSubmitting) ({
                    CircularProgressIndicator(
                        Modifier.size(BookclubIconSize.large),
                        strokeWidth = BookclubRadius.ghostBorder,
                    )
                }) else null,
                modifier = Modifier.testTag("account.sign-out"),
            )
            BookclubDivider()
            BookclubSettingsRow(
                title = copy.text("deleteAccountAction", language),
                note = copy.text("deleteAccountBody", language),
                destructive = true,
                onClick = actions.startDeleteAccount,
                modifier = Modifier.testTag("account.delete.open"),
            )
        }
    }
}

@Composable
private fun NotificationsSettings(
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
    requestPermission: () -> Unit,
) {
    val language = state.language
    val account = state.product.account
    val masterControlEnabled = account.engagementSettings != null &&
        !account.isLoadingEngagementSettings &&
        !account.isUpdatingEngagementSettings &&
        !state.form.isSubmitting
    val categoryInteractionReady = account.engagementSettings != null &&
        !account.isLoadingEngagementSettings &&
        !account.isUpdatingEngagementSettings &&
        !state.form.isSubmitting
    BookclubSettingsGroup(copy.text("accountSectionNotifications", language)) {
        BookclubSettingsRow(
            title = copy.text("notificationsRow", language),
            modifier = Modifier.background(BookclubThemeValues.colors.primaryTint08),
            actionTone = masterControlEnabled,
            enabled = masterControlEnabled,
            onClick = {
                if (account.notificationsEnabled) actions.disableNotifications() else requestPermission()
            },
            trailing = {
                Switch(
                    checked = account.notificationsEnabled,
                    onCheckedChange = { enabled ->
                        if (enabled) requestPermission() else actions.disableNotifications()
                    },
                    enabled = masterControlEnabled,
                )
            },
        )

        val engagementSettings = account.engagementSettings
        val streakReminderEnabled = engagementSettings?.streakReminderEnabled == true
        val newClubBookNotificationsEnabled = engagementSettings?.newClubBookNotificationsEnabled == true
        val milestoneNotificationsEnabled = engagementSettings?.milestoneNotificationEnabled == true

        BookclubDivider()
        BookclubSettingsRow(
            title = copy.text("streakReminderRow", language),
            modifier = Modifier.alpha(
                if (account.notificationsEnabled) BookclubLayout.fullAlpha
                else BookclubLayout.notificationCategoriesDisabledAlpha,
            ),
            enabled = categoryInteractionReady,
            onClick = if (account.notificationsEnabled && engagementSettings != null) {
                { actions.setStreakReminder(!streakReminderEnabled) }
            } else null,
            trailing = {
                NotificationSettingSwitch(
                    title = copy.text("streakReminderRow", language),
                    checked = streakReminderEnabled,
                    enabled = categoryInteractionReady,
                    semanticallyEnabled = account.notificationsEnabled,
                    checkedStateLabel = copy.text(
                        if (streakReminderEnabled) "notificationsOnValue" else "notificationsOffValue",
                        language,
                    ),
                    onCheckedChange = if (account.notificationsEnabled) {
                        { enabled ->
                            if (engagementSettings != null) actions.setStreakReminder(enabled)
                        }
                    } else null,
                )
            },
        )
        BookclubDivider()
        BookclubSettingsRow(
            title = copy.text("newClubBookNotificationsRow", language),
            modifier = Modifier.alpha(
                if (account.notificationsEnabled) BookclubLayout.fullAlpha
                else BookclubLayout.notificationCategoriesDisabledAlpha,
            ),
            enabled = categoryInteractionReady,
            onClick = if (account.notificationsEnabled && engagementSettings != null) {
                { actions.setNewClubBookNotifications(!newClubBookNotificationsEnabled) }
            } else null,
            trailing = {
                NotificationSettingSwitch(
                    title = copy.text("newClubBookNotificationsRow", language),
                    checked = newClubBookNotificationsEnabled,
                    enabled = categoryInteractionReady,
                    semanticallyEnabled = account.notificationsEnabled,
                    checkedStateLabel = copy.text(
                        if (newClubBookNotificationsEnabled) "notificationsOnValue" else "notificationsOffValue",
                        language,
                    ),
                    onCheckedChange = if (account.notificationsEnabled) {
                        { enabled ->
                            if (engagementSettings != null) actions.setNewClubBookNotifications(enabled)
                        }
                    } else null,
                )
            },
        )
        BookclubDivider()
        BookclubSettingsRow(
            title = copy.text("milestoneNotificationsRow", language),
            modifier = Modifier.alpha(
                if (account.notificationsEnabled) BookclubLayout.fullAlpha
                else BookclubLayout.notificationCategoriesDisabledAlpha,
            ),
            enabled = categoryInteractionReady,
            onClick = if (account.notificationsEnabled && engagementSettings != null) {
                { actions.setMilestoneNotifications(!milestoneNotificationsEnabled) }
            } else null,
            trailing = {
                NotificationSettingSwitch(
                    title = copy.text("milestoneNotificationsRow", language),
                    checked = milestoneNotificationsEnabled,
                    enabled = categoryInteractionReady,
                    semanticallyEnabled = account.notificationsEnabled,
                    checkedStateLabel = copy.text(
                        if (milestoneNotificationsEnabled) "notificationsOnValue" else "notificationsOffValue",
                        language,
                    ),
                    onCheckedChange = if (account.notificationsEnabled) {
                        { enabled ->
                            if (engagementSettings != null) actions.setMilestoneNotifications(enabled)
                        }
                    } else null,
                )
            },
        )
    }
}

@Composable
private fun NotificationSettingSwitch(
    title: String,
    checked: Boolean,
    enabled: Boolean,
    semanticallyEnabled: Boolean,
    checkedStateLabel: String,
    onCheckedChange: ((Boolean) -> Unit)?,
) {
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        enabled = enabled,
        modifier = Modifier.semantics {
            contentDescription = title
            stateDescription = checkedStateLabel
            if (!semanticallyEnabled) disabled()
        },
    )
}

@Composable
private fun AccountIdentity(
    user: AuthUser,
    copy: ProductCopy,
    language: ProductLanguage,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(BookclubSpace.inlineIconLabel),
    ) {
        BookclubIdentityName(
            name = user.displayName,
            color = BookclubThemeValues.colors.onSurface,
            standardStyle = BookclubThemeValues.type.headlineLarge,
        )
        if (!user.email.isNullOrBlank() && user.email != user.displayName) {
            Text(
                user.email,
                style = BookclubThemeValues.type.bodyMedium.copy(lineBreak = LineBreak.Paragraph),
                color = BookclubThemeValues.colors.onSurfaceVariant,
            )
        }
        AccountVerificationBadge(user.emailVerified == true, copy, language)
    }
}

@Composable
private fun AccountVerificationBadge(
    verified: Boolean,
    copy: ProductCopy,
    language: ProductLanguage,
) {
    BookclubStatusBadge(
        label = copy.text(if (verified) "accountEmailVerified" else "accountEmailUnverified", language),
        tone = if (verified) BookclubStatusBadgeTone.Primary else BookclubStatusBadgeTone.Neutral,
        leadingIcon = if (verified) Icons.Filled.Verified else null,
    )
}

@Composable
fun AccountSheet(
    sheet: ProductSheet,
    state: BookclubUiState,
    user: AuthUser,
    copy: ProductCopy,
    actions: BookclubActions,
) {
    val account = state.product.account
    val language = state.language
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .imePadding()
            .padding(BookclubSpace.containerMargin),
        verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackMd),
    ) {
        when (sheet) {
            ProductSheet.EditName -> {
                Text(copy.text("editName", language), style = BookclubThemeValues.type.headlineMedium)
                BookclubField(
                    label = copy.text("nameLabel", language),
                    placeholder = copy.text("namePlaceholder", language),
                    value = account.draftName,
                    onValueChange = actions.updateDraftName,
                    errorMessage = account.profileError,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text, imeAction = ImeAction.Done),
                )
                BookclubButton(
                    copy.text("saveChanges", language),
                    actions.saveName,
                    isLoading = account.isUpdatingProfile,
                )
            }
            ProductSheet.ChangePassword -> {
                Text(copy.text("changePasswordTitle", language), style = BookclubThemeValues.type.headlineMedium)
                Text(
                    copy.text(
                        "changePasswordBody",
                        language,
                        parameters = mapOf("email" to user.email.orEmpty()),
                    ),
                    style = BookclubThemeValues.type.bodyMedium,
                )
                account.resetMessage?.let { BookclubNotice(it, account.resetFailed) }
                BookclubButton(
                    copy.text("changePasswordSend", language),
                    actions.sendAccountPasswordReset,
                    isLoading = account.isSendingResetLink,
                    modifier = Modifier.testTag("account.change-password.submit"),
                )
            }
            ProductSheet.DeleteAccount -> {
                Text(copy.text("deleteConfirmTitle", language), style = BookclubThemeValues.type.headlineMedium)
                Text(copy.text("deleteConfirmBody", language), style = BookclubThemeValues.type.bodyMedium)
                BookclubField(
                    label = copy.text("currentPasswordLabel", language),
                    value = account.deletePassword,
                    onValueChange = actions.updateDeletePassword,
                    errorMessage = account.deleteError,
                    modifier = Modifier.testTag("account.delete.password"),
                    secure = true,
                    revealed = account.deletePasswordVisible,
                    onToggleVisibility = actions.toggleDeletePasswordVisibility,
                    revealLabel = copy.text("showPassword", language),
                    hideLabel = copy.text("hidePassword", language),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Go),
                )
                BookclubButton(
                    copy.text("deleteConfirmAction", language),
                    actions.confirmDeleteAccount,
                    variant = BookclubButtonVariant.Danger,
                    isLoading = account.isDeleting,
                    modifier = Modifier.testTag("account.delete.confirm"),
                )
            }
            else -> Unit
        }
        BookclubButton(
            copy.text("cancelAction", language),
            actions.dismissSheet,
            variant = BookclubButtonVariant.Text,
            modifier = Modifier.testTag(
                when (sheet) {
                    ProductSheet.ChangePassword -> "account.change-password.cancel"
                    ProductSheet.DeleteAccount -> "account.delete.cancel"
                    else -> "account.sheet.cancel"
                }
            ),
        )
        Spacer(Modifier.padding(bottom = BookclubSpace.s2))
    }
}
