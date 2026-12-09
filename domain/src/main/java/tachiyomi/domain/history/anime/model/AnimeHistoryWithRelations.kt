package tachiyomi.domain.history.anime.model

import tachiyomi.domain.entries.anime.model.AnimeCover
import java.util.Date

data class AnimeHistoryWithRelations(
    val id: Long,
    val episodeId: Long,
    val animeId: Long,
    val title: String,
    val episodeNumber: Double,
    val seenAt: Date?,
    val coverData: AnimeCover,
    val episodeName: String = "",
    val seen: Boolean = false,
    val lastSecondSeen: Long = 0L,
    val totalSeconds: Long = 0L,
    val watchedCount: Long = 0L,
)
