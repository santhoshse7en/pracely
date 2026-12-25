package com.pracely.android.ui.clipboard

import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import androidx.core.content.getSystemService

/**
 * What Android tells us about the clipboard without reading it. Only [read] opens the
 * content, which makes Android 12+ show its "pasted from your clipboard" message.
 */
class CopiedItem(
    val copiedAtEpochMillis: Long,
    val read: () -> String?,
)

/** The copied text, or null when there is none or its app marked it as sensitive. */
fun Context.copiedItem(): CopiedItem? {
    val clipboard = getSystemService<ClipboardManager>()
    val about = clipboard?.primaryClipDescription
    if (about == null || !about.hasText() || about.isSensitive()) return null
    return CopiedItem(copiedAtEpochMillis = about.timestamp) {
        clipboard.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.text?.toString()
    }
}

private fun ClipDescription.hasText(): Boolean =
    hasMimeType(ClipDescription.MIMETYPE_TEXT_PLAIN) || hasMimeType(ClipDescription.MIMETYPE_TEXT_HTML)

private fun ClipDescription.isSensitive(): Boolean {
    val key = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ClipDescription.EXTRA_IS_SENSITIVE
    } else {
        // Password managers set the same key on older versions.
        "android.content.extra.IS_SENSITIVE"
    }
    return extras?.getBoolean(key) == true
}
