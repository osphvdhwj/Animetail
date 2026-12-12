package tachiyomi.domain.items.episode.service

import eu.kanade.tachiyomi.core.common.rust.RustDomainBridge
import tachiyomi.domain.items.episode.model.Episode

fun List<Double>.missingEntriesCount(): Int =
    RustDomainBridge.missingEpisodesCount(this)

fun calculateEpisodeGap(higherEpisode: Episode?, lowerEpisode: Episode?): Int {
    if (higherEpisode == null || lowerEpisode == null) return 0
    if (!higherEpisode.isRecognizedNumber || !lowerEpisode.isRecognizedNumber) return 0
    return calculateEpisodeGap(higherEpisode.episodeNumber, lowerEpisode.episodeNumber)
}

fun calculateEpisodeGap(higherEpisodeNumber: Double, lowerEpisodeNumber: Double): Int =
    RustDomainBridge.calculateEpisodeGap(higherEpisodeNumber, lowerEpisodeNumber)
