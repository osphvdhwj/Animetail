package eu.kanade.tachiyomi.rust

import androidx.annotation.VisibleForTesting

/** Pure Kotlin fallback classification for anime, movies, and manga media kinds. */
internal object RustMediaKindFallback {
    internal fun classifyMediaKindKotlin(
        title: String,
        genres: String,
        sourceName: String,
        isAnime: Boolean,
    ): Int {
        if (!isAnime) {
            val combined = "$title $genres".lowercase()
            return when {
                combined.contains("manhwa") -> 4
                combined.contains("manhua") -> 5
                combined.contains("webtoon") -> 6
                combined.contains("light novel") || combined.contains("novel") -> 7
                else -> 3
            }
        }
        val t = title.lowercase()
        val g = genres.lowercase()
        val s = sourceName.lowercase()
        val isMovieKeyword = t.contains("película") || t.contains("movie") || t.contains("film") ||
            g.contains("película") || g.contains("movie")
        val isLiveSourceOrTag = isMovieKeyword || s.contains("tmdb") || s.contains("cuevana") ||
            s.contains("pelis") || s.contains("cine") || s.contains("movie") ||
            s.contains("dorama") || s.contains("kdrama") || g.contains("cine")
        if (isLiveSourceOrTag) {
            return if (isMovieKeyword) 1 else 2
        }
        if (t.contains("serie") || s.contains("series") ||
            s.split(Regex("[^a-z0-9]+")).any { it == "tv" } || g.contains("dorama")
        ) {
            return 2
        }
        return 0
    }
}
