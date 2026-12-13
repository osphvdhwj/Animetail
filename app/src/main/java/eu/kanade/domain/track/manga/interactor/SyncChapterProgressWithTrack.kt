package eu.kanade.domain.track.manga.interactor

import dev.zacsweers.metro.Inject
import kotlinx.coroutines.CancellationException
import eu.kanade.domain.track.manga.model.toDbTrack
import eu.kanade.tachiyomi.data.track.EnhancedMangaTracker
import eu.kanade.tachiyomi.data.track.MangaTracker
import logcat.LogPriority
import tachiyomi.core.common.util.system.logcat
import tachiyomi.domain.items.chapter.interactor.GetChaptersByMangaId
import tachiyomi.domain.items.chapter.interactor.UpdateChapter
import tachiyomi.domain.items.chapter.model.toChapterUpdate
import tachiyomi.domain.track.manga.interactor.InsertMangaTrack
import tachiyomi.domain.track.manga.model.MangaTrack
import kotlin.math.max

@Inject
class SyncChapterProgressWithTrack(
    private val updateChapter: UpdateChapter,
    private val insertTrack: InsertMangaTrack,
    private val getChaptersByMangaId: GetChaptersByMangaId,
) {

    suspend fun await(
        mangaId: Long,
        remoteTrack: MangaTrack,
        tracker: MangaTracker,
    ) {
        if (tracker !is EnhancedMangaTracker) {
            return
        }

        val sortedChapters = getChaptersByMangaId.await(mangaId)
            .sortedBy { it.chapterNumber }
            .filter { it.isRecognizedNumber }

        val updateIndices = eu.kanade.tachiyomi.rust.RustCoreEngine.planTrackProgressUpdateIndices(
            entryNumbers = DoubleArray(sortedChapters.size) { sortedChapters[it].chapterNumber.toDouble() },
            seenFlags = IntArray(sortedChapters.size) { if (sortedChapters[it].read) 1 else 0 },
            remoteProgress = remoteTrack.lastChapterRead,
        )
        val chapterUpdates = updateIndices.map { index -> sortedChapters[index].copy(read = true).toChapterUpdate() }

        // only take into account continuous reading
        val localLastRead = eu.kanade.tachiyomi.rust.RustCoreEngine.continuousProgress(
            DoubleArray(sortedChapters.size) { sortedChapters[it].chapterNumber.toDouble() },
            IntArray(sortedChapters.size) { if (sortedChapters[it].read) 1 else 0 },
        ).toFloat()
        val lastRead = max(remoteTrack.lastChapterRead, localLastRead.toDouble())
        val updatedTrack = remoteTrack.copy(lastChapterRead = lastRead)

        try {
            tracker.update(updatedTrack.toDbTrack())
            updateChapter.awaitAll(chapterUpdates)
            insertTrack.await(updatedTrack)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            logcat(LogPriority.WARN, e)
        }
    }
}
