package com.pilldev.zenith.worker

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import co.touchlab.kermit.Logger
import com.pilldev.zenith.ZenithApplication
import java.util.concurrent.TimeUnit

public class AnimeUpdatesWorker(
    appContext: Context,
    workerParams: WorkerParameters,
) : CoroutineWorker(appContext, workerParams) {
    override suspend fun doWork(): Result {
        val logger = Logger.withTag("AnimeUpdatesWorker")
        logger.i { "AnimeUpdatesWorker: Starting periodic background anime updates check" }

        return try {
            val app = applicationContext as? ZenithApplication
            val useCase = app?.appComponent?.checkAnimeUpdatesUseCase
            if (useCase == null) {
                logger.e { "AnimeUpdatesWorker: ZenithApplication or checkAnimeUpdatesUseCase is null" }
                return Result.failure()
            }

            val updateEvents = useCase()
            logger.i { "AnimeUpdatesWorker: Successfully checked updates. Found ${updateEvents.size} events." }
            Result.success()
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: java.io.IOException) {
            logger.e(e) { "AnimeUpdatesWorker: Network error checking anime updates" }
            if (runAttemptCount < 3) {
                Result.retry()
            } else {
                Result.failure()
            }
        } catch (e: IllegalStateException) {
            logger.e(e) { "AnimeUpdatesWorker: State error checking anime updates" }
            Result.failure()
        }
    }

    public companion object {
        public const val WORK_NAME: String = "com.pilldev.zenith.worker.AnimeUpdatesWorker"

        public fun enqueuePeriodic(context: Context) {
            val constraints =
                Constraints
                    .Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build()

            val workRequest =
                PeriodicWorkRequestBuilder<AnimeUpdatesWorker>(4, TimeUnit.HOURS)
                    .setConstraints(constraints)
                    .build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                workRequest,
            )
            Logger.withTag("AnimeUpdatesWorker").d { "Enqueued periodic anime updates work (every 4 hours)" }
        }
    }
}
