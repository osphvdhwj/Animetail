package eu.kanade.tachiyomi.data.track.hikka.dto

import eu.kanade.tachiyomi.data.track.hikka.HikkaApi
import eu.kanade.tachiyomi.data.track.hikka.stringToNumber
import eu.kanade.tachiyomi.data.track.hikka.toTrackStatus
import eu.kanade.tachiyomi.data.track.model.AnimeTrackSearch
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class HKWatchPagination(
    val pagination: HKPagination,
    val list: List<HKWatch>,
)

@Serializable
data class HKWatch(
    val reference: String,
    val note: String? = null,
    val status: String,
    val episodes: Int,
    val rewatches: Int = 0,
    val score: Int = 0,
    @SerialName("start_date")
    val startDate: Long? = null,
    @SerialName("end_date")
    val endDate: Long? = null,
    val anime: HKAnimeContent,
)

@Serializable
data class HKAnimeContent(
    val slug: String,
    @SerialName("title_ua")
    val titleUa: String? = null,
    @SerialName("title_en")
    val titleEn: String? = null,
    @SerialName("title_ja")
    val titleJa: String? = null,
    @SerialName("episodes_total")
    val episodesTotal: Int? = null,
    @SerialName("episodes_released")
    val episodesReleased: Int? = null,
    val image: String? = null,
) {
    fun toTrack(trackId: Long, watch: HKWatch): AnimeTrackSearch =
        AnimeTrackSearch.create(trackId).apply {
            remote_id = stringToNumber(slug)
            library_id = stringToNumber(watch.reference)
            title = titleUa ?: titleEn ?: titleJa ?: slug
            total_episodes = (episodesTotal ?: episodesReleased ?: 0).toLong()
            last_episode_seen = watch.episodes.toDouble()
            score = watch.score.toDouble()
            status = toTrackStatus(watch.status)
            tracking_url = "${HikkaApi.BASE_URL}/anime/$slug"
            cover_url = image.orEmpty()
            started_watching_date = (watch.startDate ?: 0L) * 1000
            finished_watching_date = (watch.endDate ?: 0L) * 1000
        }
}

@Serializable
data class HKReadPagination(
    val pagination: HKPagination,
    val list: List<HKRead>,
)
