package com.example.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.app.job.JobInfo
import android.app.job.JobScheduler
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Handler
import android.os.Looper
import androidx.annotation.VisibleForTesting

/**
 * Coordinates the <= 30s in-widget live reveal lifecycle:
 * - Zero background jobs/alarms/receivers when widgets are locked.
 * - While open (< 30s): runs an active foreground [Handler] ticker for 1s countdown,
 *   3 rapid 900ms refill frames at reveal & TOTP rollover, and 1.5s copy-feedback revert.
 * - Registers a dynamic `ACTION_SCREEN_OFF` receiver ONLY during the open window.
 * - Schedules an inexact [AlarmManager] + non-persistent [JobScheduler] guard at 30s
 *   (zero `SCHEDULE_EXACT_ALARM` / `RECEIVE_BOOT_COMPLETED` permissions) so widgets always relock
 *   even if the OS kills the process mid-session.
 */
object WidgetRelockScheduler {

    private const val ALARM_REQUEST_CODE = 70_001
    private const val RELOCK_JOB_ID = 70_002

    private val handler by lazy { Handler(Looper.getMainLooper()) }
    private var tickRunnable: Runnable? = null

    @Volatile
    private var screenOffReceiver: BroadcastReceiver? = null

    @VisibleForTesting
    internal var disableBackgroundSchedulingForTesting: Boolean = false

    fun onSessionStarted(context: Context) {
        val appContext = context.applicationContext
        registerScreenOffReceiver(appContext)
        scheduleProcessDeathRelock(appContext)
        startActiveTicker(appContext)
    }

    fun onCopyFeedbackSet(context: Context) {
        val appContext = context.applicationContext
        // Ensure a timely refresh shortly after 1.5s feedback expires
        handler.postDelayed(
            {
                if (WidgetRevealSession.isSessionActive(appContext)) {
                    OnyxLargeWidgetProvider.refreshAllWidgets(appContext)
                }
            },
            WidgetRevealSession.COPY_FEEDBACK_DURATION_MS + 40L
        )
    }

    fun relockAndRefresh(context: Context) {
        val appContext = context.applicationContext
        stopActiveTicker()
        unregisterScreenOffReceiver(appContext)
        cancelProcessDeathRelock(appContext)
        WidgetRevealSession.endSession(appContext)
        OnyxLargeWidgetProvider.refreshAllWidgets(appContext)
    }

    private fun startActiveTicker(appContext: Context) {
        stopActiveTicker()
        val runnable = object : Runnable {
            override fun run() {
                if (!WidgetRevealSession.isSessionActive(appContext)) {
                    relockAndRefresh(appContext)
                    return
                }
                OnyxLargeWidgetProvider.refreshAllWidgets(appContext)
                val nowElapsed = WidgetRevealSession.currentNowElapsedMs()
                val nowWall = WidgetRevealSession.currentNowWallMs()
                val remainingSession = (WidgetRevealSession.getOpenUntilElapsedMs(appContext) - nowElapsed)
                    .coerceAtLeast(100L)

                // Fast initial 900ms refill cadence (3 quick frames) then steady 1s boundary ticks
                val msSinceBorn = (nowElapsed - WidgetRevealSession.getBornElapsedMs(appContext, -1L))
                    .coerceAtLeast(0L)
                val nextTick = if (msSinceBorn < 900L) {
                    250L
                } else {
                    val toNextSec = 1000L - (nowWall % 1000L)
                    toNextSec.coerceIn(150L, 1000L)
                }
                tickRunnable = this
                handler.postDelayed(this, minOf(nextTick, remainingSession))
            }
        }
        tickRunnable = runnable
        // Post first quick refill frame at 250ms
        handler.postDelayed(runnable, 250L)
    }

    private fun stopActiveTicker() {
        tickRunnable?.let { handler.removeCallbacks(it) }
        tickRunnable = null
    }

    private fun registerScreenOffReceiver(appContext: Context) {
        if (screenOffReceiver != null) return
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent?) {
                if (intent?.action == Intent.ACTION_SCREEN_OFF) {
                    relockAndRefresh(context)
                }
            }
        }
        runCatching {
            appContext.registerReceiver(receiver, IntentFilter(Intent.ACTION_SCREEN_OFF))
            screenOffReceiver = receiver
        }
    }

    private fun unregisterScreenOffReceiver(appContext: Context) {
        val receiver = screenOffReceiver ?: return
        screenOffReceiver = null
        runCatching { appContext.unregisterReceiver(receiver) }
    }

    private fun scheduleProcessDeathRelock(appContext: Context) {
        if (disableBackgroundSchedulingForTesting) return
        val triggerAtElapsed = WidgetRevealSession.getOpenUntilElapsedMs(appContext)
        if (triggerAtElapsed <= 0L) return

        runCatching {
            val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
            alarmManager?.setAndAllowWhileIdle(
                AlarmManager.ELAPSED_REALTIME,
                triggerAtElapsed,
                relockPendingIntent(appContext)
            )
        }

        runCatching {
            val jobScheduler = appContext.getSystemService(Context.JOB_SCHEDULER_SERVICE) as? JobScheduler
            val info = JobInfo.Builder(
                RELOCK_JOB_ID,
                ComponentName(appContext, WidgetRelockJobService::class.java)
            )
                .setMinimumLatency(WidgetRevealSession.SHOW_DURATION_MS)
                .setOverrideDeadline(WidgetRevealSession.SHOW_DURATION_MS + 1_000L)
                .setPersisted(false)
                .build()
            jobScheduler?.schedule(info)
        }
    }

    private fun cancelProcessDeathRelock(appContext: Context) {
        if (disableBackgroundSchedulingForTesting) return
        runCatching {
            val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
            alarmManager?.cancel(relockPendingIntent(appContext))
        }
        runCatching {
            val jobScheduler = appContext.getSystemService(Context.JOB_SCHEDULER_SERVICE) as? JobScheduler
            jobScheduler?.cancel(RELOCK_JOB_ID)
        }
    }

    private fun relockPendingIntent(appContext: Context): PendingIntent {
        val intent = Intent(appContext, WidgetRelockReceiver::class.java).apply {
            action = WidgetIntents.ACTION_RELOCK
        }
        return PendingIntent.getBroadcast(
            appContext,
            ALARM_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    @VisibleForTesting
    internal fun resetForTesting(context: Context) {
        stopActiveTicker()
        unregisterScreenOffReceiver(context.applicationContext)
        handler.removeCallbacksAndMessages(null)
    }
}
