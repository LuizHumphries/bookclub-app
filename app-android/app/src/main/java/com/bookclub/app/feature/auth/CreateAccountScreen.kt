package com.bookclub.app.feature.auth

import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.bookclub.app.app.AccountField
import com.bookclub.app.app.AppRoute
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.app.BookclubUiState
import com.bookclub.app.core.copy.bookclubCopy
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.legal.LegalAccessConfiguration
import com.bookclub.app.feature.account.openExternalDestination
import com.bookclub.app.feature.account.components.LegalAccessLinks
import com.bookclub.app.ui.components.BookclubAuthHeader
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubField
import com.bookclub.app.feature.auth.components.AccountFooterLink
import com.bookclub.app.feature.auth.components.BirthDatePicker
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

@Composable
internal fun CreateAccountScreen(
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
    legalAccess: LegalAccessConfiguration,
) {
    val focus = LocalFocusManager.current
    val context = LocalContext.current
    var termsLinkFeedback by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(state.authRoute, state.language) {
        if (state.authRoute == AppRoute.CreateAccount) {
            actions.loadCurrentTermsPolicy(state.language, false)
        }
    }
    if (!state.form.birthStepCompleted) {
        BirthStep(state, copy, actions)
        return
    }
    AuthPageWithBack(onBack = { actions.navigate(AppRoute.AccountLanding) }, backLabel = copy.text("backAction", state.language)) {
        BookclubAuthHeader(
            copy.text("createTitle", state.language),
            copy.text("createSubtitle", state.language),
        )
        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackMd)) {
            BookclubField(
                label = copy.text("nameLabel", state.language),
                placeholder = copy.text("namePlaceholder", state.language),
                value = state.form.name,
                onValueChange = actions.updateName,
                errorMessage = state.form.errorFor(AccountField.Name),
                modifier = Modifier.testTag("auth.create-account.name"),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            )
            BookclubField(
                label = copy.text("emailLabel", state.language),
                placeholder = copy.text("emailPlaceholder", state.language),
                value = state.form.email,
                onValueChange = actions.updateEmail,
                errorMessage = state.form.errorFor(AccountField.Email),
                modifier = Modifier.testTag("auth.create-account.email"),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Email,
                    imeAction = ImeAction.Next,
                ),
            )
            BookclubField(
                label = copy.text("passwordLabel", state.language),
                placeholder = copy.text("passwordMinimumPlaceholder", state.language),
                value = state.form.password,
                onValueChange = actions.updatePassword,
                errorMessage = state.form.errorFor(AccountField.Password),
                modifier = Modifier.testTag("auth.create-account.password"),
                secure = true,
                revealed = state.form.passwordIsVisible,
                onToggleVisibility = actions.togglePasswordVisibility,
                revealLabel = copy.text("showPassword", state.language),
                hideLabel = copy.text("hidePassword", state.language),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Password,
                    imeAction = ImeAction.Next,
                ),
            )
            BookclubField(
                label = copy.text("confirmPasswordLabel", state.language),
                placeholder = copy.text("confirmPasswordPlaceholder", state.language),
                value = state.form.confirmPassword,
                onValueChange = actions.updateConfirmPassword,
                errorMessage = state.form.errorFor(AccountField.ConfirmPassword),
                modifier = Modifier.testTag("auth.create-account.confirm-password"),
                secure = true,
                revealed = state.form.passwordIsVisible,
                onToggleVisibility = actions.togglePasswordVisibility,
                revealLabel = copy.text("showPassword", state.language),
                hideLabel = copy.text("hidePassword", state.language),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Password,
                    imeAction = ImeAction.Go,
                ),
                keyboardActions = KeyboardActions(onGo = {
                    focus.clearFocus()
                    actions.createAccount()
                }),
            )
        }
        Text(
            text = copy.text("createTerms", state.language),
            style = BookclubThemeValues.type.labelSmall,
            color = BookclubThemeValues.colors.onSurfaceVariant,
        )
        val policy = state.form.currentTermsPolicy
        when {
            state.form.isLoadingCurrentTermsPolicy ||
                (!state.form.termsPolicyRequestFailed && state.form.termsPolicyLocale != state.language) -> {
                Text(
                    text = copy.text("termsLoading", state.language),
                    style = BookclubThemeValues.type.labelSmall,
                    color = BookclubThemeValues.colors.onSurfaceVariant,
                    modifier = Modifier.testTag("auth.create-account.terms-loading"),
                )
            }
            state.form.termsPolicyRequestFailed || policy == null -> {
                Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.tightGap)) {
                    Text(
                        text = copy.text("termsUnavailable", state.language),
                        style = BookclubThemeValues.type.labelSmall,
                        color = BookclubThemeValues.colors.onSurfaceVariant,
                    )
                    TextButton(
                        onClick = { actions.loadCurrentTermsPolicy(state.language, true) },
                        modifier = Modifier.testTag("auth.create-account.terms-retry"),
                    ) {
                        Text(copy.text("retryAction", state.language))
                    }
                }
            }
            else -> {
                val effectiveDate = formatTermsEffectiveDate(policy.effectiveDate, state.language)
                val statement = copy.text(
                    "termsAcceptanceStatement",
                    state.language,
                    parameters = mapOf("date" to effectiveDate),
                )
                val accepted = state.form.termsPolicyLocale == state.language &&
                    state.form.acceptedTermsVersion == policy.version
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .toggleable(
                            value = accepted,
                            role = Role.Checkbox,
                            onValueChange = actions.setTermsAcceptance,
                        )
                        .testTag("auth.create-account.terms-acceptance"),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(checked = accepted, onCheckedChange = null)
                    Text(
                        text = statement,
                        style = BookclubThemeValues.type.labelSmall,
                        color = BookclubThemeValues.colors.onSurface,
                    )
                }
                TextButton(
                    onClick = {
                        val uri = Uri.parse(policy.url)
                        termsLinkFeedback = if (openExternalDestination(context, uri)) {
                            null
                        } else {
                            copy.text("legalLinkOpenFailed", state.language)
                        }
                    },
                    modifier = Modifier.testTag("auth.create-account.terms-link"),
                ) {
                    Text(
                        text = copy.text("readCurrentTerms", state.language),
                        style = BookclubThemeValues.type.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = BookclubThemeValues.colors.primary,
                    )
                }
                termsLinkFeedback?.let { message ->
                    Text(
                        text = message,
                        style = BookclubThemeValues.type.labelSmall,
                        color = BookclubThemeValues.colors.onSurfaceVariant,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    )
                }
            }
        }
        LegalAccessLinks(
            legalAccess = legalAccess,
            copy = copy.bookclubCopy(state.language),
            showsTerms = false,
        )
        FormNotice(state.form)
        BookclubButton(
            label = copy.text("createAccountAction", state.language),
            onClick = {
                focus.clearFocus()
                actions.createAccount()
            },
            modifier = Modifier.testTag("auth.create-account.submit"),
            enabled = !state.form.isSubmitting && policy != null &&
                !state.form.isLoadingCurrentTermsPolicy && !state.form.termsPolicyRequestFailed &&
                state.form.termsPolicyLocale == state.language &&
                state.form.acceptedTermsVersion == policy.version,
            isLoading = state.form.isSubmitting,
        )
        AccountFooterLink(
            prompt = copy.text("alreadyHaveAccount", state.language),
            action = copy.text("signInInstead", state.language),
            onTap = { actions.navigate(AppRoute.SignIn) },
        )
    }
}

