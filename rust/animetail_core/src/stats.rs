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

/// Builds a 10-bucket score distribution histogram `[1..=10]` from raw 10-point scores.
pub fn score_histogram_10(scores: &[f64]) -> [i32; 10] {
    let mut hist = [0i32; 10];
    for &s in scores {
        if s.is_nan() || s <= 0.0 {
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
    fn computes_10_point_score_histogram() {
        let scores = vec![8.5, 8.1, 10.0, 0.0, f64::NAN, 12.0, 1.0];
        assert_eq!(score_histogram_10(&scores), [1, 0, 0, 0, 0, 0, 0, 2, 0, 2]);
    }
}
