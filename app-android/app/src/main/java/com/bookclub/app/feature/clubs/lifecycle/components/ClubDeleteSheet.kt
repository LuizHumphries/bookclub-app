package com.bookclub.app.feature.clubs.lifecycle.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.core.copy.localizedAPIErrorMessage
import com.bookclub.app.feature.clubs.services.*
import com.bookclub.app.ui.LocalBookclubSheetDismissAllowed
import com.bookclub.app.ui.LocalDismiss
import com.bookclub.app.ui.components.*
import com.bookclub.app.ui.theme.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
internal fun ClubDeleteSheet(clubID: String, clubName: String, service: ClubService, copy: BookclubCopy,
    canDelete: Boolean, onDeleted: () -> Unit) {
    val dismiss = LocalDismiss.current
    var isDeleting by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    fun deleteClub() {
        if (!canDelete || isDeleting) return
        isDeleting = true; errorMessage = null
        service.scope.launch {
            try { service.deleteClub(clubID); dismiss(); onDeleted()
            } catch (error: CancellationException) { throw error
            } catch (error: Throwable) { errorMessage = localizedAPIErrorMessage(error, copy, copy.text("clubDeleteFailed"))
            } finally { isDeleting = false }
        }
    }
    BookclubPage(flow = BookclubPageFlow.Form, backdrop = PageBackdrop.None, topPadding = BookclubSpace.s2) {
        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackMd)) {
            Text(copy.text("clubDeleteTitle"), style = BookclubThemeValues.type.headlineMedium)
            Text(clubName, style = BookclubThemeValues.type.bodyLarge)
            Text(copy.text("clubDeleteBody"), style = BookclubThemeValues.type.bodyMedium, color = BookclubThemeValues.colors.onSurfaceVariant)
            errorMessage?.let { BookclubNotice(it, true) }
            BookclubButton(copy.text("clubDeleteAction"), ::deleteClub, variant = BookclubButtonVariant.Danger,
                size = BookclubButtonSize.Large, isLoading = isDeleting, enabled = !isDeleting && canDelete)
            BookclubButton(copy.cancelAction, dismiss, variant = BookclubButtonVariant.Text, size = BookclubButtonSize.Medium)
        }
    }
}
