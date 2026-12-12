//! Native media type classification for Anime / Movies / Series and Manga / Manhwa / Manhua / Webtoon / Novel.

/// Ordinal codes returned to Kotlin (`HomeFeedScreenModel`):
/// - `0`: ANIME
/// - `1`: MOVIES
/// - `2`: SERIES
/// - `3`: MANGA
/// - `4`: MANHWA
/// - `5`: MANHUA
/// - `6`: WEBTOON
/// - `7`: NOVEL
fn contains_ascii_word(value: &str, word: &str) -> bool {
    value
        .split(|ch: char| !ch.is_ascii_alphanumeric())
        .any(|part| part == word)
}

pub fn classify_media_kind(
    title: &str,
    genres: &str,
    source_name: &str,
    is_anime: bool,
) -> i32 {
    if !is_anime {
        let combined = format!("{title} {genres}").to_lowercase();
        return if combined.contains("manhwa") {
            4
        } else if combined.contains("manhua") {
            5
        } else if combined.contains("webtoon") {
            6
        } else if combined.contains("light novel") || combined.contains("novel") {
            7
        } else {
            3
        };
    }

    let t = title.to_lowercase();
    let g = genres.to_lowercase();
    let s = source_name.to_lowercase();

    let is_movie_keyword = t.contains("película")
        || t.contains("movie")
        || t.contains("film")
        || g.contains("película")
        || g.contains("movie");

    let is_live_source_or_tag = is_movie_keyword
        || s.contains("tmdb")
        || s.contains("cuevana")
        || s.contains("pelis")
        || s.contains("cine")
        || s.contains("movie")
        || s.contains("dorama")
        || s.contains("kdrama")
        || g.contains("cine");

    if is_live_source_or_tag {
        return if is_movie_keyword { 1 } else { 2 };
    }

    if t.contains("serie")
        || s.contains("series")
        || contains_ascii_word(&s, "tv")
        || g.contains("dorama")
    {
        return 2;
    }

    0
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn classifies_video_and_reading_media_kinds() {
        assert_eq!(classify_media_kind("Your Name Movie", "Drama", "AnimePahe", true), 1);
        assert_eq!(classify_media_kind("Breaking Bad", "Drama", "TMDB", true), 2);
        assert_eq!(classify_media_kind("Frieren", "Fantasy", "AniWave", true), 0);
        assert_eq!(classify_media_kind("Frieren", "Fantasy", "AniWaveTV", true), 0);
        assert_eq!(classify_media_kind("Frieren", "Fantasy", "Viki TV", true), 2);
        assert_eq!(
            classify_media_kind("Your Lie in April", "Drama, Music, Romance", "AnimePahe", true),
            0
        );
        assert_eq!(
            classify_media_kind("Crash Landing on You", "Dorama, Romance", "AnimePahe", true),
            2
        );
        assert_eq!(classify_media_kind("Solo Leveling", "Manhwa, Action", "", false), 4);
        assert_eq!(classify_media_kind("Tales of Demons", "Manhua", "", false), 5);
        assert_eq!(classify_media_kind("Tower of God", "Webtoon", "", false), 6);
        assert_eq!(classify_media_kind("Mushoku Tensei", "Light Novel", "", false), 7);
        assert_eq!(classify_media_kind("Berserk", "Dark Fantasy", "", false), 3);
    }
}
