package com.bookclub.app.feature.sharedreading.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

@Composable
internal fun SharedReadingChooseAction(label: String, isSubmitting: Boolean, onChoose: () -> Unit) {
    Button(
        onClick = onChoose,
        enabled = !isSubmitting,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(label)
    }
}
