//! Tracker-specific remote status to shared Animetail status mapping.
//!
//! Return values match TrackStatus enum ordinals: reading=0, watching=1,
//! repeating=2, rewatching=3, plan-to-read=4, plan-to-watch=5,
//! paused=6, completed=7, dropped=8. Unknown values return -1.

pub fn parse_tracker_status(tracker_id: i64, status: i64) -> i32 {
    let code = match tracker_id {
        // MyAnimeList
        1 => match status { 1 => 0, 11 => 1, 2 => 7, 3 => 6, 6 => 4, 16 => 5, 4 => 8, 7 => 2, 17 => 3, _ => -1 },
        // AniList
        2 => match status { 1 => 0, 11 => 1, 2 => 7, 3 => 6, 5 => 4, 15 => 5, 4 => 8, 6 => 2, 16 => 3, _ => -1 },
        // Kitsu
        3 => match status { 1 => 0, 11 => 1, 2 => 7, 3 => 6, 5 => 4, 15 => 5, 4 => 8, _ => -1 },
        // Shikimori
        4 => match status { 1 => 0, 2 => 7, 3 => 6, 5 => 4, 4 => 8, 6 => 2, _ => -1 },
        // Bangumi
        5 => match status { 3 => 0, 2 => 7, 4 => 6, 1 => 4, 5 => 8, _ => -1 },
        // Komga
        6 => match status { 2 => 0, 3 => 7, _ => -1 },
        // MangaUpdates
        7 => match status { 0 => 0, 2 => 7, 4 => 6, 1 => 4, 3 => 8, _ => -1 },
        // Simkl
        101 => match status { 1 => 1, 2 => 7, 3 => 6, 5 => 5, 4 => 8, _ => -1 },
        // TMDB
        200 => match status { 11 => 1, 2 => 7, 15 => 5, 4 => 8, 3 => 6, _ => -1 },
        _ => -1,
    };
    code
}

#[cfg(test)]
mod tests {
    use super::parse_tracker_status as parse;

    #[test]
    fn maps_supported_tracker_statuses() {
        let cases = [
            (1, 1, 0), (1, 11, 1), (1, 7, 2), (1, 17, 3), (1, 6, 4), (1, 16, 5),
            (2, 6, 2), (2, 16, 3), (3, 15, 5), (4, 6, 2), (5, 3, 0), (5, 1, 4),
            (6, 2, 0), (6, 3, 7), (7, 0, 0), (7, 4, 6), (101, 1, 1),
            (101, 5, 5), (200, 11, 1), (200, 15, 5),
        ];
        for (tracker, status, expected) in cases {
            assert_eq!(parse(tracker, status), expected, "tracker={tracker}, status={status}");
        }
    }

    #[test]
    fn rejects_unknown_tracker_and_status_values() {
        assert_eq!(parse(999, 1), -1);
        assert_eq!(parse(6, 1), -1); // Komga unread is intentionally not tracked.
        assert_eq!(parse(2, 999), -1);
    }
}
