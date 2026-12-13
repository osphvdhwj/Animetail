/// Fast native statistics aggregation for library genre/studio tags and 10-point score histograms.
use std::collections::HashMap;

/// Splits each raw tag string on `,` or `/`, trims, counts frequencies case-insensitively while
/// keeping first-seen display casing, and returns the top `top_n` entries as `(label, count)`.
pub fn top_tag_counts(raw_tag_lists: &[String], top_n: usize) -> Vec<(String, i32)> {
    if raw_tag_lists.is_empty() || top_n == 0 {
        return Vec::new();
    }

    let mut counts: HashMap<String, (String, i32)> = HashMap::new();
    for raw in raw_tag_lists {
        for part in raw.split([',', '/']) {
            let trimmed = part.trim();
            if trimmed.is_empty() {
                continue;
            }
            let key = trimmed.to_lowercase();
            counts
                .entry(key)
                .and_modify(|entry| entry.1 += 1)
                .or_insert_with(|| (trimmed.to_string(), 1));
        }
    }

    let mut entries: Vec<(String, i32)> = counts.into_values().collect();
    entries.sort_by(|a, b| b.1.cmp(&a.1).then_with(|| a.0.cmp(&b.0)));
    entries.truncate(top_n);
    entries
}


/// Counts exact, non-blank values and returns the most frequent entries.
/// Values are not split or case-normalized.
pub fn top_value_counts(values: &[String], top_n: usize) -> Vec<(String, i32)> {
    if values.is_empty() || top_n == 0 { return Vec::new(); }
    let mut counts: HashMap<String, i32> = HashMap::new();
    for value in values {
        let trimmed = value.trim();
        if !trimmed.is_empty() { *counts.entry(trimmed.to_string()).or_insert(0) += 1; }
    }
    let mut entries: Vec<(String, i32)> = counts.into_iter().collect();
    entries.sort_by(|a, b| b.1.cmp(&a.1).then_with(|| a.0.cmp(&b.0)));
    entries.truncate(top_n);
    entries
}

/// Builds a 10-bucket score distribution histogram `[1..=10]` from raw 10-point scores.
pub fn score_histogram_10(scores: &[f64]) -> [i32; 10] {
    let mut hist = [0i32; 10];
    for &s in scores {
        if !s.is_finite() || s <= 0.0 {
            continue;
        }
        let bucket = (s as i32).clamp(1, 10) as usize;
        hist[bucket - 1] += 1;
    }
    hist
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn aggregates_and_sorts_top_tags_case_insensitively() {
        let tags = vec![
            "Action, Fantasy / Adventure".to_string(),
            "action, Drama".to_string(),
            "Fantasy, Sci-Fi".to_string(),
            "Action".to_string(),
        ];
        let top = top_tag_counts(&tags, 2);
        assert_eq!(top, vec![("Action".to_string(), 3), ("Fantasy".to_string(), 2)]);
    }

    #[test]
    fn counts_exact_values_without_splitting_or_case_folding() {
        let values = vec!["Alice".to_string(), "Bob".to_string(), "Alice".to_string(), "alice".to_string(), " ".to_string()];
        assert_eq!(top_value_counts(&values, 2), vec![("Alice".to_string(), 2), ("Bob".to_string(), 1)]);
    }

    #[test]
    fn computes_10_point_score_histogram() {
        let scores = vec![
            8.5, 8.1, 10.0, 0.0, f64::NAN, 12.0, 1.0,
            f64::INFINITY, f64::NEG_INFINITY,
        ];
        assert_eq!(score_histogram_10(&scores), [1, 0, 0, 0, 0, 0, 0, 2, 0, 2]);
    }
}


/// Classifies library text for statistics. 0=anime, 1=manga.
pub fn classify_library_format(text: &str, media_type: i32) -> i32 {
    let text = text.to_lowercase();
    if media_type == 0 {
        if text.contains("movie") || text.contains("película") || text.contains("film") { 0 }
        else if text.contains("ova") { 1 }
        else if text.contains("ona") || text.contains("web") { 2 }
        else if text.contains("special") || text.contains("especial") { 3 }
        else { 4 }
    } else if text.contains("manhwa") || text.contains("webtoon") { 5 }
    else if text.contains("manhua") { 6 }
    else if text.contains("novel") || text.contains("light novel") { 7 }
    else if text.contains("oneshot") || text.contains("one-shot") { 8 }
    else { 9 }
}

#[cfg(test)]
mod format_tests {
    use super::classify_library_format;
    #[test]
    fn preserves_anime_precedence() {
        assert_eq!(classify_library_format("OVA movie", 0), 0);
        assert_eq!(classify_library_format("OVA", 0), 1);
        assert_eq!(classify_library_format("web special", 0), 2);
        assert_eq!(classify_library_format("especial", 0), 3);
        assert_eq!(classify_library_format("unknown", 0), 4);
    }
    #[test]
    fn preserves_manga_precedence() {
        assert_eq!(classify_library_format("light novel webtoon", 1), 5);
        assert_eq!(classify_library_format("manhua novel", 1), 6);
        assert_eq!(classify_library_format("light novel", 1), 7);
        assert_eq!(classify_library_format("one-shot", 1), 8);
        assert_eq!(classify_library_format("unknown", 1), 9);
    }
}
