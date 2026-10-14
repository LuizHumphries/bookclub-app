package com.bookclub.app.feature.reactions.models

import android.graphics.Bitmap

internal data class PickedPageReactionMedia(
    val kind: PageReactionMediaKind,
    val mimeType: String,
    val bytes: ByteArray,
    val preview: Bitmap?,
)
