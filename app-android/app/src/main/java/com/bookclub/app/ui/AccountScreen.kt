package com.bookclub.app.ui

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import com.bookclub.app.app.BookclubUiState
import com.bookclub.app.app.ProductSheet
import com.bookclub.app.core.auth.AuthUser
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.settings.BookclubAppearance
import com.bookclub.app.ui.components.BookclubAvatar
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonVariant
import com.bookclub.app.ui.components.BookclubChip
import com.bookclub.app.ui.components.BookclubDivider
import com.bookclub.app.ui.components.BookclubField
import com.bookclub.app.ui.components.BookclubNotice
import com.bookclub.app.ui.components.BookclubPage
import com.bookclub.app.ui.components.BookclubSettingsGroup
import com.bookclub.app.ui.components.BookclubSettingsRow
import com.bookclub.app.ui.components.BookclubStatusBadge
import com.bookclub.app.ui.theme.BookclubSpace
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
) {
    val language = state.language
    val account = state.product.account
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

    BookclubPage {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(BookclubSpace.gutter),
            verticalAlignment = Alignment.Top,
        ) {
            BookclubAvatar(
                name = user.displayName,
                localPath = account.localImagePath,
                remoteReference = user.image,
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(BookclubSpace.micro),
            ) {
                Text(
                    user.displayName,
                    style = BookclubThemeValues.type.headlineLarge,
                    color = BookclubThemeValues.colors.onSurface,
                )
                if (!user.email.isNullOrBlank() && user.email != user.displayName) {
                    Text(
                        user.email,
                        style = BookclubThemeValues.type.bodyMedium,
                        color = BookclubThemeValues.colors.onSurfaceVariant,
                    )
                }
                BookclubStatusBadge(
                    text = copy.text(
                        if (user.emailVerified == true) "accountEmailVerified" else "accountEmailUnverified",
                        language,
                    ),
                    positive = user.emailVerified == true,
                )
            }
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
                            TextButton(
                                onClick = actions.removeProfileImage,
                                enabled = !account.isUpdatingProfile,
                            ) { Text(copy.text("photoRemove", language)) }
                        }
                        TextButton(
                            onClick = {
                                picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            enabled = !account.isUpdatingProfile,
                        ) {
                            if (account.isUpdatingProfile) CircularProgressIndicator()
                            else Text(
                                copy.text(
                                    if (!user.image.isNullOrBlank() || account.localImagePath != null) "photoChange" else "photoAdd",
                                    language,
                                )
                            )
                        }
                    }
                },
            )
            BookclubDivider()
            BookclubSettingsRow(
                title = copy.text("accountNameRow", language),
                value = user.displayName,
                onClick = actions.startNameEdit,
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
                    enabled = !account.isSendingVerification,
                    onClick = actions.sendVerificationEmail,
                    trailing = if (account.isSendingVerification) {
                        { CircularProgressIndicator() }
                    } else null,
                )
            }
        }

        BookclubSettingsGroup(copy.text("accountSectionSecurity", language)) {
            BookclubSettingsRow(
                title = copy.text("changePasswordRow", language),
                note = if (user.emailVerified == true) null else copy.text("changePasswordNeedsEmail", language),
                enabled = user.emailVerified == true,
                onClick = if (user.emailVerified == true) actions.startPasswordChange else null,
            )
            BookclubDivider()
            BookclubSettingsRow(
                title = copy.text("twoFactorRow", language),
                value = copy.text("comingSoonValue", language),
            )
        }

        BookclubSettingsGroup(copy.text("accountSectionPreferences", language)) {
            Column(Modifier.padding(BookclubSpace.cardPadding)) {
                Text(copy.text("languageLabel", language), style = BookclubThemeValues.type.bodyMedium)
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
            Column(Modifier.padding(BookclubSpace.cardPadding)) {
                Text(copy.text("themeLabel", language), style = BookclubThemeValues.type.bodyMedium)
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
        }

        BookclubSettingsGroup(copy.text("accountSectionDanger", language)) {
            BookclubSettingsRow(
                title = copy.text("signOutAction", language),
                enabled = !state.form.isSubmitting,
                onClick = actions.signOut,
                trailing = if (state.form.isSubmitting) ({ CircularProgressIndicator() }) else null,
            )
            BookclubDivider()
            BookclubSettingsRow(
                title = copy.text("deleteAccountAction", language),
                note = copy.text("deleteAccountBody", language),
                destructive = true,
                onClick = actions.startDeleteAccount,
            )
        }
    }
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
                    isLoading = account.isDeleting,
                )
            }
            else -> Unit
        }
        BookclubButton(
            copy.text("cancelAction", language),
            actions.dismissSheet,
            variant = BookclubButtonVariant.Text,
        )
        Spacer(Modifier.padding(bottom = BookclubSpace.s2))
    }
}
