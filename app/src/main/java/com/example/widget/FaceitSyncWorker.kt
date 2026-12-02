package com.example.widget

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.Constraints
import com.example.data.repository.FaceitRepository
import java.util.concurrent.TimeUnit

class FaceitSyncWorker(
  appContext: Context,
  params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

  override suspend fun doWork(): Result {
    val repository = FaceitRepository(applicationContext)
    val current = repository.preferences.getCurrentState()
    if (current.linkedNickname.isBlank()) {
      FaceitWidgetUpdater.updateAll(applicationContext)
      return Result.success()
    }

    val result = repository.refreshLinkedAccount()
    FaceitWidgetUpdater.updateAll(applicationContext)
    return if (result.isSuccess) Result.success() else Result.retry()
  }

  companion object {
    private const val PERIODIC_WORK_NAME = "faceit_widget_periodic_sync"
    private const val ONE_TIME_WORK_NAME = "faceit_widget_immediate_sync"

    fun schedulePeriodic(context: Context) {
      val constraints = Constraints.Builder()
        .setRequiredNetworkType(NetworkType.CONNECTED)
        .build()
      val request = PeriodicWorkRequestBuilder<FaceitSyncWorker>(15, TimeUnit.MINUTES)
        .setConstraints(constraints)
        .build()
      WorkManager.getInstance(context).enqueueUniquePeriodicWork(
        PERIODIC_WORK_NAME,
        ExistingPeriodicWorkPolicy.KEEP,
        request,
      )
    }

    fun cancelPeriodic(context: Context) {
      WorkManager.getInstance(context).cancelUniqueWork(PERIODIC_WORK_NAME)
    }

    fun enqueueImmediate(context: Context) {
      val request = OneTimeWorkRequestBuilder<FaceitSyncWorker>().build()
      WorkManager.getInstance(context).enqueueUniqueWork(
        ONE_TIME_WORK_NAME,
        ExistingWorkPolicy.REPLACE,
        request,
      )
    }
  }
}
