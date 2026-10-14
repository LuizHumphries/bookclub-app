package com.bookclub.app.feature.account

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.core.app.NotificationManagerCompat
import com.bookclub.app.R
import com.bookclub.app.app.BookclubUiState
import com.bookclub.app.core.auth.AuthUser
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.legal.LegalAccessConfiguration
import com.bookclub.app.core.settings.BookclubAppIcon
import com.bookclub.app.core.settings.BookclubAppearance
import com.bookclub.app.feature.clubs.displayName
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.ui.components.BookclubAppIconPicker
import com.bookclub.app.ui.components.BookclubAppIconPickerItem
import com.bookclub.app.ui.components.BookclubAvatar
import com.bookclub.app.ui.components.BookclubChip
import com.bookclub.app.ui.components.BookclubDivider
import com.bookclub.app.ui.components.BookclubNotice
import com.bookclub.app.ui.components.BookclubPage
import com.bookclub.app.ui.components.BookclubSettingsGroup
import com.bookclub.app.ui.components.BookclubSettingsRow
import com.bookclub.app.ui.components.BookclubTextButton
import com.bookclub.app.ui.theme.BookclubIconSize
import com.bookclub.app.ui.theme.BookclubLayout
import com.bookclub.app.ui.theme.BookclubPageFlow
import com.bookclub.app.ui.theme.BookclubRadius
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues
import com.bookclub.app.ui.theme.PageBackdrop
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
