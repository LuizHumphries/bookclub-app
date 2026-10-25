package com.bookclub.app.feature.account

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.bookclub.app.app.BookclubUiState
import com.bookclub.app.app.ProductSheet
import com.bookclub.app.core.auth.AuthUser
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonVariant
import com.bookclub.app.ui.theme.BookclubSpace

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
            .padding(horizontal = BookclubSpace.containerMargin)
            .padding(
                top = BookclubSpace.stackMd,
                bottom = if (sheet == ProductSheet.DeleteAccount) BookclubSpace.stackLg else BookclubSpace.stackMd,
            ),
        verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackMd),
    ) {
        when (sheet) {
            ProductSheet.EditName -> EditNameSheet(account, copy, language, actions)
            ProductSheet.EditAvatar -> AccountAvatarSheet(user, account, copy, language, actions)
            ProductSheet.ChangePassword -> ChangePasswordSheet(account, user.email.orEmpty(), copy, language, actions)
            ProductSheet.DeleteAccount -> DeleteAccountSheet(account, copy, language, actions)
            else -> Unit
        }
    }
}

/** Primary action plus Cancel, grouped at stackSm like the iOS sheets. */
@Composable
internal fun AccountSheetActions(
    copy: ProductCopy,
    language: ProductLanguage,
    actions: BookclubActions,
    cancelTag: String,
    primary: @Composable () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
    ) {
        primary()
        BookclubButton(
            copy.text("cancelAction", language),
            actions.dismissSheet,
            variant = BookclubButtonVariant.Text,
            modifier = Modifier.testTag(cancelTag),
        )
    }
}
