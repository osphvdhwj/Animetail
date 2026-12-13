//! Tracker-specific remote status to shared Animetail status mapping.
//!
//! Return values match TrackStatus enum ordinals: reading=0, watching=1,
//! repeating=2, rewatching=3, plan-to-read=4, plan-to-watch=5,
//! paused=6, completed=7, dropped=8. Unknown values return -1.

pub fn parse_tracker_status(tracker_id: i64, status: i64) -> i32 {
    match tracker_id {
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
    }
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


/// Converts the stored 100-point AniList score to the configured API representation.
pub fn anilist_score_to_api(score: f64, score_type: &str) -> Option<String> {
    // AniList scores are finite 0..100 values. Reject corrupted persisted values
    // instead of silently converting NaN/Infinity into a valid-looking API score.
    if !score.is_finite() || !(0.0..=100.0).contains(&score) {
        return None;
    }
    let integer_score = score as i32;
    match score_type {
        "POINT_10" => Some((integer_score / 10).to_string()),
        "POINT_100" => Some(integer_score.to_string()),
        "POINT_5" => Some(if score == 0.0 {
            "0"
        } else if score < 30.0 {
            "1"
        } else if score < 50.0 {
            "2"
        } else if score < 70.0 {
            "3"
        } else if score < 90.0 {
            "4"
        } else {
            "5"
        }.to_string()),
        "POINT_3" => Some(if score == 0.0 {
            "0"
        } else if score <= 35.0 {
            "1"
        } else if score <= 60.0 {
            "2"
        } else {
            "3"
        }.to_string()),
        "POINT_10_DECIMAL" => {
            let value = score / 10.0;
            let mut rendered = value.to_string();
            if value.is_finite() && !rendered.contains('.') && !rendered.contains('e') {
                rendered.push_str(".0");
            }
            Some(rendered)
        }
        _ => None,
    }
}

#[cfg(test)]
mod anilist_score_tests {
    use super::anilist_score_to_api as convert;

    #[test]
    fn converts_all_anilist_score_formats_at_boundaries() {
        let cases = [
            (0.0, "POINT_10", "0"),
            (99.0, "POINT_10", "9"),
            (89.9, "POINT_100", "89"),
            (0.0, "POINT_5", "0"),
            (29.99, "POINT_5", "1"),
            (30.0, "POINT_5", "2"),
            (50.0, "POINT_5", "3"),
            (70.0, "POINT_5", "4"),
            (90.0, "POINT_5", "5"),
            (0.0, "POINT_3", "0"),
            (35.0, "POINT_3", "1"),
            (35.01, "POINT_3", "2"),
            (60.0, "POINT_3", "2"),
            (60.01, "POINT_3", "3"),
            (85.0, "POINT_10_DECIMAL", "8.5"),
            (80.0, "POINT_10_DECIMAL", "8.0"),
        ];
        for (score, format, expected) in cases {
            assert_eq!(convert(score, format).as_deref(), Some(expected));
        }
    }

    #[test]
    fn rejects_unknown_anilist_score_format() {
        assert_eq!(convert(80.0, "UNKNOWN"), None);
    }

    #[test]
    fn rejects_non_finite_and_out_of_range_scores() {
        for score in [f64::NAN, f64::INFINITY, f64::NEG_INFINITY, -0.01, 100.01] {
            for format in ["POINT_10", "POINT_100", "POINT_5", "POINT_3", "POINT_10_DECIMAL"] {
                assert_eq!(convert(score, format), None, "score={score}, format={format}");
            }
        }
    }
}


/// Returns the Kitsu native 2-20 score for a selected rating-list index.
/// Index zero is the unset score; invalid indices return None.
pub fn kitsu_index_to_score(index: i32, rating_type: &str) -> Option<i32> {
    if index == 0 {
        return Some(0);
    }
    if index < 0 {
        return None;
    }
    let score = match rating_type {
        "simple" => [2, 8, 14, 20].get((index - 1) as usize).copied(),
        "regular" => (index <= 10).then_some(index * 2),
        "advanced" => (index <= 19).then_some(index + 1),
        _ => None,
    };
    score
}

/// Returns the display-list index for a stored Kitsu score.
/// Scores are rounded down to the last configured value not greater than the score.
pub fn kitsu_display_score_index(score: f64, rating_type: &str) -> Option<i32> {
    let values: Vec<i32> = match rating_type {
        "simple" => vec![2, 8, 14, 20],
        "regular" => (1..=10).map(|value| value * 2).collect(),
        "advanced" => (2..=20).collect(),
        _ => return None,
    };
    Some(values.iter().rposition(|value| (*value as f64) <= score).map_or(0, |index| index as i32 + 1))
}

#[cfg(test)]
mod kitsu_score_tests {
    use super::{kitsu_display_score_index as display_index, kitsu_index_to_score as to_score};

    #[test]
    fn maps_every_kitsu_rating_scale() {
        assert_eq!((0..=4).map(|i| to_score(i, "simple")).collect::<Vec<_>>(), vec![Some(0), Some(2), Some(8), Some(14), Some(20)]);
        assert_eq!((0..=10).map(|i| to_score(i, "regular")).collect::<Vec<_>>(), (0..=10).map(|i| Some(i * 2)).collect::<Vec<_>>());
        assert_eq!((0..=19).map(|i| to_score(i, "advanced")).collect::<Vec<_>>(), (0..=19).map(|i| Some(if i == 0 { 0 } else { i + 1 })).collect::<Vec<_>>());
    }

    #[test]
    fn rounds_display_scores_down_and_handles_unset_values() {
        assert_eq!(display_index(-1.0, "regular"), Some(0));
        assert_eq!(display_index(0.0, "regular"), Some(0));
        assert_eq!(display_index(2.0, "regular"), Some(1));
        assert_eq!(display_index(3.9, "regular"), Some(1));
        assert_eq!(display_index(4.0, "regular"), Some(2));
        assert_eq!(display_index(20.0, "advanced"), Some(19));
        assert_eq!(display_index(f64::NAN, "advanced"), Some(0));
        assert_eq!(display_index(5.0, "unsupported"), None);
    }

    #[test]
    fn rejects_invalid_kitsu_indices_and_rating_types() {
        assert_eq!(to_score(-1, "simple"), None);
        assert_eq!(to_score(5, "simple"), None);
        assert_eq!(to_score(11, "regular"), None);
        assert_eq!(to_score(20, "advanced"), None);
        assert_eq!(to_score(1, "unknown"), None);
    }
}


pub fn anilist_index_to_score(index: i32, score_type: &str) -> Option<f64> {
    let max_index = match score_type {
        "POINT_10" => 10,
        "POINT_100" | "POINT_10_DECIMAL" => 100,
        "POINT_5" => 5,
        "POINT_3" => 3,
        _ => return None,
    };
    if !(0..=max_index).contains(&index) {
        return None;
    }
    match score_type {
        "POINT_10" => Some(index as f64 * 10.0),
        "POINT_100" | "POINT_10_DECIMAL" => Some(index as f64),
        "POINT_5" => Some(if index == 0 { 0.0 } else { index as f64 * 20.0 - 10.0 }),
        "POINT_3" => Some(if index == 0 { 0.0 } else { index as f64 * 25.0 + 10.0 }),
        _ => None,
    }
}

pub fn anilist_display_score(score: f64, score_type: &str) -> Option<String> {
    if !score.is_finite() || !(0.0..=100.0).contains(&score) {
        return None;
    }
    match score_type {
        "POINT_5" => Some(if score == 0.0 { "0 ★".to_string() } else { format!("{} ★", ((score + 10.0) / 20.0) as i32) }),
        "POINT_3" => Some(if score == 0.0 { "0".to_string() } else if score <= 35.0 { "😦".to_string() } else if score <= 60.0 { "😐".to_string() } else { "😊".to_string() }),
        _ => None,
    }
}

#[cfg(test)]
mod anilist_picker_tests {
    use super::{anilist_display_score as display, anilist_index_to_score as from_index};
    #[test]
    fn maps_picker_indices() {
        let cases = [(0,"POINT_10",0.0),(10,"POINT_10",100.0),(75,"POINT_100",75.0),(5,"POINT_10_DECIMAL",5.0),(1,"POINT_5",10.0),(5,"POINT_5",90.0),(1,"POINT_3",35.0),(2,"POINT_3",60.0),(3,"POINT_3",85.0)];
        for (index, format, expected) in cases { assert_eq!(from_index(index, format), Some(expected)); }
        assert_eq!(from_index(1, "UNKNOWN"), None);
        for (index, format) in [(-1, "POINT_10"), (11, "POINT_10"), (101, "POINT_100"), (6, "POINT_5"), (4, "POINT_3")] {
            assert_eq!(from_index(index, format), None, "index={index}, format={format}");
        }
    }
    #[test]
    fn formats_custom_display_modes() {
        assert_eq!(display(0.0,"POINT_5").as_deref(),Some("0 ★"));
        assert_eq!(display(10.0,"POINT_5").as_deref(),Some("1 ★"));
        assert_eq!(display(99.0,"POINT_5").as_deref(),Some("5 ★"));
        assert_eq!(display(0.0,"POINT_3").as_deref(),Some("0"));
        assert_eq!(display(35.0,"POINT_3").as_deref(),Some("😦"));
        assert_eq!(display(35.01,"POINT_3").as_deref(),Some("😐"));
        assert_eq!(display(60.0,"POINT_3").as_deref(),Some("😐"));
        assert_eq!(display(60.01,"POINT_3").as_deref(),Some("😊"));
        assert_eq!(display(80.0,"POINT_100"),None);
        for score in [f64::NAN, f64::INFINITY, f64::NEG_INFINITY, -0.01, 100.01] {
            assert_eq!(display(score, "POINT_5"), None);
            assert_eq!(display(score, "POINT_3"), None);
        }
    }
}


/// Formats integer-scale tracker scores with Kotlin Double.toInt() saturation semantics.
pub fn format_integer_tracker_score(score: f64) -> String {
    (score as i32).to_string()
}

#[cfg(test)]
mod integer_tracker_score_tests {
    use super::format_integer_tracker_score as format;
    #[test]
    fn truncates_and_handles_float_edges_like_kotlin() {
        assert_eq!(format(8.9), "8");
        assert_eq!(format(-1.9), "-1");
        assert_eq!(format(f64::NAN), "0");
        assert_eq!(format(f64::INFINITY), i32::MAX.to_string());
        assert_eq!(format(f64::NEG_INFINITY), i32::MIN.to_string());
    }
}
