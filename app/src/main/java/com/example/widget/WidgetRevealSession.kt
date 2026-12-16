package com.example.widget

import android.content.Context
import android.content.SharedPreferences
import android.os.SystemClock
import android.provider.Settings
import androidx.annotation.VisibleForTesting
import java.security.SecureRandom
import java.util.concurrent.atomic.AtomicReference

/**
 * Manages the active in-widget 30-second reveal session and copy feedback state.
 *
 * Security invariants:
 * - Zero OTP secrets, keys, or digits are persisted to [SharedPreferences].
 * - Validates both elapsed monotonic clock, wall clock, and system `BOOT_COUNT`
 *   so device reboot or expired sessions automatically relock without leaving codes visible.
 * - Quick Tile verified detail navigation uses a single-use in-process cryptographic token
 *   never readable or forgeable from raw external Intents.
 */
object WidgetRevealSession {

    const val SHOW_DURATION_MS = 30_000L
    const val COPY_FEEDBACK_DURATION_MS = 1_500L

    private const val PREFS_NAME = "onyx_widget_reveal_session"
    private const val KEY_OPEN_UNTIL_WALL_MS = "open_until_wall_ms"
    private const val KEY_OPEN_UNTIL_ELAPSED_MS = "open_until_elapsed_ms"
    private const val KEY_BORN_ELAPSED_MS = "born_elapsed_ms"
    private const val KEY_BOOT_COUNT = "boot_count"
    private const val KEY_COPY_FEEDBACK = "copy_feedback"
    private const val KEY_COPY_FEEDBACK_UNTIL_ELAPSED_MS = "copy_feedback_until_elapsed_ms"
    private const val KEY_LAST_STEP = "last_totp_step"

    const val FEEDBACK_NONE = 0
    const val FEEDBACK_COPIED = 1
    const val FEEDBACK_FAILED = 2

    private val secureRandom = SecureRandom()

    private data class QuickTileDetailGrant(
        val token: String,
        val accountId: String,
        val expiresAtElapsedMs: Long
    )

    private val quickTileGrant = AtomicReference<QuickTileDetailGrant?>(null)

    @VisibleForTesting
    internal var nowWallMsProvider: () -> Long = { System.currentTimeMillis() }

    @VisibleForTesting
    internal var nowElapsedMsProvider: () -> Long = { SystemClock.elapsedRealtime() }

    @VisibleForTesting
    internal var bootCountProvider: (Context) -> Int = { ctx ->
        runCatching {
            Settings.Global.getInt(ctx.contentResolver, Settings.Global.BOOT_COUNT, -1)
        }.getOrDefault(-1)
    }

    private fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun startSession(context: Context, initialStep: Long = -1L) {
        val nowWall = nowWallMsProvider()
        val nowElapsed = nowElapsedMsProvider()
        val bootCount = bootCountProvider(context)
        prefs(context).edit()
            .putLong(KEY_OPEN_UNTIL_WALL_MS, nowWall + SHOW_DURATION_MS)
            .putLong(KEY_OPEN_UNTIL_ELAPSED_MS, nowElapsed + SHOW_DURATION_MS)
            .putLong(KEY_BORN_ELAPSED_MS, nowElapsed)
            .putLong(KEY_LAST_STEP, initialStep)
            .putInt(KEY_BOOT_COUNT, bootCount)
            .putInt(KEY_COPY_FEEDBACK, FEEDBACK_NONE)
            .putLong(KEY_COPY_FEEDBACK_UNTIL_ELAPSED_MS, 0L)
            .apply()
    }

    fun endSession(context: Context) {
        prefs(context).edit().clear().apply()
    }

