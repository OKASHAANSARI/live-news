package com.example.ainewsfilter.worker

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.*
import com.example.ainewsfilter.data.NewsRepository
import com.example.ainewsfilter.notifications.AppNotificationManager
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit

@HiltWorker
class DigestWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val newsRepository: NewsRepository,
    private val notificationManager: AppNotificationManager
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val digestEnabled = newsRepository.digestEnabled.first()
        if (!digestEnabled) return Result.success()

        // 1. Refresh news cache
        val refreshResult = newsRepository.refreshNews()
        if (refreshResult.isFailure) {
            // We still proceed if we have offline items, or retry
        }

        // 2. Generate daily digest
        val digest = newsRepository.generateDailyDigest()

        // 3. Trigger Notification if enabled
        val notificationEnabled = newsRepository.notificationEnabled.first()
        if (notificationEnabled) {
            notificationManager.showDigestNotification(
                title = "Your AI Digest is Ready",
                message = "Top personalized articles and trending topics are ready for you."
            )
        }

        return Result.success()
    }

    companion object {
        private const val WORK_NAME = "DailyDigestWorker"

        fun schedule(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            val digestWorkRequest = PeriodicWorkRequestBuilder<DigestWorker>(
                24, TimeUnit.HOURS
            ).setConstraints(constraints)
                .build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                digestWorkRequest
            )
        }
    }
}
