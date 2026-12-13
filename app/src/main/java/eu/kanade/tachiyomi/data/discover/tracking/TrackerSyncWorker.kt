package eu.kanade.tachiyomi.data.discover.tracking

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import eu.kanade.tachiyomi.data.track.TrackerManager
import tachiyomi.domain.track.anime.interactor.GetAnimeTracks
import tachiyomi.domain.track.manga.interactor.GetMangaTracks
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get

/**
 * Replays offline edits only when WorkManager confirms network connectivity.
 * Failed operations remain in the durable queue with retry metadata.
 */
class TrackerSyncWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        return try {
            val coordinator = TrackerLibraryCoordinator(
                context = applicationContext,
                trackerManager = Injekt.get<TrackerManager>(),
                getAnimeTracks = Injekt.get<GetAnimeTracks>(),
                getMangaTracks = Injekt.get<GetMangaTracks>(),
            )
            val report = coordinator.syncPending()
            // A disconnected account cannot recover through WorkManager backoff alone.
            // Retry for transient failures and future backoff-due items, but don't keep
            // waking the device every retry interval for accounts that need user action.
            val waitingForBackoff = report.waiting > report.disconnected + report.paused
            if (report.retryableFailed > 0 || waitingForBackoff) Result.retry() else Result.success()
        } catch (error: Exception) {
            if (error is kotlinx.coroutines.CancellationException) throw error
            Result.retry()
        }
    }

    companion object {
        const val UNIQUE_WORK_NAME = "animetail-tracker-offline-sync"
    }
}
