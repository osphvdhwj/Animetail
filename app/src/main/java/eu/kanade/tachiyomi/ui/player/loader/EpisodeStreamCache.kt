package eu.kanade.tachiyomi.ui.player.loader

import android.util.LruCache
import eu.kanade.tachiyomi.animesource.model.Hoster
import eu.kanade.tachiyomi.animesource.model.ThumbnailInfo

/**
 * Process-scoped short-lived cache for resolved episode hosters and video links so
 * accidentally closing and re-opening an episode resumes playback immediately without
 * re-scraping sources or re-resolving hoster redirects.
 */
object EpisodeStreamCache {
    private const val MAX_ENTRIES = 24
    private const val DEFAULT_TTL_MS = 20L * 60L * 1000L

    data class CachedEpisodeStreams(
        val animeId: Long,
        val episodeId: Long,
        val sourceId: Long,
        val hosterList: List<Hoster>,
        val hosterIndex: Int,
        val videoIndex: Int,
        val thumbnailInfo: ThumbnailInfo? = null,
        val cachedAtMs: Long = System.currentTimeMillis(),
    )

    private val cache = LruCache<Long, CachedEpisodeStreams>(MAX_ENTRIES)

    @Synchronized
    fun get(animeId: Long, episodeId: Long, sourceId: Long): CachedEpisodeStreams? {
        val entry = cache.get(episodeId) ?: return null
        if (entry.animeId != animeId || entry.sourceId != sourceId) {
            return null
        }
        if (System.currentTimeMillis() - entry.cachedAtMs > DEFAULT_TTL_MS) {
            cache.remove(episodeId)
            return null
        }
        return entry
    }

    @Synchronized
    fun put(
        animeId: Long,
        episodeId: Long,
        sourceId: Long,
        hosterList: List<Hoster>,
        hosterIndex: Int = -1,
        videoIndex: Int = -1,
        thumbnailInfo: ThumbnailInfo? = null,
    ) {
        if (episodeId <= 0L || hosterList.isEmpty()) return
        val existing = cache.get(episodeId)
        cache.put(
            episodeId,
            CachedEpisodeStreams(
                animeId = animeId,
                episodeId = episodeId,
                sourceId = sourceId,
                hosterList = hosterList,
                hosterIndex = if (hosterIndex >= 0) hosterIndex else existing?.hosterIndex ?: -1,
                videoIndex = if (videoIndex >= 0) videoIndex else existing?.videoIndex ?: -1,
                thumbnailInfo = thumbnailInfo ?: existing?.thumbnailInfo,
            ),
        )
    }

    @Synchronized
    fun updateSelection(episodeId: Long, hosterIndex: Int, videoIndex: Int) {
        val existing = cache.get(episodeId) ?: return
        cache.put(
            episodeId,
            existing.copy(
                hosterIndex = hosterIndex,
                videoIndex = videoIndex,
            ),
        )
    }

    @Synchronized
    fun updateThumbnails(episodeId: Long, thumbnailInfo: ThumbnailInfo) {
        val existing = cache.get(episodeId) ?: return
        cache.put(
            episodeId,
            existing.copy(thumbnailInfo = thumbnailInfo),
        )
    }

    @Synchronized
    fun invalidate(episodeId: Long) {
        cache.remove(episodeId)
    }
}
