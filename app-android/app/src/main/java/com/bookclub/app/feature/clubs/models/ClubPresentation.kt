package com.bookclub.app.feature.clubs.models

import android.provider.Settings
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalView
import com.bookclub.app.feature.sharedreading.*

@Composable
internal fun shouldAnimateClubRuleChanges(): Boolean {
    val view = LocalView.current
    return remember(view) {
        Settings.Global.getFloat(
            view.context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f,
        ) != 0f
    }
}

@Composable
internal fun shouldAnimateClubJoin(): Boolean {
    val view = LocalView.current
    return remember(view) {
        Settings.Global.getFloat(
            view.context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f,
        ) != 0f
    }
}

