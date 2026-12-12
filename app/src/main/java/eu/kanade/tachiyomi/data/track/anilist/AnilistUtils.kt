package eu.kanade.tachiyomi.data.track.anilist

import eu.kanade.domain.track.service.TrackPreferences
import eu.kanade.tachiyomi.data.database.models.anime.AnimeTrack
import eu.kanade.tachiyomi.data.database.models.manga.MangaTrack
import tachiyomi.domain.track.anime.model.AnimeTrack as DomainAnimeTrack
import tachiyomi.domain.track.manga.model.MangaTrack as DomainMangaTrack

fun MangaTrack.toApiStatus() = when (status) {
    Anilist.READING -> "CURRENT"
    Anilist.COMPLETED -> "COMPLETED"
    Anilist.ON_HOLD -> "PAUSED"
    Anilist.DROPPED -> "DROPPED"
    Anilist.PLAN_TO_READ -> "PLANNING"
    Anilist.REREADING -> "REPEATING"
    else -> throw NotImplementedError("Unknown status: $status")
}

fun AnimeTrack.toApiStatus() = when (status) {
    Anilist.WATCHING -> "CURRENT"
    Anilist.COMPLETED -> "COMPLETED"
    Anilist.ON_HOLD -> "PAUSED"
    Anilist.DROPPED -> "DROPPED"
    Anilist.PLAN_TO_WATCH -> "PLANNING"
    Anilist.REWATCHING -> "REPEATING"
    else -> throw NotImplementedError("Unknown status: $status")
}

private fun Double.toApiScore(preferences: TrackPreferences): String =
    eu.kanade.tachiyomi.rust.RustCoreEngine.anilistScoreToApi(this, preferences.anilistScoreType.get())

fun DomainMangaTrack.toApiScore(preferences: TrackPreferences): String = this.score.toApiScore(preferences)
fun DomainAnimeTrack.toApiScore(preferences: TrackPreferences): String = this.score.toApiScore(preferences)
