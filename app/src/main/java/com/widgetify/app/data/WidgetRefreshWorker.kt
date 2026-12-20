package com.widgetify.app.data

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.widgetify.app.notifications.RaceNotificationHelper
import com.widgetify.app.updates.UpdateChecker
import com.widgetify.app.widgets.WidgetUpdater
import java.util.concurrent.TimeUnit

class WidgetRefreshWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        RemoteConfigManager.refresh(applicationContext)
        val snapshot = F1Repository.refreshFromNetwork(applicationContext)
        WidgetUpdater.updateAllWidgets(applicationContext)
        RaceNotificationHelper.scheduleNextRaceAlerts(applicationContext, snapshot)
        if (UpdateChecker.shouldAutoCheck(applicationContext)) {
            UpdateChecker.markChecked(applicationContext)
            val result = UpdateChecker.checkForUpdates()
            if (result is UpdateChecker.CheckResult.UpdateAvailable) {
                UpdateChecker.showUpdateNotification(
                    applicationContext,
                    result.latestVersion,
                    result.releaseNotes
                )
            }
        }
        return Result.success()
    }

    companion object {
        private const val PERIODIC_WORK_NAME = "widgetify_periodic_refresh"

        fun schedulePeriodic(context: Context) {
            val request = PeriodicWorkRequestBuilder<WidgetRefreshWorker>(30, TimeUnit.MINUTES)
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                PERIODIC_WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }

        fun refreshNow(context: Context) {
            val request = OneTimeWorkRequestBuilder<WidgetRefreshWorker>().build()
            WorkManager.getInstance(context).enqueue(request)
        }
    }
}
