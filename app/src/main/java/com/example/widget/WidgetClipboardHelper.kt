package com.example.widget

import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PersistableBundle
import androidx.annotation.VisibleForTesting

/**
 * Copies revealed OTP codes as sensitive clipboard data and wipes the clipboard
 * after 30 seconds on an application-scoped [Handler] so clearing succeeds even
 * after [WidgetRevealActivity] finishes.
 */
object WidgetClipboardHelper {

    internal const val CLIPBOARD_TTL_MS = 30_000L

    private val mainHandler by lazy { Handler(Looper.getMainLooper()) }
    private var pendingClearRunnable: Runnable? = null

    fun copySensitiveCode(context: Context, code: String): Boolean {
        if (code.isBlank()) return false
        val appContext = context.applicationContext
        return runCatching {
            val clipboard = appContext.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            val clip = ClipData.newPlainText("TOTP Code", code).apply {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    description.extras = PersistableBundle().apply {
                        putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true)
                    }
                }
            }
            clipboard.setPrimaryClip(clip)
            scheduleClipboardClear(appContext, code)
            true
        }.getOrDefault(false)
    }

    private fun scheduleClipboardClear(appContext: Context, expectedCode: String) {
        pendingClearRunnable?.let { mainHandler.removeCallbacks(it) }
        val task = Runnable {
            runCatching {
                val clipboard = appContext.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                val current = clipboard.primaryClip?.getItemAt(0)?.text?.toString()
                if (current == expectedCode) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        clipboard.clearPrimaryClip()
                    } else {
                        clipboard.setPrimaryClip(ClipData.newPlainText("", ""))
                    }
                }
            }
        }
        pendingClearRunnable = task
        mainHandler.postDelayed(task, CLIPBOARD_TTL_MS)
    }

    @VisibleForTesting
    internal fun cancelPendingClearForTesting() {
        pendingClearRunnable?.let { mainHandler.removeCallbacks(it) }
        pendingClearRunnable = null
    }
}