    fun isSessionActive(context: Context): Boolean {
        val p = prefs(context)
        val openUntilWall = p.getLong(KEY_OPEN_UNTIL_WALL_MS, 0L)
        val openUntilElapsed = p.getLong(KEY_OPEN_UNTIL_ELAPSED_MS, 0L)
        if (openUntilWall <= 0L || openUntilElapsed <= 0L) return false

        val storedBoot = p.getInt(KEY_BOOT_COUNT, -1)
        val currentBoot = bootCountProvider(context)
        if (storedBoot >= 0 && currentBoot >= 0 && storedBoot != currentBoot) {
            endSession(context)
            return false
        }

        val nowWall = nowWallMsProvider()
        val nowElapsed = nowElapsedMsProvider()
        if (nowWall >= openUntilWall || nowElapsed >= openUntilElapsed) {
            endSession(context)
            return false
        }
        return true
    }

    fun getOpenUntilWallMs(context: Context): Long =
        prefs(context).getLong(KEY_OPEN_UNTIL_WALL_MS, 0L)

    fun getOpenUntilElapsedMs(context: Context): Long =
        prefs(context).getLong(KEY_OPEN_UNTIL_ELAPSED_MS, 0L)

    fun getBornElapsedMs(context: Context, currentStep: Long): Long {
        val p = prefs(context)
        val lastStep = p.getLong(KEY_LAST_STEP, -1L)
        val born = p.getLong(KEY_BORN_ELAPSED_MS, nowElapsedMsProvider())
        if (lastStep >= 0L && currentStep > lastStep) {
            val nowElapsed = nowElapsedMsProvider()
            p.edit()
                .putLong(KEY_LAST_STEP, currentStep)
                .putLong(KEY_BORN_ELAPSED_MS, nowElapsed)
                .apply()
            return nowElapsed
        } else if (lastStep < 0L && currentStep >= 0L) {
            p.edit().putLong(KEY_LAST_STEP, currentStep).apply()
        }
        return born
    }

    fun setCopyFeedback(context: Context, status: Int) {
        val untilElapsed = nowElapsedMsProvider() + COPY_FEEDBACK_DURATION_MS
        prefs(context).edit()
            .putInt(KEY_COPY_FEEDBACK, status)
            .putLong(KEY_COPY_FEEDBACK_UNTIL_ELAPSED_MS, untilElapsed)
            .apply()
    }

    fun getActiveCopyFeedback(context: Context): Int {
        val p = prefs(context)
        val status = p.getInt(KEY_COPY_FEEDBACK, FEEDBACK_NONE)
        if (status == FEEDBACK_NONE) return FEEDBACK_NONE
        val until = p.getLong(KEY_COPY_FEEDBACK_UNTIL_ELAPSED_MS, 0L)
        if (nowElapsedMsProvider() >= until) {
            p.edit()
                .putInt(KEY_COPY_FEEDBACK, FEEDBACK_NONE)
                .putLong(KEY_COPY_FEEDBACK_UNTIL_ELAPSED_MS, 0L)
                .apply()
            return FEEDBACK_NONE
        }
        return status
    }

    fun currentNowWallMs(): Long = nowWallMsProvider()
    fun currentNowElapsedMs(): Long = nowElapsedMsProvider()

    fun issueQuickTileDetailToken(accountId: String): String {
        val bytes = ByteArray(16)
        secureRandom.nextBytes(bytes)
        val token = bytes.joinToString("") { "%02x".format(it) }
        quickTileGrant.set(
            QuickTileDetailGrant(
                token = token,
                accountId = accountId,
                expiresAtElapsedMs = nowElapsedMsProvider() + 15_000L
            )
        )
        return token
    }

    fun consumeQuickTileDetailToken(token: String?): String? {
        if (token.isNullOrBlank()) return null
        val grant = quickTileGrant.getAndSet(null) ?: return null
        if (grant.token != token) return null
        if (nowElapsedMsProvider() > grant.expiresAtElapsedMs) return null
        return grant.accountId
    }

    @VisibleForTesting
    internal fun resetForTesting(context: Context) {
        nowWallMsProvider = { System.currentTimeMillis() }
        nowElapsedMsProvider = { SystemClock.elapsedRealtime() }
        bootCountProvider = { ctx ->
            runCatching {
                Settings.Global.getInt(ctx.contentResolver, Settings.Global.BOOT_COUNT, -1)
            }.getOrDefault(-1)
        }
        quickTileGrant.set(null)
        endSession(context)
    }
}