@Composable
private fun BirthStep(
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
) {
    AuthPageWithBack(onBack = { actions.navigate(AppRoute.AccountLanding) }, backLabel = copy.text("backAction", state.language)) {
        BookclubAuthHeader(
            copy.text("ageStepTitle", state.language),
            copy.text("ageStepSubtitle", state.language),
        )
        BirthDatePicker(
            month = state.form.birthMonth,
            year = state.form.birthYear,
            onMonthChange = actions.selectSignUpBirthMonth,
            onYearChange = actions.selectSignUpBirthYear,
            copy = copy,
            language = state.language,
            idPrefix = "auth.create-account",
        )
        Text(
            copy.text("ageStepPrivacyNote", state.language),
            style = BookclubThemeValues.type.labelBold.copy(fontWeight = FontWeight.Normal),
            color = BookclubThemeValues.colors.onSurfaceVariant,
        )
        BookclubButton(
            label = copy.text("ageContinueAction", state.language),
            onClick = actions.completeBirthStep,
            modifier = Modifier.testTag("auth.create-account.birth-continue"),
            enabled = state.form.hasBirthSelection,
        )
        AccountFooterLink(
            prompt = copy.text("alreadyHaveAccount", state.language),
            action = copy.text("signInInstead", state.language),
            onTap = { actions.navigate(AppRoute.SignIn) },
        )
    }
}

private fun formatTermsEffectiveDate(value: String, language: ProductLanguage): String = runCatching {
    DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG)
        .withLocale(Locale.forLanguageTag(language.tag))
        .format(LocalDate.parse(value))
}.getOrDefault(value)
