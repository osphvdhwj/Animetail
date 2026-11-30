/// Genre-affinity recommendation ranking for Home Feed ("Because You Watched" & "Recommended").
use std::collections::HashSet;

/// Scores and ranks candidate items by normalized genre overlap against `target_genres`
/// (comma-separated). Returns indices with `overlap > 0`, sorted descending by affinity
/// (overlap^2 / (|target| * |cand|) adjusted by raw overlap count) with stable tie-breaking.
pub fn rank_by_genre_affinity(target_genres: &str, candidate_genres: &[String]) -> Vec<i32> {
    let target = parse_genre_set(target_genres);
    if target.is_empty() || candidate_genres.is_empty() {
        return Vec::new();
    }

    let mut scored: Vec<(usize, f32)> = Vec::new();
    for (idx, raw) in candidate_genres.iter().enumerate() {
        if raw.trim().is_empty() {
            continue;
        }
        let cand = parse_genre_set(raw);
        if cand.is_empty() {
            continue;
        }
        let overlap = target.iter().filter(|g| cand.contains(*g)).count();
        if overlap == 0 {
            continue;
        }
        // Combine raw overlap count with cosine/Ochiai similarity so multi-genre matches beat
        // single-genre matches while staying normalized against bloated tag lists.
        let ochiai = (overlap as f32) / ((target.len() * cand.len()) as f32).sqrt();
        let score = (overlap as f32) + ochiai;
        scored.push((idx, score));
    }

    scored.sort_by(|a, b| b.1.total_cmp(&a.1).then_with(|| a.0.cmp(&b.0)));
    scored.into_iter().map(|(idx, _)| idx as i32).collect()
}

fn parse_genre_set(raw: &str) -> HashSet<String> {
    raw.split(',')
        .map(|s| s.trim().to_ascii_lowercase())
        .filter(|s| !s.is_empty())
        .collect()
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn ranks_multi_genre_overlap_above_single_genre() {
        let target = "Action, Fantasy, Adventure";
        let candidates = vec![
            "Romance, Drama".to_string(),
            "Action, Slice of Life".to_string(),
            "Action, Fantasy, Adventure, Drama".to_string(),
            "Fantasy, Adventure".to_string(),
        ];
        assert_eq!(rank_by_genre_affinity(target, &candidates), vec![2, 3, 1]);
    }

    #[test]
    fn handles_empty_inputs_and_case_insensitivity() {
        assert!(rank_by_genre_affinity("", &["Action".to_string()]).is_empty());
        assert!(rank_by_genre_affinity("Action", &[]).is_empty());
        assert_eq!(
            rank_by_genre_affinity("  action , sci-fi ", &["SCI-FI, Action".to_string()]),
            vec![0]
        );
    }
}
