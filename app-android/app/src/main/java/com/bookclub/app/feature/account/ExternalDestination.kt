package com.bookclub.app.feature.account

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri

internal fun openExternalDestination(context: Context, uri: Uri): Boolean = try {
    val intent = Intent(Intent.ACTION_VIEW, uri)
    if (intent.resolveActivity(context.packageManager) == null) return false
    context.startActivity(intent)
    true
} catch (_: ActivityNotFoundException) {
    false
}
