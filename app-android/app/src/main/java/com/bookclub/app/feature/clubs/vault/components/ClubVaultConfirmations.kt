package com.bookclub.app.feature.clubs.vault.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.feature.clubs.models.*
import com.bookclub.app.feature.clubs.services.ClubService
import com.bookclub.app.feature.clubs.vault.models.*
import com.bookclub.app.ui.*
import com.bookclub.app.ui.components.*
import com.bookclub.app.ui.theme.*

@Composable
internal fun ClubVaultConfirmations(copy: BookclubCopy, isShowingFinish: MutableState<Boolean>, isShowingGrace: MutableState<Boolean>,
    onFinish: () -> Unit, onExtendGrace: () -> Unit, content: @Composable () -> Unit) {
    content()
    if (isShowingFinish.value || isShowingGrace.value) NativeSheetPresentationEffect()
    if (isShowingFinish.value) AlertDialog(onDismissRequest = { isShowingFinish.value = false },
        title = { Text(copy.text("clubBookFinishConfirm")) }, text = { Text(copy.text("clubBookFinishBody")) },
        confirmButton = { TextButton(onClick = { isShowingFinish.value = false; onFinish() }) { Text(copy.text("clubBookFinishConfirm"), color = BookclubThemeValues.colors.error) } },
        dismissButton = { TextButton(onClick = { isShowingFinish.value = false }) { Text(copy.cancelAction) } })
    if (isShowingGrace.value) AlertDialog(onDismissRequest = { isShowingGrace.value = false },
        title = { Text(copy.text("clubBookGraceAction")) }, text = { Text(copy.text("clubBookGraceBody")) },
        confirmButton = { TextButton(onClick = { isShowingGrace.value = false; onExtendGrace() }) { Text(copy.text("clubBookGraceAction")) } },
        dismissButton = { TextButton(onClick = { isShowingGrace.value = false }) { Text(copy.cancelAction) } })
}
