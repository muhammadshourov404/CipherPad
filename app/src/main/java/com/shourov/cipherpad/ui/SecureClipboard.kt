package com.shourov.cipherpad.ui

import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PersistableBundle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString

private const val CLIP_LABEL = "CipherPad"
private const val CLEAR_DELAY_MS = 30_000L
private val clipHandler = Handler(Looper.getMainLooper())
private var clearTask: Runnable? = null

class SecureClipboard(private val appContext: Context) {

    fun setText(text: AnnotatedString) {
        val cm = appContext.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clip = ClipData.newPlainText(CLIP_LABEL, text.text)
        val extras = PersistableBundle()
        extras.putBoolean("android.content.extra.IS_SENSITIVE", true)
        clip.description.extras = extras
        cm.setPrimaryClip(clip)

        clearTask?.let { clipHandler.removeCallbacks(it) }
        val task = Runnable {
            val label = cm.primaryClipDescription?.label
            if (label == CLIP_LABEL) {
                if (Build.VERSION.SDK_INT >= 28) {
                    cm.clearPrimaryClip()
                } else {
                    cm.setPrimaryClip(ClipData.newPlainText("", ""))
                }
            }
        }
        clearTask = task
        clipHandler.postDelayed(task, CLEAR_DELAY_MS)
    }
}

@Composable
fun rememberSecureClipboard(): SecureClipboard {
    val context = LocalContext.current.applicationContext
    return remember { SecureClipboard(context) }
}
