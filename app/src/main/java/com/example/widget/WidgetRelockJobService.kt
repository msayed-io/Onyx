package com.example.widget

import android.app.job.JobParameters
import android.app.job.JobService

/**
 * Backup non-persistent JobScheduler relock guard (zero extra permissions).
 * Scheduled ONLY for the duration of a 30s reveal session to guarantee relock after process death.
 */
class WidgetRelockJobService : JobService() {

    override fun onStartJob(params: JobParameters?): Boolean {
        WidgetRelockScheduler.relockAndRefresh(applicationContext)
        return false
    }

    override fun onStopJob(params: JobParameters?): Boolean = false
}
